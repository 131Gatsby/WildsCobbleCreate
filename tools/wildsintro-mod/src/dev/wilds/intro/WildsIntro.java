package dev.wilds.intro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * WildLands scenes (loading-screen video + music, future cutscenes) and the Mods-list switch for the intro.
 *
 * Scenes are NOT in the modpack: the server hosts them (WildsPack plugin, GET /scenes/index.json and /scenes/<name>/<file>).
 * When you join a WildLands server this mod downloads the chosen scene into wildscenes/<name>/, checks every file's sha256 against
 * the server's index and only then writes wildscenes/<name>/scene.lock. The early library (wildsloadsound) decides at each
 * start, before the loading window opens, whether the scene is complete and valid; if not (first install, deleted or damaged files)
 * the normal fox loading screen is used.
 */
@Mod(value = "wildsintro", dist = Dist.CLIENT)
public class WildsIntro {
    static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ENABLE = B
            .comment("Play the WildLands video intro (with music) while the game loads. Applies the next time the game starts.")
            .translation("wildsintro.configuration.enableIntro")
            .define("enableIntro", true);
    static final ModConfigSpec.ConfigValue<String> SCENE = B
            .comment("Name of the scene folder (wildscenes/<name>) used for the loading screen. The server supplies it; leave as is unless told otherwise.")
            .translation("wildsintro.configuration.scene")
            .define("scene", "loading-intro");
    static final ModConfigSpec.IntValue VOLUME = B
            .comment("Loudness of the intro music, 0-100 (percent). First play: 100. After the first play it drops to 25 unless you pick a value yourself. Applies the next time the game starts.")
            .translation("wildsintro.configuration.introVolume")
            .defineInRange("introVolume", 100, 0, 100);
    static final ModConfigSpec SPEC = B.build();

    static final Path STATE = FMLPaths.GAMEDIR.get().resolve("config").resolve("wildsintro-state");
    static volatile long ignoreReloadUntil;
    static volatile boolean appliedDrop;

    public WildsIntro(IEventBus bus, ModContainer container) {
        upgradeCheck();
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        bus.addListener(WildsIntro::onReload);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(WildsIntro::onLogin);
        NeoForge.EVENT_BUS.addListener(WildsIntro::onTick);
    }

    /** Before the config exists: a config file from the old version (no introVolume) means the intro was already heard, so mark it played (the early library then uses 25%). */
    static void upgradeCheck() {
        try {
            Path cfg = FMLPaths.CONFIGDIR.get().resolve("wildsintro-client.toml");
            if (Files.isRegularFile(cfg) && !Files.readString(cfg, StandardCharsets.UTF_8).contains("introVolume")) {
                Files.createDirectories(STATE); Files.write(STATE.resolve("played"), new byte[]{'1'});
            }
        } catch (Throwable ex) { System.out.println("[wildsintro] upgrade check skipped: " + ex); }
    }

    /** The player changed settings in the Config screen (not our own write): the volume value is theirs from now on, whatever it is. */
    static void onReload(ModConfigEvent.Reloading e) {
        if (e.getConfig().getSpec() != SPEC || System.currentTimeMillis() < ignoreReloadUntil) return;
        try { Files.createDirectories(STATE); Files.write(STATE.resolve("volume-chosen"), new byte[]{'1'}); } catch (Throwable ignored) {}
    }

    /** Once the intro has played and the player never picked a volume, show 25 in the slider (written by this mod, the only writer of the config). */
    static int tickCount;
    static void onTick(ClientTickEvent.Post e) {
        if (appliedDrop || ++tickCount % 40 != 0) return;
        try {
            if (Files.exists(STATE.resolve("volume-chosen"))) { appliedDrop = true; return; }
            if (Files.exists(STATE.resolve("played"))) {
                appliedDrop = true;
                if (VOLUME.get() != 25) { ignoreReloadUntil = System.currentTimeMillis() + 4000; VOLUME.set(25); SPEC.save(); }
            }
        } catch (Throwable ex) { System.out.println("[wildsintro] could not store the 25% volume: " + ex); }
    }

    static volatile boolean syncing;

    static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        ServerData sd = Minecraft.getInstance().getCurrentServer();
        if (sd == null || sd.ip == null) return;
        String ip = sd.ip.toLowerCase(Locale.ROOT).trim(), host = ip, port = "";
        int c = ip.lastIndexOf(':'); if (c > 0) { host = ip.substring(0, c); port = ip.substring(c + 1); }
        int httpPort;
        if (host.equals("wilds.dev") || host.endsWith(".wilds.dev")) httpPort = 25576;
        else if ((host.equals("127.0.0.1") || host.equals("localhost")) && port.equals("25999")) httpPort = 25581; // staging
        else return;
        if (syncing) return; syncing = true;
        final String base = "http://" + host + ":" + httpPort, scene = SCENE.get();
        Thread t = new Thread(() -> { try { syncScene(base, scene); } catch (Throwable ex) { System.out.println("[wildsintro] scene download skipped: " + ex); } finally { syncing = false; } }, "wildsintro-scenes");
        t.setDaemon(true); t.start();
    }

    static String sha256(Path f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(f)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        StringBuilder sb = new StringBuilder(); for (byte x : md.digest()) sb.append(String.format("%02x", x)); return sb.toString();
    }

    static InputStream open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(20000);
        if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode() + " for " + url);
        return c.getInputStream();
    }

    /** Downloads the scene's files that are missing or differ from the server's index, verifies sha256, then writes scene.lock last. */
    static void syncScene(String base, String scene) throws Exception {
        if (!scene.matches("[A-Za-z0-9._-]{1,100}")) return;
        String idx;
        try (InputStream in = open(base + "/scenes/index.json")) { idx = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        // the index is machine-written by the server plugin: {"format":1,"scenes":{"<name>":{"files":{"<file>":{"sha256":"..","size":N},...}},...}}
        int si = idx.indexOf("\"" + scene + "\":{\"files\":{");
        if (si < 0) { System.out.println("[wildsintro] server has no scene '" + scene + "'"); return; }
        String rest = idx.substring(si + scene.length() + 13), body = rest.substring(0, Math.max(0, rest.indexOf("}}")  + 0));
        java.util.LinkedHashMap<String, String> files = new java.util.LinkedHashMap<>();
        java.util.regex.Matcher fm = java.util.regex.Pattern.compile("\"([A-Za-z0-9._-]{1,100})\":\\{\"sha256\":\"([0-9a-f]{64})\"").matcher(rest.substring(0, rest.indexOf("}}}") >= 0 ? rest.indexOf("}}}") : rest.length()));
        while (fm.find()) files.put(fm.group(1), fm.group(2));
        if (!files.containsKey("scene.json")) { System.out.println("[wildsintro] scene '" + scene + "' on the server has no scene.json"); return; }
        Path dir = FMLPaths.GAMEDIR.get().resolve("wildscenes").resolve(scene);
        Files.createDirectories(dir);
        StringBuilder lock = new StringBuilder(); boolean allOk = true;
        for (java.util.Map.Entry<String, String> en : files.entrySet()) {
            String name = en.getKey(); String want = en.getValue();
            if (!name.matches("[A-Za-z0-9._-]{1,100}") || name.equals("scene.lock") || name.endsWith(".part")) continue;
            Path f = dir.resolve(name);
            if (!(Files.isRegularFile(f) && sha256(f).equals(want))) { allOk = false; break; }
        }
        Path lockFile = dir.resolve("scene.lock");
        if (allOk && Files.isRegularFile(lockFile)) return; // already up to date
        Files.deleteIfExists(lockFile); // scene counts as invalid while files change
        for (java.util.Map.Entry<String, String> en : files.entrySet()) {
            String name = en.getKey(); String want = en.getValue();
            if (!name.matches("[A-Za-z0-9._-]{1,100}") || name.equals("scene.lock") || name.endsWith(".part")) continue;
            Path f = dir.resolve(name);
            if (!(Files.isRegularFile(f) && sha256(f).equals(want))) {
                System.out.println("[wildsintro] downloading scene file " + scene + "/" + name);
                Path part = dir.resolve(name + ".part");
                try (InputStream in = open(base + "/scenes/" + scene + "/" + name)) { Files.copy(in, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
                if (!sha256(part).equals(want)) { Files.deleteIfExists(part); throw new IOException("hash mismatch for " + name); }
                Files.move(part, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            lock.append(want).append("  ").append(name).append('\n');
        }
        Files.writeString(lockFile, lock.toString(), StandardCharsets.UTF_8);
        System.out.println("[wildsintro] scene '" + scene + "' ready, it is used from the next game start");
    }
}
