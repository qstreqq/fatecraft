package com.fatecraft.voice;

import com.fatecraft.FateCraft;

import java.io.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Offline speech recognition using Vosk (reflection-based so mod can load without Vosk jar).
 * Model is expected in config/fatecraft/vosk-model/ (or auto-downloaded small RU model).
 */
public final class VoskSpeechEngine {
    private static final String MODEL_DIR_NAME = "vosk-model-small-ru-0.22";
    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-ru-0.22.zip";

    private static volatile boolean initAttempted = false;
    private static volatile Object model; // org.vosk.Model
    private static volatile boolean voskAvailable = true;
    private static final Map<UUID, Object> recognizers = new ConcurrentHashMap<>(); // org.vosk.Recognizer

    private VoskSpeechEngine() {}

    public static synchronized boolean ensureModel(Path configDir) {
        if (model != null) return true;
        if (initAttempted) return model != null;
        initAttempted = true;
        if (!voskAvailable) return false;
        try {
            Class.forName("org.vosk.Model");
        } catch (Throwable t) {
            voskAvailable = false;
            FateCraft.LOGGER.warn("[WTFate] Vosk library not found. Literal voice recognition disabled (use /fatecraft voiceok).");
            return false;
        }
        try {
            Path base = configDir.resolve("fatecraft").resolve("vosk");
            Path modelDir = base.resolve(MODEL_DIR_NAME);
            if (!Files.isDirectory(modelDir)) {
                FateCraft.LOGGER.info("[WTFate] Vosk model not found at {}. Attempting download...", modelDir);
                downloadAndExtractModel(base, modelDir);
            }
            if (Files.isDirectory(modelDir)) {
                Class<?> modelClass = Class.forName("org.vosk.Model");
                Constructor<?> ctor = modelClass.getConstructor(String.class);
                model = ctor.newInstance(modelDir.toString());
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

    public static synchronized Object getRecognizer(UUID playerId) {
        if (model == null) return null;
        return recognizers.computeIfAbsent(playerId, id -> {
            try {
                Class<?> recClass = Class.forName("org.vosk.Recognizer");
                Constructor<?> ctor = recClass.getConstructor(Class.forName("org.vosk.Model"), float.class);
                return ctor.newInstance(model, 16000.0f);
            } catch (Throwable t) {
                FateCraft.LOGGER.error("[WTFate] Failed to create Vosk recognizer", t);
                return null;
            }
        });
    }

    public static void reset(UUID playerId) {
        Object r = recognizers.remove(playerId);
        if (r != null) {
            try { r.getClass().getMethod("close").invoke(r); } catch (Throwable ignored) {}
        }
    }

    /**
     * Feed PCM 16-bit mono 16kHz audio. Returns recognized text fragment (may be empty).
     */
    public static synchronized String acceptPcm(UUID playerId, byte[] pcm16leMono16k) {
        Object r = getRecognizer(playerId);
        if (r == null || pcm16leMono16k == null || pcm16leMono16k.length == 0) return "";
        try {
            Method accept = r.getClass().getMethod("acceptWaveForm", byte[].class, int.class);
            Object accepted = accept.invoke(r, pcm16leMono16k, pcm16leMono16k.length);
            boolean finalResult = accepted instanceof Boolean && (Boolean) accepted;
            Method getResult = r.getClass().getMethod(finalResult ? "getResult" : "getPartialResult");
            String json = String.valueOf(getResult.invoke(r));
            return extractText(json);
        } catch (Throwable t) {
            return "";
        }
    }

    public static synchronized String finalResult(UUID playerId) {
        Object r = recognizers.get(playerId);
        if (r == null) return "";
        try {
            Method m = r.getClass().getMethod("getFinalResult");
            return extractText(String.valueOf(m.invoke(r)));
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
        for (Object r : recognizers.values()) {
            try { r.getClass().getMethod("close").invoke(r); } catch (Throwable ignored) {}
        }
        recognizers.clear();
        if (model != null) {
            try { model.getClass().getMethod("close").invoke(model); } catch (Throwable ignored) {}
            model = null;
        }
    }
}
