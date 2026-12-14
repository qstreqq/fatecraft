package com.fatecraft.state;

import com.fatecraft.network.NetworkHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GamblerManager {
    private static final Map<UUID, Integer> UNTIL_TICK = new HashMap<>();

    private GamblerManager() {}

    public static void apply(ServerLevel level, ServerPlayer player, int durationSeconds) {
        UNTIL_TICK.put(player.getUUID(), (int) (level.getGameTime() + durationSeconds * 20L));
        player.displayClientMessage(Component.literal("§6[WTFate] §fРежим ЛУДОМАН! Ты можешь пользоваться только апгрейдером. Ломать/ставить блоки нельзя."), false);
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
    }

    public static void clear(ServerPlayer player) {
        UNTIL_TICK.remove(player.getUUID());
        player.displayClientMessage(Component.literal("§a[WTFate] §fЛудоман-режим закончился. Ты снова можешь трогать блоки."), false);
    }

    public static boolean isGambler(ServerPlayer player) {
        Integer until = UNTIL_TICK.get(player.getUUID());
        if (until == null) return false;
        return true;
    }

    public static void tick(ServerLevel overworld) {
        int now = (int) overworld.getGameTime();
        UNTIL_TICK.entrySet().removeIf(e -> {
            if (e.getValue() <= now) {
                ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null) {
                    p.displayClientMessage(Component.literal("§a[WTFate] §fЛудоман-режим закончился."), true);
                }
                return true;
            }
            return false;
        });
    }
}
