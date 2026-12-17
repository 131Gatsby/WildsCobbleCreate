package dev.wilds.aggro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/wildsaggro.json, created with defaults when missing and re-read when the file changes. */
public final class Config {
    private static final Logger LOG = LoggerFactory.getLogger("wildsaggro");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long CHECK_MS = 5000;

    /** A wild Pokemon may attack unprovoked only if its level is more than this above the party average. */
    public int levelMargin = 5;
    /** Wild Pokemon below this level never attack unprovoked (on top of Fight or Flight's own minimum). */
    public int minimumAggressiveLevel = 15;
    /** Write one log line for every check (for testing; noisy). */
    public boolean logDecisions = false;
    /** When true, alpha Pokemon ignore the level rule (they use Fight or Flight's own rules). */
    public boolean exemptAlphas = false;

    /** Players in a Cobblemon battle cannot be targeted by mobs or wild Pokemon, and mobs already after them stop. */
    public boolean protectBattlingPlayers = true;
    /** Mobs (and their arrows, explosions, ...) cannot hurt a player while that player is in a Cobblemon battle. */
    public boolean protectFromMobDamage = true;

    private static volatile Config current = new Config();
    private static volatile long checkedAt;
    private static long loadedModified = Long.MIN_VALUE;

    public static Config get() {
        long now = System.currentTimeMillis();
        if (now - checkedAt >= CHECK_MS) {
            synchronized (Config.class) {
                if (now - checkedAt >= CHECK_MS) {
                    checkedAt = now;
                    reload(Path.of("config", "wildsaggro.json"));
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
                read.levelMargin = Math.max(0, read.levelMargin);
                read.minimumAggressiveLevel = Math.max(1, read.minimumAggressiveLevel);
                current = read;
                loadedModified = modified;
                LOG.info("Wild Pokemon attack unprovoked only from level {} and above party average + {} levels (alphas exempt: {})",
                        read.minimumAggressiveLevel, read.levelMargin, read.exemptAlphas);
            }
        } catch (IOException | RuntimeException e) {
            loadedModified = Long.MIN_VALUE + 1; // do not spam: keep the last good settings
            LOG.error("Could not read config/wildsaggro.json, keeping the previous settings", e);
        }
    }
}
