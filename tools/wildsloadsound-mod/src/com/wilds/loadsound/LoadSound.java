package com.wilds.loadsound;

import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.*;
import net.neoforged.neoforgespi.earlywindow.GraphicsBootstrapper;

/** Plays loading.wav on a daemon thread while the game loads; stops when the main menu is reached (log says "Game took"). */
public class LoadSound implements GraphicsBootstrapper {
    @Override public String name() { return "wildsloadsound"; }

    /** The intro is switched off when fml.toml no longer selects the custom early window. */
    private static boolean introEnabled() {
        try {
            for (String line : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("config", "fml.toml"))) {
                String t = line.trim();
                if (t.startsWith("earlyWindowProvider")) return t.contains("SimpleCustomEarlyLoading");
            }
        } catch (Exception ignored) {}
        return false; // no fml.toml / no provider line: the custom window is not active, so stay silent
    }

    @Override public void bootstrap(String[] args) {
        if (!introEnabled()) { System.out.println("[wildsloadsound] intro disabled in config/fml.toml, staying silent"); return; }
        Thread t = new Thread(LoadSound::run, "wildsloadsound");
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

    private static void run() {
        try (InputStream in = LoadSound.class.getResourceAsStream("/loading.wav")) {
            if (in == null) return;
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
