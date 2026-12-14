package com.fatecraft.voice;

import com.fatecraft.FateCraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages active "say the phrase" challenges (used by Plasmo Voice events).
 * Detection is literal (keyword/phrase matching from recognized speech).
 */
public final class SpeechChallengeManager {
    private static final Map<UUID, SpeechChallenge> ACTIVE = new ConcurrentHashMap<>();
    private static volatile boolean bridgeInitialized = false;

    private SpeechChallengeManager() {}

    public static void initBridgeIfNeeded() {
        if (PlasmoVoiceBridge.isHooked()) {
            bridgeInitialized = true;
            return;
        }
        try {
            PlasmoVoiceBridge.tryInit();
        } catch (Throwable t) {
            if (!bridgeInitialized) {
                FateCraft.LOGGER.warn("[WTFate] Plasmo Voice speech bridge not initialized: {}", t.toString());
            }
        }
        bridgeInitialized = PlasmoVoiceBridge.isHooked();
    }

    public static void startChallenge(ServerPlayer player, String displayText, List<String> requiredKeywords,
                                      int timeoutSeconds, Runnable onSuccess, Runnable onFail) {
        initBridgeIfNeeded();
        UUID id = player.getUUID();
        SpeechChallenge ch = new SpeechChallenge(id, displayText, requiredKeywords, timeoutSeconds * 20, onSuccess, onFail);
        ACTIVE.put(id, ch);
        VoskSpeechEngine.reset(id);

        player.displayClientMessage(Component.literal("§d[WTFate] §fГолосовое испытание! Скажи фразу:"), false);
        player.displayClientMessage(Component.literal("§e» §6" + displayText), false);
        if (VoskSpeechEngine.isReady() && PlasmoVoiceBridge.isHooked()) {
            player.displayClientMessage(Component.literal("§7(Слушаю голос через Plasmo Voice. Можно также написать фразу в чат.)"), false);
        } else {
            player.displayClientMessage(Component.literal("§7(Авто-распознавание голоса пока не готово — §eнапиши фразу в чат§7, и я засчитаю.)"), false);
            player.displayClientMessage(Component.literal("§8(Админ может подтвердить вручную: /fatecraft voiceok <ник>)"), false);
        }
    }

    public static boolean hasActive(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    @Nullable
    public static SpeechChallenge get(UUID playerId) {
        return ACTIVE.get(playerId);
    }

    public static void onRecognizedText(MinecraftServer server, UUID playerId, String text) {
        if (text == null || text.isBlank()) return;
        SpeechChallenge ch = ACTIVE.get(playerId);
        if (ch == null || ch.completed) return;
        ch.lastHeard = text.toLowerCase(Locale.ROOT);

        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            // debug-ish actionbar
            player.displayClientMessage(Component.literal("§8[слух] §7" + trimForUi(ch.lastHeard)), true);
        }

        for (String keyword : ch.requiredKeywords) {
            if (keyword == null || keyword.isBlank()) continue;
            if (ch.lastHeard.contains(keyword.toLowerCase(Locale.ROOT))) {
                completeSuccess(server, ch);
                return;
            }
        }
    }

    public static void onPcmAudio(MinecraftServer server, UUID playerId, byte[] pcm16leMono16k) {
        SpeechChallenge ch = ACTIVE.get(playerId);
        if (ch == null || ch.completed) return;
        if (!VoskSpeechEngine.isReady()) return;
        String text = VoskSpeechEngine.acceptPcm(playerId, pcm16leMono16k);
        if (text != null && !text.isBlank()) {
            onRecognizedText(server, playerId, text);
        }
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        List<UUID> toRemove = new ArrayList<>();
        for (SpeechChallenge ch : ACTIVE.values()) {
            if (ch.completed) { toRemove.add(ch.playerId); continue; }
            ch.ticksLeft--;
            if (ch.ticksLeft <= 0) {
                ch.completed = true;
                toRemove.add(ch.playerId);
                ServerPlayer p = server.getPlayerList().getPlayer(ch.playerId);
                if (p != null) {
                    p.displayClientMessage(Component.literal("§c[WTFate] §fВремя вышло. Фраза не засчитана."), false);
                }
                try { ch.onFail.run(); } catch (Throwable t) { FateCraft.LOGGER.error("Speech challenge fail callback error", t); }
                VoskSpeechEngine.reset(ch.playerId);
            } else if (ch.ticksLeft % (20 * 10) == 0) {
                ServerPlayer p = server.getPlayerList().getPlayer(ch.playerId);
                if (p != null) {
                    p.displayClientMessage(Component.literal("§d[WTFate] §7Напомню фразу: §e" + ch.displayText + " §7(осталось " + (ch.ticksLeft / 20) + "с)"), false);
                }
            }
        }
        for (UUID id : toRemove) ACTIVE.remove(id);
    }

    public static boolean forceComplete(UUID playerId, MinecraftServer server) {
        SpeechChallenge ch = ACTIVE.get(playerId);
        if (ch == null || ch.completed) return false;
        completeSuccess(server, ch);
        return true;
    }

    private static void completeSuccess(MinecraftServer server, SpeechChallenge ch) {
        ch.completed = true;
        ACTIVE.remove(ch.playerId);
        VoskSpeechEngine.reset(ch.playerId);
        ServerPlayer p = server.getPlayerList().getPlayer(ch.playerId);
        if (p != null) {
            p.displayClientMessage(Component.literal("§a[WTFate] §fФраза засчитана! §7(услышал: " + trimForUi(ch.lastHeard) + ")"), false);
        }
        try { ch.onSuccess.run(); } catch (Throwable t) { FateCraft.LOGGER.error("Speech challenge success callback error", t); }
    }

    private static String trimForUi(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 60 ? s.substring(0, 60) + "..." : s;
    }

    public static void ensureModelLoadedAsync(Path configDir) {
        // background load/download
        Thread t = new Thread(() -> VoskSpeechEngine.ensureModel(configDir), "wtfate-vosk-init");
        t.setDaemon(true);
        t.start();
    }

    public static String getStatus() {
        return "VoskReady=" + VoskSpeechEngine.isReady()
                + ", PlasmoHooked=" + PlasmoVoiceBridge.isHooked()
                + ", PlasmoPresent=" + PlasmoVoiceBridge.isPlasmoPresent()
                + ", ActiveChallenges=" + ACTIVE.size();
    }
}
