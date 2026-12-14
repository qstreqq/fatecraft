package com.fatecraft.client;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientDonkeyState {
    private static final Set<UUID> CURSED = ConcurrentHashMap.newKeySet();

    private ClientDonkeyState() {}

    public static void setCursed(UUID playerId, boolean cursed) {
        if (cursed) CURSED.add(playerId);
        else CURSED.remove(playerId);
    }

    public static boolean isCursed(UUID playerId) {
        return CURSED.contains(playerId);
    }

    public static void clear() {
        CURSED.clear();
    }
}
