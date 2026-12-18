package dev.wilds.soultorch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** config/wildssoultorch.json, created with defaults when missing and re-read when the file changes. */
public final class Config {
    private static final Logger LOG = LoggerFactory.getLogger("wildssoultorch");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long CHECK_MS = 5000;

    public boolean enabled = true;
    /**
     * SOUL: only the blocks in soulBlocks keep wild Pokemon away.
     * ANY_LIGHT: any block light at all does (exactly like monsters in the overworld: torches, lanterns, glowstone, lava...).
     */
    public String mode = "SOUL";
    /** Blocks that ward off spawns in SOUL mode. Their own light level sets how far (light level minus 1 blocks). */
    public List<String> soulBlocks = List.of("minecraft:soul_torch", "minecraft:soul_wall_torch", "minecraft:soul_lantern",
            "minecraft:soul_campfire", "minecraft:soul_fire");
    /** Write one log line for every spawn that was stopped (for testing; noisy). */
    public boolean logBlocked = false;

    private static volatile Config current = new Config();
    private static volatile long checkedAt;
    private static long loadedModified = Long.MIN_VALUE;

    public static Config get() {
        long now = System.currentTimeMillis();
        if (now - checkedAt >= CHECK_MS) {
            synchronized (Config.class) {
                if (now - checkedAt >= CHECK_MS) {
                    checkedAt = now;
                    reload(Path.of("config", "wildssoultorch.json"));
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
                if (read.mode == null) {
                    read.mode = "SOUL";
                }
                if (read.soulBlocks == null) {
                    read.soulBlocks = new Config().soulBlocks;
                }
                current = read;
                loadedModified = modified;
                LOG.info("Soul torch ward: enabled={} mode={} blocks={}", read.enabled, read.mode, read.soulBlocks);
            }
        } catch (IOException | RuntimeException e) {
            loadedModified = Long.MIN_VALUE + 1;
            LOG.error("Could not read config/wildssoultorch.json, keeping the previous settings", e);
        }
    }
}
