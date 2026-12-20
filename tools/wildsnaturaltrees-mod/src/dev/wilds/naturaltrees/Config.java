package dev.wilds.naturaltrees;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/wildsnaturaltrees.json, created with defaults when missing and re-read when the file changes. */
public final class Config {
    private static final Logger LOG = LoggerFactory.getLogger("wildsnaturaltrees");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long CHECK_MS = 5000;

    public boolean enabled = true;
    /** Most log blocks looked at when deciding whether a cluster of logs is a natural tree. */
    public int maxScan = 1500;
    /** One log line for every Veinminer chain that was stopped (for testing). */
    public boolean logDenied = false;

    private static volatile Config current = new Config();
    private static volatile long checkedAt;
    private static long loadedModified = Long.MIN_VALUE;

    public static Config get() {
        long now = System.currentTimeMillis();
        if (now - checkedAt >= CHECK_MS) {
            synchronized (Config.class) {
                if (now - checkedAt >= CHECK_MS) {
                    checkedAt = now;
                    reload(Path.of("config", "wildsnaturaltrees.json"));
                }
            }
        }
        return current;
    }

    static void reload(Path file) {
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.toAbsolutePath().getParent());
                Files.writeString(file, GSON.toJson(new Config()));
            }
            long modified = Files.getLastModifiedTime(file).toMillis();
            if (modified == loadedModified) {
                return;
            }
            try (Reader in = Files.newBufferedReader(file)) {
                Config read = GSON.fromJson(in, Config.class);
                if (read == null) {
                    read = new Config();
                }
                read.maxScan = Math.max(10, read.maxScan);
                current = read;
                loadedModified = modified;
                LOG.info("Natural trees only: enabled={} maxScan={}", read.enabled, read.maxScan);
            }
        } catch (IOException | RuntimeException e) {
            loadedModified = Long.MIN_VALUE + 1;
            LOG.error("Could not read config/wildsnaturaltrees.json, keeping the previous settings", e);
        }
    }
}
