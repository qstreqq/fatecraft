package com.fatecraft.voice;

import com.fatecraft.FateCraft;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioFormat;
import java.io.*;
import java.net.URL;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Offline speech recognition using Vosk.
 * Model is expected in config/fatecraft/vosk-model/ (or auto-downloaded small RU model).
 *
 * This is intentionally best-effort: if Vosk/model is unavailable, challenges can fall back.
 */
public final class VoskSpeechEngine {
    private static final String MODEL_DIR_NAME = "vosk-model-small-ru-0.22";
    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-ru-0.22.zip";

    private static volatile boolean initAttempted = false;
    private static volatile Model model;
    private static final Map<UUID, Recognizer> recognizers = new ConcurrentHashMap<>();

    private VoskSpeechEngine() {}

    public static synchronized boolean ensureModel(Path configDir) {
        if (model != null) return true;
        if (initAttempted) return model != null;
        initAttempted = true;
        try {
            Path base = configDir.resolve("fatecraft").resolve("vosk");
            Path modelDir = base.resolve(MODEL_DIR_NAME);
            if (!Files.isDirectory(modelDir)) {
                FateCraft.LOGGER.info("[WTFate] Vosk model not found at {}. Attempting download...", modelDir);
                downloadAndExtractModel(base, modelDir);
            }
            if (Files.isDirectory(modelDir)) {
                model = new Model(modelDir.toString());
                FateCraft.LOGGER.info("[WTFate] Vosk model loaded from {}", modelDir);
                return true;
            }
            FateCraft.LOGGER.warn("[WTFate] Vosk model unavailable. Speech challenges will use fallback confirmation.");
            return false;
        } catch (Throwable t) {
            FateCraft.LOGGER.error("[WTFate] Failed to init Vosk model", t);
            return false;
        }
    }

    private static void downloadAndExtractModel(Path base, Path modelDir) {
        try {
            Files.createDirectories(base);
            Path zip = base.resolve(MODEL_DIR_NAME + ".zip");
            if (!Files.exists(zip)) {
                FateCraft.LOGGER.info("[WTFate] Downloading Vosk RU model (~45MB) from {} ...", MODEL_URL);
                try (InputStream in = new URL(MODEL_URL).openStream()) {
                    Files.copy(in, zip, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            // extract
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zip))) {
                ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    Path out = base.resolve(e.getName()).normalize();
                    if (!out.startsWith(base)) continue; // zip slip guard
                    if (e.isDirectory()) {
                        Files.createDirectories(out);
                    } else {
                        Files.createDirectories(out.getParent());
                        Files.copy(zis, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            // Some zips unpack with a top-level dir; normalize
            if (!Files.isDirectory(modelDir)) {
                // try to find a dir that contains "am" or "conf"
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(base)) {
                    for (Path p : ds) {
                        if (Files.isDirectory(p) && Files.exists(p.resolve("conf"))) {
                            if (!p.equals(modelDir)) {
                                Files.move(p, modelDir, StandardCopyOption.REPLACE_EXISTING);
                            }
                            break;
                        }
                    }
                }
            }
            FateCraft.LOGGER.info("[WTFate] Vosk model ready at {}", modelDir);
        } catch (Throwable t) {
            FateCraft.LOGGER.error("[WTFate] Could not download/extract Vosk model: {}", t.toString());
        }
    }

    public static boolean isReady() {
        return model != null;
    }

    public static synchronized Recognizer getRecognizer(UUID playerId) {
        if (model == null) return null;
        return recognizers.computeIfAbsent(playerId, id -> {
            try {
                return new Recognizer(model, 16000.0f);
            } catch (Throwable t) {
                FateCraft.LOGGER.error("[WTFate] Failed to create Vosk recognizer", t);
                return null;
            }
        });
    }

    public static void reset(UUID playerId) {
        Recognizer r = recognizers.remove(playerId);
        if (r != null) {
            try { r.close(); } catch (Throwable ignored) {}
        }
    }

    /**
     * Feed PCM 16-bit mono 16kHz audio. Returns recognized text fragment (may be empty).
     */
    public static synchronized String acceptPcm(UUID playerId, byte[] pcm16leMono16k) {
        Recognizer r = getRecognizer(playerId);
        if (r == null || pcm16leMono16k == null || pcm16leMono16k.length == 0) return "";
        try {
            boolean finalResult = r.acceptWaveForm(pcm16leMono16k, pcm16leMono16k.length);
            String json = finalResult ? r.getResult() : r.getPartialResult();
            return extractText(json);
        } catch (Throwable t) {
            return "";
        }
    }

    public static synchronized String finalResult(UUID playerId) {
        Recognizer r = recognizers.get(playerId);
        if (r == null) return "";
        try {
            return extractText(r.getFinalResult());
        } catch (Throwable t) {
            return "";
        }
    }

    private static String extractText(String json) {
        if (json == null) return "";
        // very small JSON parse: look for "text":"..." or "partial":"..."
        String key = "\"text\"";
        int i = json.indexOf(key);
        if (i < 0) { key = "\"partial\""; i = json.indexOf(key); }
        if (i < 0) return "";
        int colon = json.indexOf(':', i);
        int q1 = json.indexOf('"', colon + 1);
        int q2 = json.indexOf('"', q1 + 1);
        if (q1 < 0 || q2 < 0) return "";
        return json.substring(q1 + 1, q2).trim().toLowerCase();
    }

    public static void shutdown() {
        for (Recognizer r : recognizers.values()) {
            try { r.close(); } catch (Throwable ignored) {}
        }
        recognizers.clear();
        if (model != null) {
            try { model.close(); } catch (Throwable ignored) {}
            model = null;
        }
    }
}
