package com.fatecraft.donkey;

import com.fatecraft.FateCraft;
import com.fatecraft.network.NetworkHandler;
import com.fatecraft.network.S2CSetDonkeyCursePacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.Donkey;

import java.util.*;
import java.util.Locale;

/**
 * Meme morph-curse mechanic:
 * - cursed player gets themed debuffs/buffs and is announced
 * - other players can right-click the cursed player to ride them (mount a hidden carrier entity)
 * - client renders the chosen mob model instead of the player (literal visual transformation)
 * - if a morph mod is installed, we also try to trigger a real morph command (best-effort)
 */
public final class DonkeyCurseManager {
    private static final String TAG_DONKEY = "wtfate_donkey_curse";
    private static final Map<UUID, CurseState> CURSES = new HashMap<>();
    private static final Map<UUID, UUID> CARRIER_BY_PLAYER = new HashMap<>(); // cursed player -> carrier entity UUID

    private static final class CurseState {
        int untilTick;
        String entityTypeId;
        String label;
        CurseState(int untilTick, String entityTypeId, String label) {
            this.untilTick = untilTick;
            this.entityTypeId = entityTypeId;
            this.label = label;
        }
    }

    private DonkeyCurseManager() {}

    public static void cursePlayer(ServerLevel level, ServerPlayer player, int durationSeconds) {
        cursePlayerAs(level, player, durationSeconds, "minecraft:donkey", "ОСЁЛ");
    }

    public static void cursePlayerAs(ServerLevel level, ServerPlayer player, int durationSeconds, String entityTypeId, String label) {
        boolean permanent = durationSeconds <= 0;
        int ticks = permanent ? (20 * 60 * 60 * 24) : durationSeconds * 20;
        int until = permanent ? Integer.MAX_VALUE : (int) (level.getGameTime() + durationSeconds * 20L);
        String type = normalizeEntityType(entityTypeId);
        String nice = (label == null || label.isBlank()) ? prettyName(type) : label;
        CURSES.put(player.getUUID(), new CurseState(until, type, nice));
        player.addTag(TAG_DONKEY);
        NetworkHandler.sendToAll(new S2CSetDonkeyCursePacket(player.getUUID(), true, type));

        // Base meme debuffs (kept for all morph curses)
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0));

        // Type-specific flavor
        applyTypeFlavor(player, type, permanent ? 86400 : durationSeconds);

        String suffix = permanent ? " §d(ПОСТОЯННО, пока не снимешь)" : "";
        player.displayClientMessage(Component.literal("§e[WTFate] §6Ты теперь " + nice + "!" + suffix + " §fДругие игроки могут нажать ПКМ по тебе, чтобы прокатиться."), false);
        level.playSound(null, player.blockPosition(), soundFor(type), SoundSource.PLAYERS, 1.0f, pitchFor(type));

        tryMorphTo(level.getServer(), player, type);

        // Spawn carrier immediately
        ensureCarrier(level, player, type);
    }

    public static void clearCurse(ServerLevel level, ServerPlayer player) {
        CurseState st = CURSES.remove(player.getUUID());
        boolean had = st != null || player.getTags().contains(TAG_DONKEY);
        player.removeTag(TAG_DONKEY);
        NetworkHandler.sendToAll(new S2CSetDonkeyCursePacket(player.getUUID(), false, st != null ? st.entityTypeId : "minecraft:donkey"));
        removeCarrier(level, player.getUUID());
        tryDemorph(level.getServer(), player);
        // best-effort cleanup of common morph-curse effects
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        player.removeEffect(MobEffects.JUMP);
        player.removeEffect(MobEffects.DOLPHINS_GRACE);
        player.removeEffect(MobEffects.WATER_BREATHING);
        player.removeEffect(MobEffects.SLOW_FALLING);
        player.removeEffect(MobEffects.NIGHT_VISION);
        if (had) {
            player.displayClientMessage(Component.literal("§a[WTFate] §fПроклятие снято. Ты снова человек (ну... почти)."), false);
        }
    }

    public static boolean isCursed(ServerPlayer player) {
        if (player.getTags().contains(TAG_DONKEY)) return true;
        CurseState st = CURSES.get(player.getUUID());
        return st != null && st.untilTick > player.serverLevel().getGameTime();
    }

    public static void tick(ServerLevel overworld) {
        if (overworld.dimension() != ServerLevel.OVERWORLD) return;
        long now = overworld.getGameTime();
        if (now % 20 != 0) return; // once per second

        List<UUID> expired = new ArrayList<>();
        for (ServerPlayer player : overworld.getServer().getPlayerList().getPlayers()) {
            if (!isCursed(player)) continue;
            CurseState st = CURSES.get(player.getUUID());
            if (st != null && now >= st.untilTick) {
                expired.add(player.getUUID());
                continue;
            }

            ServerLevel level = player.serverLevel();
            String type = st != null ? st.entityTypeId : "minecraft:donkey";
            String label = st != null ? st.label : "ОСЁЛ";

            // keep curse feeling alive
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            if (now % 200 == 0) {
                level.playSound(null, player.blockPosition(), soundFor(type), SoundSource.PLAYERS, 0.8f, pitchFor(type));
                player.displayClientMessage(Component.literal("§6[WTFate] §eИ-а! §7Ты всё ещё " + label + ". На тебе можно кататься (ПКМ)."), true);
            }

            ensureCarrier(level, player, type);
            syncCarrier(level, player);
        }

        for (UUID id : expired) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p != null) clearCurse(p.serverLevel(), p);
            else {
                CURSES.remove(id);
                removeCarrier(overworld, id);
            }
        }
    }

    public static boolean tryMountCursedPlayer(ServerPlayer rider, ServerPlayer target) {
        if (rider == target) return false;
        if (!isCursed(target)) return false;
        ServerLevel level = target.serverLevel();
        CurseState st = CURSES.get(target.getUUID());
        String type = st != null ? st.entityTypeId : "minecraft:donkey";
        Entity carrier = ensureCarrier(level, target, type);
        if (carrier == null) return false;

        if (!carrier.getPassengers().isEmpty()) {
            rider.displayClientMessage(Component.literal("§e[WTFate] §fЭта ездовая жертва уже занята. Подожди очередь."), true);
            return true;
        }

        syncCarrier(level, target);
        boolean ok = rider.startRiding(carrier, true);
        if (ok) {
            level.playSound(null, target.blockPosition(), SoundEvents.DONKEY_ANGRY, SoundSource.PLAYERS, 0.8f, 1.0f);
            rider.displayClientMessage(Component.literal("§6[WTFate] §fТы оседлал игрока §e" + target.getGameProfile().getName() + "§f!"), true);
            target.displayClientMessage(Component.literal("§6[WTFate] §fНа тебя сел §e" + rider.getGameProfile().getName() + "§f. Неси его достойно."), true);
        }
        return ok;
    }

    private static Entity ensureCarrier(ServerLevel level, ServerPlayer player, String entityTypeId) {
        UUID carrierId = CARRIER_BY_PLAYER.get(player.getUUID());
        if (carrierId != null) {
            Entity e = level.getEntity(carrierId);
            if (e != null && e.isAlive()) {
                configureCarrier(e);
                return e;
            }
            CARRIER_BY_PLAYER.remove(player.getUUID());
        }

        // Donkey is the most reliable ridable carrier.
        Donkey donkey = EntityType.DONKEY.create(level);
        if (donkey == null) return null;
        donkey.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0f);
        configureCarrier(donkey);
        donkey.setCustomName(Component.literal("Ride: " + player.getGameProfile().getName()));
        donkey.setCustomNameVisible(false);
        donkey.setPersistenceRequired();
        level.addFreshEntity(donkey);
        CARRIER_BY_PLAYER.put(player.getUUID(), donkey.getUUID());
        return donkey;
    }

    private static void configureCarrier(Entity e) {
        e.setInvisible(true);
        e.setSilent(true);
        e.setNoGravity(true);
        e.setInvulnerable(true);
        if (e instanceof Mob mob) {
            mob.setNoAi(true);
        }
    }

    private static void syncCarrier(ServerLevel level, ServerPlayer player) {
        UUID carrierId = CARRIER_BY_PLAYER.get(player.getUUID());
        if (carrierId == null) return;
        Entity e = level.getEntity(carrierId);
        if (e == null || !e.isAlive()) {
            CARRIER_BY_PLAYER.remove(player.getUUID());
            return;
        }
        // Keep carrier on top of player so rider appears to ride the player.
        e.setPos(player.getX(), player.getY() + 0.9, player.getZ());
        e.setYRot(player.getYRot());
        if (e instanceof LivingEntity living) {
            living.setYHeadRot(player.getYHeadRot());
        }
        if (e.distanceToSqr(player) > 16.0) {
            e.setPos(player.getX(), player.getY() + 0.9, player.getZ());
        }
        if (!player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
        }
    }

    private static void removeCarrier(ServerLevel level, UUID playerId) {
        UUID carrierId = CARRIER_BY_PLAYER.remove(playerId);
        if (carrierId == null) return;
        Entity e = level.getEntity(carrierId);
        if (e != null) {
            e.ejectPassengers();
            e.discard();
        }
    }

    private static void tryMorphTo(MinecraftServer server, ServerPlayer player, String entityTypeId) {
        String name = player.getGameProfile().getName();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);

        // Best-effort integrations with known morph mods.
        tryRun(server, src, "walkers player " + name + " shape " + entityTypeId);
        tryRun(server, src, "remorphed morph " + name + " " + entityTypeId);
        tryRun(server, src, "remorphed shape set " + name + " " + entityTypeId);
        tryRun(server, src, "morph " + name + " transform " + entityTypeId);
        tryRun(server, src, "identity equip " + name + " " + entityTypeId);
        tryRun(server, src, "morph " + name + " " + entityTypeId);
    }

    private static void tryDemorph(MinecraftServer server, ServerPlayer player) {
        String name = player.getGameProfile().getName();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
        tryRun(server, src, "walkers player " + name + " unshape");
        tryRun(server, src, "remorphed demorph " + name);
        tryRun(server, src, "remorphed clear " + name);
        tryRun(server, src, "morph " + name + " demorph");
        tryRun(server, src, "morph " + name + " clear");
        tryRun(server, src, "identity unequip " + name);
    }

    private static void tryRun(MinecraftServer server, CommandSourceStack src, String command) {
        try {
            server.getCommands().performPrefixedCommand(src, command);
        } catch (Throwable ignored) {
            // mod not installed / command different — ignore
        }
    }

    public static void syncToPlayer(ServerPlayer target) {
        for (Map.Entry<UUID, CurseState> e : CURSES.entrySet()) {
            NetworkHandler.sendToPlayer(target, new S2CSetDonkeyCursePacket(e.getKey(), true, e.getValue().entityTypeId));
        }
        // also tags (in case map lost)
        for (ServerPlayer p : target.serverLevel().getServer().getPlayerList().getPlayers()) {
            if (p.getTags().contains(TAG_DONKEY)) {
                CurseState st = CURSES.get(p.getUUID());
                NetworkHandler.sendToPlayer(target, new S2CSetDonkeyCursePacket(p.getUUID(), true, st != null ? st.entityTypeId : "minecraft:donkey"));
            }
        }
    }

    private static String normalizeEntityType(String id) {
        if (id == null || id.isBlank()) return "minecraft:donkey";
        return id.contains(":") ? id : ("minecraft:" + id);
    }

    private static String prettyName(String entityTypeId) {
        if (entityTypeId == null) return "СУЩЕСТВО";
        String p = entityTypeId.contains(":") ? entityTypeId.split(":", 2)[1] : entityTypeId;
        return p.replace('_', ' ').toUpperCase(Locale.ROOT);
    }

    private static SoundEvent soundFor(String type) {
        return switch (normalizeEntityType(type)) {
            case "minecraft:donkey" -> SoundEvents.DONKEY_AMBIENT;
            case "minecraft:pig" -> SoundEvents.PIG_AMBIENT;
            case "minecraft:cow" -> SoundEvents.COW_AMBIENT;
            case "minecraft:chicken" -> SoundEvents.CHICKEN_AMBIENT;
            case "minecraft:sheep" -> SoundEvents.SHEEP_AMBIENT;
            case "minecraft:goat" -> SoundEvents.GOAT_AMBIENT;
            case "minecraft:villager" -> SoundEvents.VILLAGER_AMBIENT;
            case "minecraft:zombie" -> SoundEvents.ZOMBIE_AMBIENT;
            case "minecraft:creeper" -> SoundEvents.CREEPER_PRIMED;
            case "minecraft:cat" -> SoundEvents.CAT_AMBIENT;
            case "minecraft:frog" -> SoundEvents.FROG_AMBIENT;
            case "minecraft:witch" -> SoundEvents.WITCH_AMBIENT;
            case "minecraft:iron_golem" -> SoundEvents.IRON_GOLEM_STEP;
            default -> SoundEvents.DONKEY_AMBIENT;
        };
    }

    private static float pitchFor(String type) {
        return switch (normalizeEntityType(type)) {
            case "minecraft:chicken" -> 1.2f;
            case "minecraft:creeper" -> 0.8f;
            case "minecraft:iron_golem" -> 0.6f;
            default -> 0.9f;
        };
    }

    private static void applyTypeFlavor(ServerPlayer player, String type, int durationSeconds) {
        int ticks = durationSeconds * 20;
        switch (normalizeEntityType(type)) {
            case "minecraft:donkey" -> {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 128, false, false, false)); // effectively no jump
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 10, 0));
            }
            case "minecraft:chicken" -> {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 1));
            }
            case "minecraft:pig" -> {
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, ticks, 0));
            }
            case "minecraft:goat" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 0));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0));
            }
            case "minecraft:frog" -> {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 3));
            }
            case "minecraft:creeper" -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1));
            }
            case "minecraft:iron_golem" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
            }
            default -> {
                // keep base effects
            }
        }
    }
}
