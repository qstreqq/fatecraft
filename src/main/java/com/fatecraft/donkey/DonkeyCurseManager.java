package com.fatecraft.donkey;

import com.fatecraft.FateCraft;
import com.fatecraft.network.NetworkHandler;
import com.fatecraft.network.S2CSetDonkeyCursePacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Donkey;

import java.util.*;

/**
 * "Donkey curse" gameplay mechanic:
 * - cursed player gets donkey-themed debuffs/buffs and is announced as donkey
 * - other players can right-click the cursed player to ride them (mount a hidden carrier entity)
 * - if a morph mod is installed (Walkers/Remorphed/Morph-of-PKG), we try to trigger a real donkey morph
 *
 * Meme-first, but functional in multiplayer.
 */
public final class DonkeyCurseManager {
    private static final String TAG_DONKEY = "wtfate_donkey_curse";
    private static final Map<UUID, Integer> CURSED_UNTIL_TICK = new HashMap<>();
    private static final Map<UUID, UUID> CARRIER_BY_PLAYER = new HashMap<>(); // cursed player -> carrier donkey entity UUID

    private DonkeyCurseManager() {}

    public static void cursePlayer(ServerLevel level, ServerPlayer player, int durationSeconds) {
        int until = (int) (level.getGameTime() + durationSeconds * 20L);
        CURSED_UNTIL_TICK.put(player.getUUID(), until);
        player.addTag(TAG_DONKEY);
        NetworkHandler.sendToAll(new S2CSetDonkeyCursePacket(player.getUUID(), true));

        // Meme debuffs/buffs
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationSeconds * 20, 1));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, durationSeconds * 20, 128, false, false, false)); // effectively no jump
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, durationSeconds * 20, 0));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 10, 0));

        player.displayClientMessage(Component.literal("§e[WTFate] §6Ты теперь ОСЁЛ! §fДругие игроки могут нажать ПКМ по тебе, чтобы прокатиться."), false);
        level.playSound(null, player.blockPosition(), SoundEvents.DONKEY_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.8f);

        tryMorphToDonkey(level.getServer(), player);

        // Spawn carrier immediately
        ensureCarrier(level, player);
    }

    public static void clearCurse(ServerLevel level, ServerPlayer player) {
        CURSED_UNTIL_TICK.remove(player.getUUID());
        player.removeTag(TAG_DONKEY);
        NetworkHandler.sendToAll(new S2CSetDonkeyCursePacket(player.getUUID(), false));
        removeCarrier(level, player.getUUID());
        tryDemorph(level.getServer(), player);
        player.displayClientMessage(Component.literal("§a[WTFate] §fОслячье проклятие снято. Ты снова человек (ну... почти)."), false);
    }

    public static boolean isCursed(ServerPlayer player) {
        if (player.getTags().contains(TAG_DONKEY)) return true;
        Integer until = CURSED_UNTIL_TICK.get(player.getUUID());
        return until != null && until > player.serverLevel().getGameTime();
    }

    public static void syncToPlayer(ServerPlayer target) {
        for (UUID id : CURSED_UNTIL_TICK.keySet()) {
            NetworkHandler.sendToPlayer(target, new S2CSetDonkeyCursePacket(id, true));
        }
        // also tags (in case map lost)
        for (ServerPlayer p : target.serverLevel().getServer().getPlayerList().getPlayers()) {
            if (p.getTags().contains(TAG_DONKEY)) {
                NetworkHandler.sendToPlayer(target, new S2CSetDonkeyCursePacket(p.getUUID(), true));
            }
        }
    }

    public static void tick(ServerLevel overworld) {
        if (overworld.dimension() != ServerLevel.OVERWORLD) return;
        long now = overworld.getGameTime();
        if (now % 20 != 0) return; // once per second

        List<UUID> expired = new ArrayList<>();
        for (ServerPlayer player : overworld.getServer().getPlayerList().getPlayers()) {
            if (!isCursed(player)) continue;
            Integer until = CURSED_UNTIL_TICK.get(player.getUUID());
            if (until != null && now >= until) {
                expired.add(player.getUUID());
                continue;
            }

            ServerLevel level = player.serverLevel();
            // keep curse feeling alive
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            if (now % 200 == 0) {
                level.playSound(null, player.blockPosition(), SoundEvents.DONKEY_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.9f);
                player.displayClientMessage(Component.literal("§6[WTFate] §eИ-а! §7Ты всё ещё осёл. На тебе можно кататься (ПКМ)."), true);
            }

            ensureCarrier(level, player);
            syncCarrier(level, player);
        }

        for (UUID id : expired) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p != null) clearCurse(p.serverLevel(), p);
            else {
                CURSED_UNTIL_TICK.remove(id);
                removeCarrier(overworld, id);
            }
        }
    }

    /**
     * Called from interaction event: if target is cursed donkey-player, rider mounts.
     */
    public static boolean tryMountCursedPlayer(ServerPlayer rider, ServerPlayer target) {
        if (rider == target) return false;
        if (!isCursed(target)) return false;
        ServerLevel level = target.serverLevel();
        Donkey carrier = ensureCarrier(level, target);
        if (carrier == null) return false;

        // If already has passenger, allow stacking only if empty
        if (!carrier.getPassengers().isEmpty()) {
            rider.displayClientMessage(Component.literal("§e[WTFate] §fЭтот осёл уже занят. Подожди свою очередь."), true);
            return true;
        }

        syncCarrier(level, target);
        boolean ok = rider.startRiding(carrier, true);
        if (ok) {
            level.playSound(null, target.blockPosition(), SoundEvents.DONKEY_ANGRY, SoundSource.PLAYERS, 0.8f, 1.0f);
            rider.displayClientMessage(Component.literal("§6[WTFate] §fТы оседлал осла-игрока §e" + target.getGameProfile().getName() + "§f!"), true);
            target.displayClientMessage(Component.literal("§6[WTFate] §fНа тебя сел §e" + rider.getGameProfile().getName() + "§f. И-а..."), true);
        }
        return ok;
    }

    private static Donkey ensureCarrier(ServerLevel level, ServerPlayer player) {
        UUID carrierId = CARRIER_BY_PLAYER.get(player.getUUID());
        if (carrierId != null) {
            Entity e = level.getEntity(carrierId);
            if (e instanceof Donkey donkey && e.isAlive()) {
                donkey.setInvisible(true);
                donkey.setSilent(true);
                donkey.setNoAi(true);
                donkey.setInvulnerable(true);
                donkey.setNoGravity(true);
                return donkey;
            }
            CARRIER_BY_PLAYER.remove(player.getUUID());
        }

        Donkey donkey = EntityType.DONKEY.create(level);
        if (donkey == null) return null;
        donkey.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0f);
        donkey.setInvisible(true);
        donkey.setSilent(true);
        donkey.setNoAi(true);
        donkey.setInvulnerable(true);
        donkey.setNoGravity(true);
        donkey.setCustomName(Component.literal("Осёл: " + player.getGameProfile().getName()));
        donkey.setCustomNameVisible(false);
        donkey.setPersistenceRequired();
        level.addFreshEntity(donkey);
        CARRIER_BY_PLAYER.put(player.getUUID(), donkey.getUUID());
        return donkey;
    }

    private static void syncCarrier(ServerLevel level, ServerPlayer player) {
        UUID carrierId = CARRIER_BY_PLAYER.get(player.getUUID());
        if (carrierId == null) return;
        Entity e = level.getEntity(carrierId);
        if (!(e instanceof Donkey donkey) || !e.isAlive()) {
            CARRIER_BY_PLAYER.remove(player.getUUID());
            return;
        }
        // Keep carrier on top of player so rider appears to ride the player.
        donkey.setPos(player.getX(), player.getY() + 0.9, player.getZ());
        donkey.setYRot(player.getYRot());
        donkey.setYHeadRot(player.getYHeadRot());
        if (donkey.distanceToSqr(player) > 16.0) {
            donkey.setPos(player.getX(), player.getY() + 0.9, player.getZ());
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

    private static void tryMorphToDonkey(MinecraftServer server, ServerPlayer player) {
        // Best-effort integrations with known morph mods.
        String name = player.getGameProfile().getName();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);

        // Walkers/Remorphed style (common on 1.20.1)
        tryRun(server, src, "walkers player " + name + " shape minecraft:donkey");
        // Remorphed variants
        tryRun(server, src, "remorphed morph " + name + " minecraft:donkey");
        tryRun(server, src, "remorphed shape set " + name + " minecraft:donkey");
        // Morph of PKG style
        tryRun(server, src, "morph " + name + " transform minecraft:donkey");
        // Identity-style (older)
        tryRun(server, src, "identity equip " + name + " minecraft:donkey");
        // Metamorph-ish fallback
        tryRun(server, src, "morph " + name + " minecraft:donkey");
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
}
