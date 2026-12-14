package com.fatecraft.choice;

import com.fatecraft.server.FateSavedData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Random;

public class ChoiceContext {
    private final MinecraftServer server;
    private final ServerLevel level;
    private final List<ServerPlayer> players;
    private final FateSavedData data;
    private final Random random;

    public ChoiceContext(MinecraftServer server, ServerLevel level, List<ServerPlayer> players, FateSavedData data, Random random) {
        this.server = server;
        this.level = level;
        this.players = players;
        this.data = data;
        this.random = random;
    }

    public MinecraftServer server() {
        return server;
    }

    public ServerLevel level() {
        return level;
    }

    public List<ServerPlayer> players() {
        return players;
    }

    public FateSavedData data() {
        return data;
    }

    public Random random() {
        return random;
    }

    public ServerPlayer randomPlayer() {
        if (players.isEmpty()) return null;
        return players.get(random.nextInt(players.size()));
    }
}
