package com.fatecraft.body;

import com.fatecraft.FateCraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/**
 * Handles body modifiers requested by WTFate events (fat, tiny, giant, wide, thin).
 * Uses vanilla effects/attributes as baseline and tries Pehkui commands if available.
 */
public final class BodyModifierManager {
    public enum BodyMod {
        FAT("ТОЛСТЫЙ", "minecraft:donkey"),   // label + not used for render
        TINY("МАЛЕНЬКИЙ", null),
        GIANT("ГИГАНТ", null),
        WIDE("ШИРОКИЙ", null),
        THIN("ТОНКИЙ", null);

        public final String label;
        public final String dummy;
        BodyMod(String label, String dummy) { this.label = label; this.dummy = dummy; }
    }

    private static final class ActiveMod {
        final BodyMod mod;
        int untilTick;
        ActiveMod(BodyMod mod, int untilTick) { this.mod = mod; this.untilTick = untilTick; }
    }

    private static final Map<UUID, ActiveMod> ACTIVE = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_ON_GROUND = new HashMap<>();

    private BodyModifierManager() {}

    public static void apply(ServerLevel level, ServerPlayer player, BodyMod mod, int durationSeconds) {
        boolean permanent = durationSeconds <= 0;
        int ticks = permanent ? (20 * 60 * 60 * 24) : durationSeconds * 20; // 24h for "permanent"
        int until = permanent ? Integer.MAX_VALUE : (int) (level.getGameTime() + durationSeconds * 20L);
        ACTIVE.put(player.getUUID(), new ActiveMod(mod, until));
        String suffix = permanent ? " §d(ПОСТОЯННО)" : "";

        // baseline vanilla effects
        switch (mod) {
            case FAT -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 1));
                player.displayClientMessage(Component.literal("§6[WTFate] §fТы стал ТОЛСТЫМ!" + suffix + " §fМедленнее ходишь, но ломаешь блоки под собой при прыжке."), false);
            }
            case TINY -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 1));
                player.displayClientMessage(Component.literal("§b[WTFate] §fТы стал МАЛЕНЬКИМ!" + suffix + " §fБыстрый и прыгучий, но слабый."), false);
            }
            case GIANT -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, ticks, 4));
                player.displayClientMessage(Component.literal("§c[WTFate] §fТы стал ГИГАНТОМ!" + suffix + " §fСильный и большой, но медленный."), false);
            }
            case WIDE -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1));
                player.displayClientMessage(Component.literal("§e[WTFate] §fТы стал ШИРОКИМ!" + suffix + " §fТебя сложнее сдвинуть."), false);
            }
            case THIN -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, 0));
                player.displayClientMessage(Component.literal("§a[WTFate] §fТы стал ТОНКИМ!" + suffix + " §fБыстрый и ловкий."), false);
            }
        }

        tryPehkui(level.getServer(), player, mod);
        level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.8f, mod == BodyMod.GIANT || mod == BodyMod.FAT ? 0.5f : 1.5f);
    }

    public static void clear(ServerLevel level, ServerPlayer player) {
        boolean had = ACTIVE.remove(player.getUUID()) != null;
        tryPehkuiReset(level.getServer(), player);
        // best-effort cleanup of common body-mod effects
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        player.removeEffect(MobEffects.ABSORPTION);
        player.removeEffect(MobEffects.MOVEMENT_SPEED);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.JUMP);
        player.removeEffect(MobEffects.DAMAGE_BOOST);
        player.removeEffect(MobEffects.HEALTH_BOOST);
        player.removeEffect(MobEffects.DIG_SPEED);
        if (had) {
            player.displayClientMessage(Component.literal("§a[WTFate] §fРазмер/тело вернулись в норму."), false);
        }
    }

    public static boolean isFat(ServerPlayer player) {
        ActiveMod m = ACTIVE.get(player.getUUID());
        return m != null && m.mod == BodyMod.FAT;
    }

    public static void tick(ServerLevel overworld) {
        if (overworld.dimension() != ServerLevel.OVERWORLD) return;
        long now = overworld.getGameTime();
        if (now % 20 != 0) return;

        List<UUID> expired = new ArrayList<>();
        for (ServerPlayer player : overworld.getServer().getPlayerList().getPlayers()) {
            ActiveMod m = ACTIVE.get(player.getUUID());
            if (m == null) continue;
            if (now >= m.untilTick) {
                expired.add(player.getUUID());
                continue;
            }
            // keep effect presence light
            if (m.mod == BodyMod.FAT) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            }
        }
        for (UUID id : expired) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p != null) clear(p.serverLevel(), p);
            else ACTIVE.remove(id);
        }
    }

    /**
     * Called on player tick to detect heavy landings for FAT effect.
     */
    public static void onPlayerTick(ServerPlayer player) {
        ActiveMod m = ACTIVE.get(player.getUUID());
        if (m == null || m.mod != BodyMod.FAT) {
            WAS_ON_GROUND.put(player.getUUID(), player.onGround());
            return;
        }
        boolean was = WAS_ON_GROUND.getOrDefault(player.getUUID(), true);
        boolean nowOnGround = player.onGround();
        // landed
        if (!was && nowOnGround) {
            if (player.fallDistance > 1.2f || Math.abs(player.getDeltaMovement().y) > 0.08) {
                smashBlocksUnder(player);
            }
        }
        WAS_ON_GROUND.put(player.getUUID(), nowOnGround);
    }

    private static void smashBlocksUnder(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos below = player.blockPosition().below();
        List<BlockPos> targets = new ArrayList<>();
        targets.add(below);
        // small area for "fat" landing
        targets.add(below.north());
        targets.add(below.south());
        targets.add(below.east());
        targets.add(below.west());

        boolean brokeAny = false;
        for (BlockPos pos : targets) {
            BlockState st = level.getBlockState(pos);
            if (st.isAir()) continue;
            if (st.getDestroySpeed(level, pos) < 0) continue; // unbreakable
            if (st.is(Blocks.BEDROCK) || st.is(Blocks.END_PORTAL_FRAME) || st.is(Blocks.END_PORTAL)) continue;
            // only break relatively soft blocks to avoid griefing everything too hard
            float hardness = st.getDestroySpeed(level, pos);
            if (hardness >= 0 && hardness <= 3.0f) {
                level.destroyBlock(pos, true, player);
                brokeAny = true;
            }
        }
        if (brokeAny) {
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 0.8f);
            player.displayClientMessage(Component.literal("§6[WTFate] §fБАМ! Твой жир разнёс блоки под тобой."), true);
        }
    }

    private static void tryPehkui(MinecraftServer server, ServerPlayer player, BodyMod mod) {
        // Best-effort: Pehkui scale commands (if mod installed)
        String name = player.getGameProfile().getName();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
        // reset first
        tryRun(server, src, "scale reset @p[name=" + name + "]");
        switch (mod) {
            case TINY -> {
                tryRun(server, src, "scale set pehkui:height 0.45 @p[name=" + name + "]");
                tryRun(server, src, "scale set pehkui:width 0.45 @p[name=" + name + "]");
            }
            case GIANT -> {
                tryRun(server, src, "scale set pehkui:height 2.0 @p[name=" + name + "]");
                tryRun(server, src, "scale set pehkui:width 1.6 @p[name=" + name + "]");
            }
            case WIDE -> {
                tryRun(server, src, "scale set pehkui:width 1.6 @p[name=" + name + "]");
                tryRun(server, src, "scale set pehkui:height 1.0 @p[name=" + name + "]");
            }
            case THIN -> {
                tryRun(server, src, "scale set pehkui:width 0.7 @p[name=" + name + "]");
                tryRun(server, src, "scale set pehkui:height 1.2 @p[name=" + name + "]");
            }
            case FAT -> {
                tryRun(server, src, "scale set pehkui:width 1.4 @p[name=" + name + "]");
                tryRun(server, src, "scale set pehkui:height 1.0 @p[name=" + name + "]");
            }
        }
    }

    private static void tryPehkuiReset(MinecraftServer server, ServerPlayer player) {
        String name = player.getGameProfile().getName();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
        tryRun(server, src, "scale reset @p[name=" + name + "]");
    }

    private static void tryRun(MinecraftServer server, CommandSourceStack src, String command) {
        try {
            server.getCommands().performPrefixedCommand(src, command);
        } catch (Throwable ignored) {}
    }
}
