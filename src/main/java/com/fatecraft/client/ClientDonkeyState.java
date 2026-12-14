package com.fatecraft.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientDonkeyState {
    private static final Map<UUID, String> CURSED = new ConcurrentHashMap<>();

    private ClientDonkeyState() {}

    public static void setCursed(UUID playerId, boolean cursed) {
        setCursed(playerId, cursed, "minecraft:donkey");
    }

    public static void setCursed(UUID playerId, boolean cursed, String entityTypeId) {
        if (cursed) CURSED.put(playerId, entityTypeId == null || entityTypeId.isBlank() ? "minecraft:donkey" : entityTypeId);
        else CURSED.remove(playerId);
    }

    public static boolean isCursed(UUID playerId) {
        return CURSED.containsKey(playerId);
    }

    public static String getEntityTypeId(UUID playerId) {
        return CURSED.getOrDefault(playerId, "minecraft:donkey");
    }

    public static void clear() {
        CURSED.clear();
    }
}
