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
 * Plasmo Voice 2.x has a server API (su.plo.voice.api...). Because API versions differ across modpacks,
 * this bridge tries multiple hook strategies:
 *  1) Register a server addon and subscribe to PlayerSpeakEvent / ServerActivation events (reflection).
 *  2) If unavailable, no-op (challenges can still be force-completed by admin command).
 *
 * NOTE: This is intentionally defensive; it must never crash the server when Plasmo API differs.
 */
public final class PlasmoVoiceBridge {
    private static volatile boolean initialized = false;

    private PlasmoVoiceBridge() {}

    public static void tryInit() {
        if (initialized) return;
        initialized = true;

        try {
            // Check if Plasmo Voice server API is present
            Class<?> pvServerClass = Class.forName("su.plo.voice.api.server.PlasmoVoiceServer");
            Object serverInstance = null;
            try {
                Method getInstance = pvServerClass.getMethod("getInstance");
                serverInstance = getInstance.invoke(null);
            } catch (Throwable ignored) {
                // some versions expose differently
            }
            if (serverInstance == null) {
                FateCraft.LOGGER.info("[WTFate] Plasmo Voice API found but server instance not available yet; speech bridge will stay passive.");
                return;
            }

            Object eventBus = null;
            try {
                Method getEventBus = serverInstance.getClass().getMethod("getEventBus");
                eventBus = getEventBus.invoke(serverInstance);
            } catch (Throwable ignored) {}

            if (eventBus == null) {
                FateCraft.LOGGER.info("[WTFate] Plasmo Voice event bus not accessible; speech bridge passive.");
                return;
            }

            // Try to subscribe to PlayerSpeakEvent (common in PV 2.1.x)
            boolean hooked = tryHookPlayerSpeakEvent(eventBus);
            if (!hooked) {
                hooked = tryHookGenericSpeakEvents(eventBus);
            }

            if (hooked) {
                FateCraft.LOGGER.info("[WTFate] Plasmo Voice speech bridge hooked (literal STT enabled when model is ready).");
            } else {
                FateCraft.LOGGER.warn("[WTFate] Plasmo Voice detected but no compatible speech event hook found. " +
                        "Voice challenges will require /fatecraft voiceok <player> confirmation.");
            }
        } catch (ClassNotFoundException e) {
            FateCraft.LOGGER.info("[WTFate] Plasmo Voice API not present; speech literal-detect bridge disabled.");
        } catch (Throwable t) {
            FateCraft.LOGGER.warn("[WTFate] Failed to init Plasmo Voice bridge: {}", t.toString());
        }
    }

    private static boolean tryHookPlayerSpeakEvent(Object eventBus) {
        String[] candidates = new String[] {
                "su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent",
                "su.plo.voice.api.server.event.audio.capture.PlayerSpeakEvent",
                "su.plo.voice.api.server.event.connection.UdpClientSpeechEvent"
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
        // As a last resort, scan declared methods on eventBus for "register" and try common names.
        return false;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void subscribe(Object eventBus, Class<?> eventClass, BiConsumer<Object, Object> handler) throws Exception {
        // Try EventBus#register(Class, Consumer) / register(Class, EventPriority, Consumer) etc.
        for (Method m : eventBus.getClass().getMethods()) {
            if (!m.getName().equals("register")) continue;
            Class<?>[] p = m.getParameterTypes();
            try {
                if (p.length == 2 && p[0] == Class.class && java.util.function.Consumer.class.isAssignableFrom(p[1])) {
                    java.util.function.Consumer consumer = (java.util.function.Consumer) (obj) -> handler.accept(null, obj);
                    m.invoke(eventBus, eventClass, consumer);
                    return;
                }
                if (p.length == 3 && p[0] == Class.class && p[2] == java.util.function.Consumer.class) {
                    // (Class, priority, Consumer)
                    Object priority = p[1].isEnum() ? p[1].getEnumConstants()[0] : null;
                    java.util.function.Consumer consumer = (java.util.function.Consumer) (obj) -> handler.accept(null, obj);
                    m.invoke(eventBus, eventClass, priority, consumer);
                    return;
                }
            } catch (Throwable ignored) {}
        }
        throw new NoSuchMethodException("No compatible EventBus.register(...) found");
    }

    private static void handleSpeakEvent(Object event) {
        try {
            // Try to get player UUID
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
                // process on server thread
                srv.execute(() -> SpeechChallengeManager.onPcmAudio(srv, pid, audio));
            }
        } catch (Throwable t) {
            // never crash voice thread
        }
    }

    private static UUID extractPlayerId(Object event) {
        try {
            // event.getPlayer().getInstance().getUUID() or event.getPlayer().getUuid()
            Object player = invokeAny(event, "getPlayer", "getVoicePlayer");
            if (player == null) return null;
            Object uuid = invokeAny(player, "getUuid", "getUUID");
            if (uuid instanceof UUID) return (UUID) uuid;
            // Some APIs wrap Minecraft player
            Object mc = invokeAny(player, "getInstance", "getPlayer", "getServerPlayer");
            if (mc instanceof net.minecraft.server.level.ServerPlayer sp) return sp.getUUID();
            if (mc != null) {
                Object u2 = invokeAny(mc, "getUUID", "getUuid");
                if (u2 instanceof UUID) return (UUID) u2;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static MinecraftServer extractServer() {
        try {
            // Best effort: use current server from Forge
            return net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static byte[] extractPcm(Object event) {
        try {
            // Try direct methods
            Object bytes = invokeAny(event, "getBytes", "getAudio", "getDecoded", "getPcm", "getSamples");
            if (bytes instanceof byte[]) return (byte[]) bytes;
            if (bytes instanceof short[]) return shortsToBytesLE((short[]) bytes);

            // Try packet.getData() (opus/encoded) - cannot decode without opus; skip
            Object packet = invokeAny(event, "getPacket");
            if (packet != null) {
                Object data = invokeAny(packet, "getData", "getBytes");
                if (data instanceof byte[]) {
                    // Could be opus-encoded; only use if event also exposes decoder. Skip to be safe.
                    return null;
                }
            }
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
