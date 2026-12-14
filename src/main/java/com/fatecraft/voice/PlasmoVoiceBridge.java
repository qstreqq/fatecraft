package com.fatecraft.voice;

import com.fatecraft.FateCraft;
import net.minecraft.server.MinecraftServer;

import java.lang.reflect.*;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Best-effort Plasmo Voice integration via reflection.
 *
 * Goal: capture player voice audio and feed PCM into VoskSpeechEngine for literal speech detection.
 *
 * This is intentionally defensive; it must never crash the server when Plasmo API differs.
 */
public final class PlasmoVoiceBridge {
    private static volatile boolean hookAttempted = false;
    private static volatile boolean hooked = false;
    private static volatile boolean plasmoPresent = false;

    private PlasmoVoiceBridge() {}

    public static synchronized void tryInit() {
        if (hooked) return;
        // allow retries if previous attempt couldn't hook (server instance may appear later)
        try {
            Class<?> pvServerClass;
            try {
                pvServerClass = Class.forName("su.plo.voice.api.server.PlasmoVoiceServer");
                plasmoPresent = true;
            } catch (ClassNotFoundException e) {
                plasmoPresent = false;
                if (!hookAttempted) {
                    FateCraft.LOGGER.info("[WTFate] Plasmo Voice API not present; speech literal-detect bridge disabled.");
                }
                hookAttempted = true;
                return;
            }

            Object serverInstance = null;
            try {
                Method getInstance = pvServerClass.getMethod("getInstance");
                serverInstance = getInstance.invoke(null);
            } catch (Throwable ignored) {
                // some versions expose differently
            }
            if (serverInstance == null) {
                if (!hookAttempted) {
                    FateCraft.LOGGER.info("[WTFate] Plasmo Voice API found but server instance not available yet; will retry.");
                }
                hookAttempted = true;
                return;
            }

            Object eventBus = null;
            try {
                Method getEventBus = serverInstance.getClass().getMethod("getEventBus");
                eventBus = getEventBus.invoke(serverInstance);
            } catch (Throwable ignored) {}

            if (eventBus == null) {
                if (!hookAttempted) {
                    FateCraft.LOGGER.info("[WTFate] Plasmo Voice event bus not accessible; will retry.");
                }
                hookAttempted = true;
                return;
            }

            boolean ok = tryHookPlayerSpeakEvent(eventBus);
            if (!ok) {
                ok = tryHookGenericSpeakEvents(eventBus);
            }

            hooked = ok;
            hookAttempted = true;

            if (hooked) {
                FateCraft.LOGGER.info("[WTFate] Plasmo Voice speech bridge hooked (literal STT enabled when model is ready).");
            } else {
                FateCraft.LOGGER.warn("[WTFate] Plasmo Voice detected but no compatible speech event hook found. " +
                        "Voice challenges will require chat fallback or /fatecraft voiceok <player>.");
            }
        } catch (Throwable t) {
            hookAttempted = true;
            FateCraft.LOGGER.warn("[WTFate] Failed to init Plasmo Voice bridge: {}", t.toString());
        }
    }

    public static boolean isHooked() {
        return hooked;
    }

    public static boolean isPlasmoPresent() {
        return plasmoPresent;
    }

    private static boolean tryHookPlayerSpeakEvent(Object eventBus) {
        String[] candidates = new String[] {
                "su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent",
                "su.plo.voice.api.server.event.audio.capture.PlayerSpeakEvent",
                "su.plo.voice.api.server.event.connection.UdpClientSpeechEvent",
                "su.plo.voice.api.server.event.audio.source.PlayerSpeakEndEvent"
        };
        for (String cn : candidates) {
            try {
                Class<?> eventClass = Class.forName(cn);
                subscribe(eventBus, eventClass, (listener, event) -> handleSpeakEvent(event));
                FateCraft.LOGGER.info("[WTFate] Hooked Plasmo event {}", cn);
                return true;
            } catch (Throwable ignored) {}
        }
        return false;
    }

    private static boolean tryHookGenericSpeakEvents(Object eventBus) {
        // As a last resort, scan methods for register-like signatures and try known names.
        return false;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void subscribe(Object eventBus, Class<?> eventClass, BiConsumer<Object, Object> handler) throws Exception {
        // Try EventBus#register(Class, Consumer) / register(Class, EventPriority, Consumer) etc.
        for (Method m : eventBus.getClass().getMethods()) {
            if (!m.getName().equals("register") && !m.getName().equals("subscribe")) continue;
            Class<?>[] p = m.getParameterTypes();
            try {
                if (p.length == 2 && p[0] == Class.class && java.util.function.Consumer.class.isAssignableFrom(p[1])) {
                    java.util.function.Consumer consumer = (java.util.function.Consumer) (obj) -> handler.accept(null, obj);
                    m.invoke(eventBus, eventClass, consumer);
                    return;
                }
                if (p.length == 3 && p[0] == Class.class && java.util.function.Consumer.class.isAssignableFrom(p[2])) {
                    // (Class, priority, Consumer)
                    Object priority = p[1].isEnum() ? p[1].getEnumConstants()[0] : null;
                    java.util.function.Consumer consumer = (java.util.function.Consumer) (obj) -> handler.accept(null, obj);
                    m.invoke(eventBus, eventClass, priority, consumer);
                    return;
                }
                if (p.length == 1 && java.util.function.Consumer.class.isAssignableFrom(p[0])) {
                    // unlikely, but try
                    continue;
                }
            } catch (Throwable ignored) {}
        }
        throw new NoSuchMethodException("No compatible EventBus.register(...) found for " + eventClass.getName());
    }

    private static void handleSpeakEvent(Object event) {
        try {
            UUID playerId = extractPlayerId(event);
            if (playerId == null) return;

            MinecraftServer server = extractServer();
            if (server == null) return;
            if (!SpeechChallengeManager.hasActive(playerId)) return;

            // Try to extract decoded PCM audio bytes (16-bit mono 16kHz expected by Vosk)
            byte[] pcm = extractPcm(event);
            if (pcm != null && pcm.length > 0) {
                final MinecraftServer srv = server;
                final UUID pid = playerId;
                final byte[] audio = pcm;
                srv.execute(() -> SpeechChallengeManager.onPcmAudio(srv, pid, audio));
            }
        } catch (Throwable t) {
            // never crash voice thread
        }
    }

    private static UUID extractPlayerId(Object event) {
        try {
            Object player = invokeAny(event, "getPlayer", "getVoicePlayer");
            if (player == null) return null;
            Object uuid = invokeAny(player, "getUuid", "getUUID", "getId");
            if (uuid instanceof UUID) return (UUID) uuid;
            // Some APIs wrap Minecraft player
            Object mc = invokeAny(player, "getInstance", "getPlayer", "getServerPlayer");
            if (mc instanceof net.minecraft.server.level.ServerPlayer sp) return sp.getUUID();
            if (mc != null) {
                Object u2 = invokeAny(mc, "getUUID", "getUuid");
                if (u2 instanceof UUID) return (UUID) u2;
            }
            // try gameProfile / name-based resolution later (not ideal)
        } catch (Throwable ignored) {}
        return null;
    }

    private static MinecraftServer extractServer() {
        try {
            return net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static byte[] extractPcm(Object event) {
        try {
            // Try direct methods
            Object bytes = invokeAny(event, "getBytes", "getAudio", "getDecoded", "getPcm", "getSamples", "getDecodedSamples", "getMonoSamples");
            if (bytes instanceof byte[]) return (byte[]) bytes;
            if (bytes instanceof short[]) return shortsToBytesLE((short[]) bytes);

            // Sometimes event has decoder/decode() methods
            Object decoded = invokeAny(event, "decode", "getDecodedData");
            if (decoded instanceof byte[]) return (byte[]) decoded;
            if (decoded instanceof short[]) return shortsToBytesLE((short[]) decoded);
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object invokeAny(Object target, String... names) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                m.setAccessible(true);
                return m.invoke(target);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static byte[] shortsToBytesLE(short[] shorts) {
        byte[] out = new byte[shorts.length * 2];
        for (int i = 0; i < shorts.length; i++) {
            out[i * 2] = (byte) (shorts[i] & 0xff);
            out[i * 2 + 1] = (byte) ((shorts[i] >> 8) & 0xff);
        }
        return out;
    }
}
