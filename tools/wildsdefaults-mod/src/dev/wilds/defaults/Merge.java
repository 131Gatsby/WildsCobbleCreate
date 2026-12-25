package dev.wilds.defaults;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Three-way merge of player settings. For every setting the pack ships: if the player's value still equals the
 * previously shipped default, it becomes the new default. Anything the player changed is left alone.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class Merge {
    /** Settings that describe the machine or the player's history, never pushed. */
    private static final Set<String> SKIP = Set.of("version", "lastServer", "soundDevice", "fullscreenResolution",
            "overrideWidth", "overrideHeight", "tutorialStep", "joinedFirstServer");

    private Merge() {}

    /**
     * Files whose first update (from the stock baseline) only applies while the player still has the stock key:
     * {file, options key, stock key value}. A player who rebound the key chose how to handle the setting.
     */
    private static final String[][] GATES = {{"config/catchrate-display.json", "key_key.catchrate.toggle_hud", "key.keyboard.k"}};

    private static Optional<String> optionValue(Path options, String key) {
        try {
            for (String line : Files.readAllLines(options)) if (line.startsWith(key + ":")) return Optional.of(line.substring(key.length() + 1).strip());
        } catch (IOException e) { /* no options.txt yet */ }
        return Optional.empty();
    }

    public static void run(Path game) throws IOException {
        Path shipped = game.resolve("wildsdefaults"), state = game.resolve("wildsdefaults-state");
        if (!Files.isDirectory(shipped)) return;
        List<Path> files;
        try (Stream<Path> s = Files.walk(shipped)) {
            files = s.filter(Files::isRegularFile).toList();
        }
        // Read before options.txt is merged: which gated keys are still at the stock key.
        Map<String, Boolean> stockKey = new HashMap<>();
        for (String[] g : GATES) stockKey.put(g[0], optionValue(game.resolve("options.txt"), g[1]).map(v -> v.equals(g[2])).orElse(true));
        for (Path next : files) {
            Path rel = shipped.relativize(next);
            Path previous = state.resolve(rel), current = game.resolve(rel);
            try {
                // Players who never ran an earlier version of this mod: compare against the stock defaults shipped as
                // /baseline/<file> (options.txt: pack 1.16.0; other files: the mod's own untouched defaults).
                boolean gatedOut = false;
                if (!Files.exists(previous) && Files.exists(current)) {
                    for (String[] g : GATES) if (g[0].equals(rel.toString().replace('\\', '/')) && !stockKey.get(g[0])) gatedOut = true;
                    try (InputStream in = Merge.class.getResourceAsStream("/baseline/" + rel.toString().replace('\\', '/'))) {
                        if (in != null) {
                            Files.createDirectories(previous.getParent());
                            Files.copy(in, previous);
                        }
                    }
                }
                // No record yet (first run): remember today's defaults and change nothing.
                if (gatedOut) System.out.println("[wildsdefaults] " + rel + ": key was rebound, setting left alone");
                if (!gatedOut && Files.exists(previous) && Files.exists(current) && Files.mismatch(previous, next) >= 0) {
                    apply(previous, next, current, rel.toString().replace('\\', '/'));
                }
                Files.createDirectories(previous.getParent());
                Files.copy(next, previous, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                // The record is not advanced, so this file is retried on the next launch.
                System.out.println("[wildsdefaults] Skipped " + rel + ": " + e);
            }
        }
    }

    private static void apply(Path previous, Path next, Path current, String name) throws IOException {
        String p = Files.readString(previous), n = Files.readString(next), c = Files.readString(current);
        String result;
        if (name.equals("options.txt")) result = lines(withModDefaults(p), n, c, ':', true, name);
        else if (name.endsWith(".toml") || name.endsWith(".properties") || name.endsWith(".cfg")) result = lines(p, n, c, '=', false, name);
        else if (name.endsWith(".json")) result = json(p, n, c, name);
        else if (normal(c).equals(normal(p))) result = n; // unknown format: all or nothing
        else result = c;
        if (!result.equals(c)) {
            Path tmp = current.resolveSibling(current.getFileName() + ".wildstmp");
            Files.writeString(tmp, result, StandardCharsets.UTF_8);
            Files.move(tmp, current, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[wildsdefaults] Updated " + name);
        }
    }

    /** Settings shipped for the first time: an untouched mod default also counts as not changed by the player. */
    private static String withModDefaults(String previous) throws IOException {
        try (InputStream in = Merge.class.getResourceAsStream("/baseline/mod-defaults.txt")) {
            if (in == null) return previous;
            StringBuilder out = new StringBuilder(previous.stripTrailing()).append('\n');
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (!previous.contains(line.substring(0, line.indexOf(':') + 1))) out.append(line).append('\n');
            }
            return out.toString();
        }
    }

    private static String normal(String s) {
        return s.replace("\r\n", "\n").strip();
    }

    /** A setting in a line based file: lines [start, end) and the value after the separator. */
    private record Entry(int start, int end, String value) {}

    private static Map<String, Entry> parse(List<String> lines, char sep) {
        Map<String, Entry> out = new LinkedHashMap<>();
        String section = "";
        for (int i = 0; i < lines.size(); i++) {
            String t = lines.get(i).strip();
            if (t.isEmpty() || t.startsWith("#") || t.startsWith("!")) continue;
            if (sep == '=' && t.startsWith("[") && t.endsWith("]")) {
                section = t;
                continue;
            }
            int at = t.indexOf(sep);
            if (at < 0) continue;
            String key = section + "\u0000" + t.substring(0, at).strip();
            StringBuilder value = new StringBuilder(t.substring(at + 1).strip());
            int end = i + 1;
            if (sep == '=' && value.toString().startsWith("[")) {
                while (depth(value) > 0 && end < lines.size()) value.append(lines.get(end++).strip());
            }
            out.put(key, new Entry(i, end, value.toString()));
            i = end - 1;
        }
        return out;
    }

    private static int depth(CharSequence s) {
        int d = 0;
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' && (i == 0 || s.charAt(i - 1) != '\\')) quoted = !quoted;
            else if (!quoted && ch == '[') d++;
            else if (!quoted && ch == ']') d--;
        }
        return d;
    }

    private static String lines(String p, String n, String c, char sep, boolean appendMissing, String name) {
        Map<String, Entry> prev = parse(p.lines().toList(), sep), next = parse(n.lines().toList(), sep);
        List<String> mine = new ArrayList<>(c.lines().toList());
        Map<String, Entry> cur = parse(mine, sep);
        List<Map.Entry<Entry, String>> edits = new ArrayList<>();
        List<String> added = new ArrayList<>();
        next.forEach((key, wanted) -> {
            String plain = key.substring(key.indexOf('\u0000') + 1);
            if (SKIP.contains(plain)) return;
            Entry before = prev.get(key), now = cur.get(key);
            if (before != null && before.value.equals(wanted.value)) return; // default unchanged
            if (plain.equals("resourcePacks") && sep == ':' && now != null && before != null && !now.value.equals(before.value)) {
                // The player's list differs from the old default (the game adds its own entries), so merge by entry:
                // packs the pack newly enables are added once, packs it dropped are removed, everything else is theirs.
                String merged = mergeList(before.value, wanted.value, now.value);
                if (merged != null && !merged.equals(now.value)) {
                    edits.add(Map.entry(now, merged));
                    System.out.println("[wildsdefaults] " + name + ": " + plain + " " + now.value + " -> " + merged);
                }
            } else if (now == null) {
                if (appendMissing) added.add(plain + sep + wanted.value);
            } else if (before != null && now.value.equals(before.value)) {
                edits.add(Map.entry(now, wanted.value));
                System.out.println("[wildsdefaults] " + name + ": " + plain + " " + now.value + " -> " + wanted.value);
            }
        });
        if (edits.isEmpty() && added.isEmpty()) return c;
        edits.sort((a, b) -> b.getKey().start - a.getKey().start);
        for (var edit : edits) {
            Entry e = edit.getKey();
            String line = mine.get(e.start);
            int at = line.indexOf(sep) + 1;
            while (at < line.length() && line.charAt(at) == ' ') at++;
            mine.set(e.start, line.substring(0, at) + edit.getValue());
            for (int i = e.end - 1; i > e.start; i--) mine.remove(i);
        }
        mine.addAll(added);
        String eol = c.contains("\r\n") ? "\r\n" : "\n";
        return String.join(eol, mine) + eol;
    }

    /** Entry-wise three-way merge of a JSON string list; null when a value is not a plain list. */
    private static String mergeList(String before, String wanted, String now) {
        try {
            List<String> b = strings(before), w = strings(wanted), out = strings(now);
            for (String e : b) if (!w.contains(e)) out.remove(e);
            for (String e : w) if (!b.contains(e) && !out.contains(e)) out.add(e);
            com.google.gson.JsonArray a = new com.google.gson.JsonArray();
            out.forEach(a::add);
            return a.toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static List<String> strings(String json) {
        List<String> l = new ArrayList<>();
        JsonParser.parseString(json).getAsJsonArray().forEach(x -> l.add(x.getAsString()));
        return l;
    }

    private static String json(String p, String n, String c, String name) {
        JsonElement cur = JsonParser.parseString(c);
        JsonElement prev = JsonParser.parseString(p), next = JsonParser.parseString(n);
        if (!cur.isJsonObject() || !prev.isJsonObject() || !next.isJsonObject()) {
            return cur.equals(prev) ? n : c;
        }
        boolean changed = object(prev.getAsJsonObject(), next.getAsJsonObject(), cur.getAsJsonObject(), name);
        return changed ? new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().serializeNulls().create().toJson(cur) : c;
    }

    private static boolean object(JsonObject prev, JsonObject next, JsonObject cur, String name) {
        boolean changed = false;
        for (var entry : next.entrySet()) {
            String key = entry.getKey();
            JsonElement wanted = entry.getValue(), before = prev.get(key), now = cur.get(key);
            if (wanted.equals(before)) continue;
            if (now == null) {
                if (before == null) {
                    cur.add(key, wanted);
                    changed = true;
                }
            } else if (wanted.isJsonObject() && now.isJsonObject() && before != null && before.isJsonObject()) {
                changed |= object(before.getAsJsonObject(), wanted.getAsJsonObject(), now.getAsJsonObject(), name);
            } else if (now.equals(before)) {
                cur.add(key, wanted);
                System.out.println("[wildsdefaults] " + name + ": " + key + " updated");
                changed = true;
            }
        }
        return changed;
    }
}
