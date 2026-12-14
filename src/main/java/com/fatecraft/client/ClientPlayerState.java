package com.fatecraft.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientPlayerState {
    public static final class State {
        public final String mode;
        public final long untilMs;
        public State(String mode, long untilMs) { this.mode = mode; this.untilMs = untilMs; }
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private ClientPlayerState() {}

    public static void setMode(UUID playerId, String mode, int durationSeconds) {
        if (mode == null || mode.equals("NONE") || durationSeconds <= 0) {
            STATES.remove(playerId);
        } else {
            STATES.put(playerId, new State(mode, System.currentTimeMillis() + durationSeconds * 1000L));
        }
    }

    public static String getMode(UUID playerId) {
        State s = STATES.get(playerId);
        if (s == null) return "NONE";
        if (System.currentTimeMillis() > s.untilMs) {
            STATES.remove(playerId);
            return "NONE";
        }
        return s.mode;
    }

    public static boolean isAdhd(UUID playerId) { return "ADHD".equals(getMode(playerId)); }
    public static boolean isBhop(UUID playerId) { return "BHOP".equals(getMode(playerId)); }
}
