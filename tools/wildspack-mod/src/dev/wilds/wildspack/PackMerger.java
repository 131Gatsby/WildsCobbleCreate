package dev.wilds.wildspack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.logging.Logger;
import java.util.zip.*;

/** Merges resource pack zips into one deterministic zip. Earlier packs win file conflicts; lang and sounds JSON are merged key by key. */
final class PackMerger {
    private static final long FIXED_TIME = 1735689600000L; // 2025-01-01, keeps the zip (and its sha1) stable between rebuilds

    static final class Result {
        final byte[] sha1; final long size; final int files; final int conflicts;
        Result(byte[] sha1, long size, int files, int conflicts) { this.sha1 = sha1; this.size = size; this.files = files; this.conflicts = conflicts; }
    }

    static Result merge(List<Path> packs, Path out, Logger log) throws Exception {
        Map<String, byte[]> files = new TreeMap<>();
        Map<String, JsonObject> jsonMerge = new TreeMap<>();
        int conflicts = 0; int packFormat = -1; String description = "WildLands merged pack";
        for (Path p : packs) { // highest priority first
            try (ZipFile zf = new ZipFile(p.toFile())) {
                for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements();) {
                    ZipEntry e = en.nextElement();
                    if (e.isDirectory()) continue;
                    String name = e.getName().replace('\\', '/');
                    if (name.startsWith("/") || name.contains("../")) continue;
                    byte[] data; try (InputStream in = zf.getInputStream(e)) { data = in.readAllBytes(); }
                    if (name.equals("pack.mcmeta")) {
                        try {
                            JsonObject pk = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pack");
                            if (packFormat < 0) { packFormat = pk.get("pack_format").getAsInt(); }
                        } catch (Exception ex) { log.warning(p.getFileName() + ": unreadable pack.mcmeta (" + ex.getMessage() + ")"); }
                        continue;
                    }
                    if (name.equals("pack.png")) { files.putIfAbsent(name, data); continue; }
                    boolean mergeable = name.matches("assets/[^/]+/lang/[^/]+\\.json") || name.matches("assets/[^/]+/sounds\\.json");
                    if (mergeable) {
                        try {
                            JsonObject add = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
                            JsonObject cur = jsonMerge.computeIfAbsent(name, k -> new JsonObject());
                            for (Map.Entry<String, JsonElement> kv : add.entrySet()) if (!cur.has(kv.getKey())) cur.add(kv.getKey(), kv.getValue());
                            continue;
                        } catch (Exception ex) { log.warning(p.getFileName() + ": " + name + " not mergeable, first copy wins"); }
                    }
                    if (files.containsKey(name)) { conflicts++; continue; }
                    files.put(name, data);
                }
            }
        }
        if (packFormat < 0) packFormat = 34; // 1.21.1
        for (Map.Entry<String, JsonObject> e : jsonMerge.entrySet()) files.put(e.getKey(), e.getValue().toString().getBytes(StandardCharsets.UTF_8));
        JsonObject root = new JsonObject(), pk = new JsonObject();
        pk.addProperty("pack_format", packFormat); pk.addProperty("description", description); root.add("pack", pk);
        files.put("pack.mcmeta", root.toString().getBytes(StandardCharsets.UTF_8));

        Path tmp = out.resolveSibling(out.getFileName() + ".tmp");
        try (ZipOutputStream zo = new ZipOutputStream(Files.newOutputStream(tmp))) {
            zo.setLevel(9);
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                ZipEntry ze = new ZipEntry(e.getKey()); ze.setTime(FIXED_TIME);
                zo.putNextEntry(ze); zo.write(e.getValue()); zo.closeEntry();
            }
        }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        try (InputStream in = Files.newInputStream(out)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        return new Result(md.digest(), Files.size(out), files.size(), conflicts);
    }
}
