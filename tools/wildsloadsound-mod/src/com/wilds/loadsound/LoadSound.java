package com.wilds.loadsound;

import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.*;
import net.neoforged.neoforgespi.earlywindow.GraphicsBootstrapper;

/**
 * Early (pre-window) scene guard + loading music.
 * Runs before FML picks the early window provider, and every launch decides the provider:
 * the custom video loading screen is used only when the player has it switched on (config/wildsintro-client.toml enableIntro)
 * AND the chosen scene (wildscenes/<scene>/, downloaded from the server by the wildsintro mod) is complete and matches the sha256
 * lock written when it was downloaded. Anything else (first install, deleted or corrupt files) falls back to the normal fox screen.
 * The scene's audio plays on a daemon thread and stops when the main menu is reached (log says "Game took").
 */
public class LoadSound implements GraphicsBootstrapper {
    @Override public String name() { return "wildsloadsound"; }

    private static final java.util.regex.Pattern FILE = java.util.regex.Pattern.compile("[A-Za-z0-9._-]{1,100}");
    private static final java.nio.file.Path GAME = java.nio.file.Paths.get("").toAbsolutePath();

    private static String read(java.nio.file.Path p) { try { return new String(java.nio.file.Files.readAllBytes(p), java.nio.charset.StandardCharsets.UTF_8); } catch (Exception e) { return null; } }
    private static String find(String text, String key) {
        if (text == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(text);
        return m.find() ? m.group(1) : null;
    }
    private static String sha256(java.nio.file.Path f) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        try (InputStream in = java.nio.file.Files.newInputStream(f)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        StringBuilder sb = new StringBuilder(); for (byte x : md.digest()) sb.append(String.format("%02x", x)); return sb.toString();
    }

    /** A verified loading-screen scene: absolute paths of its video and audio. */
    static final class Scene { java.nio.file.Path video, audio; }

    /** Returns the scene when scene.json is a loading-screen scene and every file matches scene.lock; otherwise null (reason printed). */
    static Scene loadScene(String name) {
        try {
            if (!FILE.matcher(name).matches()) { System.out.println("[wildsloadsound] bad scene name"); return null; }
            java.nio.file.Path dir = GAME.resolve("wildscenes").resolve(name);
            String json = read(dir.resolve("scene.json")), lock = read(dir.resolve("scene.lock"));
            if (json == null || lock == null) { System.out.println("[wildsloadsound] scene '" + name + "' not downloaded yet, using the normal loading screen"); return null; }
            if (!"loading-screen".equals(find(json, "type"))) { System.out.println("[wildsloadsound] scene '" + name + "' is not a loading-screen scene"); return null; }
            String v = find(json, "video"), a = find(json, "audio");
            if (v == null || !FILE.matcher(v).matches() || (a != null && !FILE.matcher(a).matches())) { System.out.println("[wildsloadsound] scene.json has bad file names"); return null; }
            java.util.Map<String, String> want = new java.util.HashMap<>();
            for (String line : lock.split("\\r?\\n")) { String[] p = line.trim().split("\\s+"); if (p.length == 2) want.put(p[1], p[0]); }
            java.util.List<String> need = new java.util.ArrayList<>(java.util.List.of("scene.json", v)); if (a != null) need.add(a);
            for (String f : need) {
                java.nio.file.Path fp = dir.resolve(f);
                if (!want.containsKey(f) || !java.nio.file.Files.isRegularFile(fp) || !want.get(f).equals(sha256(fp))) { System.out.println("[wildsloadsound] scene file " + f + " missing or does not match its hash, using the normal loading screen"); return null; }
            }
            Scene s = new Scene(); s.video = dir.resolve(v); s.audio = a == null ? null : dir.resolve(a); return s;
        } catch (Throwable t) { System.out.println("[wildsloadsound] scene check failed: " + t); return null; }
    }

    private static void writeScelConfig(Scene s) throws Exception {
        String img = GAME.resolve("config").resolve("simple-custom-early-loading").relativize(s.video).toString().replace(java.io.File.separatorChar, '/').replace("\\", "\\\\").replace("\"", "\\\"");
        String json = "{\n \"elements\": [ { \"image\": \"" + img + "\", \"position\": { \"position_anchor\": \"TOP_LEFT\", \"position_unit\": \"PIXELS\", \"x\": 0, \"y\": 0, \"size_unit\": \"PERCENTAGE\", \"width\": 100, \"height\": 100 } } ],\n"
            + " \"progress_bar\": { \"bar_count\": 3, \"position\": { \"position_anchor\": \"BOTTOM_CENTER\", \"position_unit\": \"PERCENTAGE\", \"x\": 50, \"y\": 97 } },\n"
            + " \"performance_bar\": false, \"fox\": false, \"log_messages\": false, \"forge_version\": false\n}\n";
        java.nio.file.Path cfg = GAME.resolve("config").resolve("simple-custom-early-loading.json");
        java.nio.file.Files.createDirectories(cfg.getParent());
        java.nio.file.Files.write(cfg, json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Override public void bootstrap(String[] args) {
        String cfg = read(GAME.resolve("config").resolve("wildsintro-client.toml"));
        boolean enabled = cfg == null || !java.util.regex.Pattern.compile("(?m)^\\s*enableIntro\\s*=\\s*false").matcher(cfg).find();
        String sc = null;
        if (cfg != null) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^\\s*scene\\s*=\\s*\"([^\"]*)\"").matcher(cfg); if (m.find()) sc = m.group(1); }
        if (sc == null || sc.isEmpty()) sc = "loading-intro";
        Scene scene = enabled ? loadScene(sc) : null;
        boolean on = scene != null;
        try {
            if (on) writeScelConfig(scene);
        } catch (Throwable t) { System.out.println("[wildsloadsound] could not write loading screen config: " + t); on = false; }
        String want = on ? "SimpleCustomEarlyLoading" : "fmlearlywindow";
        try {
            if (!want.equals(net.neoforged.fml.loading.FMLConfig.getConfigValue(net.neoforged.fml.loading.FMLConfig.ConfigValue.EARLY_WINDOW_PROVIDER)))
                net.neoforged.fml.loading.FMLConfig.updateConfig(net.neoforged.fml.loading.FMLConfig.ConfigValue.EARLY_WINDOW_PROVIDER, want);
        } catch (Throwable t) { System.out.println("[wildsloadsound] could not select the early window: " + t); }
        System.out.println("[wildsloadsound] early window = " + want + (enabled ? "" : " (intro switched off)"));
        if (!on || scene.audio == null) return;
        final java.nio.file.Path audio = scene.audio;
        Thread t = new Thread(() -> run(audio), "wildsloadsound");
        t.setDaemon(true);
        t.start();
    }

    private static final java.nio.file.Path LOG = java.nio.file.Paths.get("logs", "latest.log");
    private static int baseline = -1;

    /** Number of "Game took" lines (ModernFix prints one when the main menu is reached). */
    private static int doneMarks() {
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(LOG.toFile(), "r")) {
            long len = f.length(), from = Math.max(0, len - 262144);
            byte[] buf = new byte[(int) (len - from)];
            f.seek(from); f.readFully(buf);
            String s = new String(buf, java.nio.charset.StandardCharsets.ISO_8859_1);
            int n = 0, i = 0;
            while ((i = s.indexOf("Game took", i)) >= 0) { n++; i += 9; }
            return n;
        } catch (Exception e) { return 0; }
    }

    private static boolean loadingDone() {
        int n = doneMarks();
        if (baseline < 0 || n < baseline) baseline = n;
        return n > baseline;
    }

    private static void run(java.nio.file.Path audio) {
        try (InputStream in = java.nio.file.Files.newInputStream(audio)) {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            long t0 = System.currentTimeMillis();
            clip.start();
            System.out.println("[wildsloadsound] started");
            while (clip.isRunning()) {
                if (loadingDone()) {
                    System.out.println("[wildsloadsound] loading done after " + (System.currentTimeMillis() - t0) + " ms, fading out");
                    try {
                        FloatControl g = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        float from = g.getValue(), to = g.getMinimum();
                        for (int i = 1; i <= 15; i++) { g.setValue(from + (to - from) * i / 15f); Thread.sleep(100); }
                    } catch (Exception ignored) {}
                    break;
                }
                Thread.sleep(100);
            }
            clip.stop(); clip.close();
        } catch (Throwable e) {
            System.out.println("[wildsloadsound] disabled: " + e);
        }
    }
}
