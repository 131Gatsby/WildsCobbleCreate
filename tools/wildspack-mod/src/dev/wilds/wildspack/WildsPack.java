package dev.wilds.wildspack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

public final class WildsPack extends JavaPlugin implements Listener {
    private Path packsDir, mergedFile;
    /** The pack players get: result and bytes always belong together and are swapped in one step, so a join during a rebuild sees the old pack or the new pack, never a mix. */
    private static final class Built { final PackMerger.Result result; final byte[] zip; Built(PackMerger.Result r, byte[] z) { result = r; zip = z; } }
    private volatile Built built;
    private HttpServer http;

    @Override public void onEnable() {
        saveDefaultConfig();
        packsDir = getDataFolder().toPath().resolve("packs");
        mergedFile = getDataFolder().toPath().resolve("merged.zip");
        try { Files.createDirectories(packsDir); Files.createDirectories(getDataFolder().toPath().resolve("scenes")); } catch (IOException e) { getLogger().severe("cannot create packs dir: " + e); }
        rebuild();
        startHttp();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() { if (http != null) http.stop(0); }

    private synchronized boolean rebuild() {
        try {
            FileConfiguration c = getConfig();
            List<String> order = c.getStringList("order");
            List<Path> packs = new ArrayList<>();
            List<Path> all = new ArrayList<>();
            try (Stream<Path> s = Files.list(packsDir)) { s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".zip")).sorted().forEach(all::add); }
            for (String n : order) { Path p = packsDir.resolve(n); if (all.remove(p)) packs.add(p); else getLogger().warning("order lists missing pack: " + n); }
            packs.addAll(all);
            if (packs.isEmpty()) { getLogger().warning("no packs in " + packsDir + "; nothing will be sent"); built = null; return false; }
            PackMerger.Result r = PackMerger.merge(packs, mergedFile, getLogger());
            built = new Built(r, Files.readAllBytes(mergedFile));
            getLogger().info("merged " + packs.size() + " packs -> " + r.files + " files, " + r.size / 1024 + " KiB, sha1 " + hex(r.sha1) + ", " + r.conflicts + " overridden duplicate files");
            return true;
        } catch (Exception e) { getLogger().severe("merge failed: " + e); e.printStackTrace(); return false; }
    }

    private void startHttp() {
        try {
            http = HttpServer.create(new InetSocketAddress(getConfig().getString("http.bind", "0.0.0.0"), getConfig().getInt("http.port", 25576)), 0);
            http.createContext("/", this::serve);
            http.setExecutor(Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r, "WildsPack-http"); t.setDaemon(true); return t; }));
            http.start();
            getLogger().info("hosting pack on port " + getConfig().getInt("http.port", 25576));
        } catch (IOException e) { getLogger().severe("cannot start HTTP server: " + e); }
    }

    // ---- scenes: loading-screen/cutscene assets served next to the resource pack, but NOT inside it ----
    // plugins/WildsPack/scenes/<name>/{scene.json,video.apng,audio.wav,...}; GET /scenes/index.json lists every file with sha256+size,
    // GET /scenes/<name>/<file> downloads one. Changing a scene never changes the resource pack hash, and vice versa.
    private static final java.util.regex.Pattern SAFE = java.util.regex.Pattern.compile("[A-Za-z0-9._-]{1,100}");
    private final Map<Path, Object[]> hashCache = new HashMap<>(); // path -> {mtime, size, sha256}

    private synchronized String sceneIndex() throws Exception {
        Path root = getDataFolder().toPath().resolve("scenes");
        StringBuilder sb = new StringBuilder("{\"format\":1,\"scenes\":{");
        boolean firstScene = true;
        if (Files.isDirectory(root)) {
            List<Path> dirs = new ArrayList<>();
            try (Stream<Path> s = Files.list(root)) { s.filter(Files::isDirectory).sorted().forEach(dirs::add); }
            for (Path d : dirs) {
                String name = d.getFileName().toString();
                if (!SAFE.matcher(name).matches() || !Files.isRegularFile(d.resolve("scene.json"))) continue;
                List<Path> files = new ArrayList<>();
                try (Stream<Path> s = Files.list(d)) { s.filter(Files::isRegularFile).filter(f -> SAFE.matcher(f.getFileName().toString()).matches()).sorted().forEach(files::add); }
                if (!firstScene) sb.append(','); firstScene = false;
                sb.append('"').append(name).append("\":{\"files\":{");
                boolean first = true;
                for (Path f : files) {
                    if (!first) sb.append(','); first = false;
                    sb.append('"').append(f.getFileName()).append("\":{\"sha256\":\"").append(sha256(f)).append("\",\"size\":").append(Files.size(f)).append('}');
                }
                sb.append("}}");
            }
        }
        return sb.append("}}").toString();
    }

    private String sha256(Path f) throws Exception {
        long m = Files.getLastModifiedTime(f).toMillis(), z = Files.size(f);
        Object[] c = hashCache.get(f);
        if (c != null && (long) c[0] == m && (long) c[1] == z) return (String) c[2];
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        try (java.io.InputStream in = Files.newInputStream(f)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        String h = hex(md.digest()); hashCache.put(f, new Object[]{m, z, h}); return h;
    }

    private boolean serveScene(HttpExchange ex, String path) throws Exception {
        boolean head = ex.getRequestMethod().equalsIgnoreCase("HEAD");
        if (path.equals("/scenes/index.json")) {
            byte[] b = sceneIndex().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(200, head ? -1 : b.length);
            if (!head) try (OutputStream o = ex.getResponseBody()) { o.write(b); }
            return true;
        }
        String[] parts = path.split("/");
        if (parts.length != 4 || !parts[1].equals("scenes") || !SAFE.matcher(parts[2]).matches() || !SAFE.matcher(parts[3]).matches() || parts[2].equals("..") || parts[3].equals("..")) return false;
        Path f = getDataFolder().toPath().resolve("scenes").resolve(parts[2]).resolve(parts[3]);
        if (!Files.isRegularFile(f)) return false;
        long size = Files.size(f);
        ex.getResponseHeaders().set("Content-Type", "application/octet-stream");
        if (head) { ex.getResponseHeaders().set("Content-Length", String.valueOf(size)); ex.sendResponseHeaders(200, -1); return true; }
        ex.sendResponseHeaders(200, size);
        try (OutputStream o = ex.getResponseBody()) { Files.copy(f, o); }
        return true;
    }

    private void serve(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/scenes/")) {
                try { if (!serveScene(ex, path)) ex.sendResponseHeaders(404, -1); } catch (IOException e) { throw e; } catch (Exception e) { getLogger().warning("scene request failed: " + e); ex.sendResponseHeaders(500, -1); }
                return;
            }
            Built b = built; byte[] z = b == null ? null : b.zip;
            if (z == null || !path.equals("/pack.zip")) { ex.sendResponseHeaders(404, -1); return; }
            boolean head = ex.getRequestMethod().equalsIgnoreCase("HEAD");
            ex.getResponseHeaders().set("Content-Type", "application/zip");
            if (head) ex.getResponseHeaders().set("Content-Length", String.valueOf(z.length));
            ex.sendResponseHeaders(200, head ? -1 : z.length);
            if (!head) try (OutputStream o = ex.getResponseBody()) { o.write(z); }
        } finally { ex.close(); }
    }

    private String url() {
        return "http://" + getConfig().getString("http.public-host") + ":" + getConfig().getInt("http.port", 25576) + "/pack.zip?v=" + hex(built.result.sha1).substring(0, 8);
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        if (!getConfig().getBoolean("send.on-join", true)) return;
        Player p = e.getPlayer();
        getServer().getScheduler().runTaskLater(this, () -> { if (p.isOnline()) send(p); }, getConfig().getLong("send.delay-ticks", 20));
    }

    @SuppressWarnings("deprecation")
    private void send(Player p) {
        Built b = built; if (b == null) return; PackMerger.Result r = b.result;
        UUID id = UUID.nameUUIDFromBytes(r.sha1); // new id whenever the content changes
        getLogger().info("sending pack to " + p.getName());
        p.setResourcePack(id, url(), r.sha1, getConfig().getString("send.prompt", ""), getConfig().getBoolean("send.required", false));
    }

    @Override public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("status")) {
            PackMerger.Result r = built == null ? null : built.result;
            s.sendMessage(r == null ? "WildsPack: no pack built" : "WildsPack: " + r.files + " files, " + r.size / 1024 + " KiB, sha1 " + hex(r.sha1) + " at " + url());
        } else if (a[0].equalsIgnoreCase("rebuild")) {
            reloadConfig(); s.sendMessage("WildsPack: rebuilding in the background (the server keeps running; players get the new pack on next join)");
            getServer().getScheduler().runTaskAsynchronously(this, () -> {
                boolean ok = rebuild();
                getServer().getScheduler().runTask(this, () -> s.sendMessage(ok ? "WildsPack: rebuilt (players get the new pack on next join)" : "WildsPack: rebuild failed, see console"));
            });
        } else return false;
        return true;
    }

    private static String hex(byte[] b) { StringBuilder sb = new StringBuilder(); for (byte x : b) sb.append(String.format("%02x", x)); return sb.toString(); }
}
