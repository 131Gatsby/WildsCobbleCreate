import dev.wilds.defaults.Merge;
import java.nio.file.*;

public class MergeTest {
    static Path game;
    static void put(String f, String s) throws Exception { Path p = game.resolve(f); Files.createDirectories(p.getParent()); Files.writeString(p, s); }
    static void check(String f, String want) throws Exception {
        String got = Files.readString(game.resolve(f)).strip();
        if (!got.equals(want.strip())) throw new AssertionError(f + " was:\n" + got + "\nwanted:\n" + want);
        System.out.println("ok " + f);
    }
    public static void main(String[] a) throws Exception {
        game = Files.createTempDirectory("merge");
        // first run: nothing changes even though the player differs
        put("wildsdefaults/options.txt", "key_a:key.keyboard.h\nkey_b:key.keyboard.n\nfov:0.0\n");
        put("options.txt", "version:3955\nkey_a:key.keyboard.h\nkey_b:key.keyboard.x\nfov:0.0\n");
        put("wildsdefaults/config/a.toml", "[one]\n\tkey = 1\n\tlist = [\"a\", \"b\"]\n[two]\n\tkey = 1\n");
        put("config/a.toml", "[one]\n\t#comment\n\tkey = 1\n\tlist = [\"a\", \"b\"]\n[two]\n\tkey = 5\n");
        put("wildsdefaults/config/b.json", "{\"p\":{\"x\":1,\"y\":1}}");
        put("config/b.json", "{\"p\":{\"x\":1,\"y\":7},\"own\":true}");
        put("wildsdefaults/config/h.txt", "module;x=0;\n");
        put("config/h.txt", "module;x=0;\r\n");
        Merge.run(game);
        check("options.txt", "version:3955\nkey_a:key.keyboard.h\nkey_b:key.keyboard.x\nfov:0.0");
        // new release
        put("wildsdefaults/options.txt", "key_a:key.keyboard.j\nkey_b:key.keyboard.m\nfov:0.0\nkey_new:key.keyboard.k\n");
        put("wildsdefaults/config/a.toml", "[one]\n\tkey = 2\n\tlist = [\"c\"]\n[two]\n\tkey = 2\n");
        put("wildsdefaults/config/b.json", "{\"p\":{\"x\":2,\"y\":2}}");
        put("wildsdefaults/config/h.txt", "module;x=3;\n");
        Merge.run(game);
        check("options.txt", "version:3955\nkey_a:key.keyboard.j\nkey_b:key.keyboard.x\nfov:0.0\nkey_new:key.keyboard.k");
        check("config/a.toml", "[one]\n\t#comment\n\tkey = 2\n\tlist = [\"c\"]\n[two]\n\tkey = 5");
        check("config/b.json", "{\n  \"p\": {\n    \"x\": 2,\n    \"y\": 7\n  },\n  \"own\": true\n}");
        check("config/h.txt", "module;x=3;");
        // a player who changes back to an old default is not touched until the default changes again
        put("options.txt", "key_a:key.keyboard.h\n");
        Merge.run(game);
        check("options.txt", "key_a:key.keyboard.h");
        // resourcePacks list: a new pack is added once to a player's own list, and not forced back after they turn it off
        game = Files.createTempDirectory("merge4");
        put("wildsdefaults/options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\"]\n");
        put("options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\",\"moonlight:merged_pack\"]\n");
        Merge.run(game);
        put("wildsdefaults/options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\",\"file/Animon.zip\"]\n");
        Merge.run(game);
        check("options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\",\"moonlight:merged_pack\",\"file/Animon.zip\"]");
        put("options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\"]\n"); // player turns it off
        Merge.run(game);
        check("options.txt", "resourcePacks:[\"vanilla\",\"mod_resources\"]");
        System.out.println("ok resourcePacks list");
        // a file shipped for the first time, with the mod's own untouched defaults as baseline: the untouched value updates
        game = Files.createTempDirectory("merge2");
        put("config/entityculling.json", Merge.class.getResourceAsStream("/baseline/config/entityculling.json") == null ? "{}" : new String(Merge.class.getResourceAsStream("/baseline/config/entityculling.json").readAllBytes()));
        put("wildsdefaults/config/entityculling.json", new String(Merge.class.getResourceAsStream("/baseline/config/entityculling.json").readAllBytes()).replace("\"tickCulling\": true", "\"tickCulling\": false"));
        Merge.run(game);
        if (!Files.readString(game.resolve("config/entityculling.json")).contains("\"tickCulling\": false")) throw new AssertionError("baseline not used");
        System.out.println("ok baseline");
        // same, but the player changed tickCulling's neighbour setting: only the untouched one updates
        game = Files.createTempDirectory("merge3");
        put("config/entityculling.json", new String(Merge.class.getResourceAsStream("/baseline/config/entityculling.json").readAllBytes()).replace("\"tracingDistance\": 128", "\"tracingDistance\": 64"));
        put("wildsdefaults/config/entityculling.json", new String(Merge.class.getResourceAsStream("/baseline/config/entityculling.json").readAllBytes()).replace("\"tickCulling\": true", "\"tickCulling\": false"));
        Merge.run(game);
        String got = Files.readString(game.resolve("config/entityculling.json"));
        if (!got.contains("\"tickCulling\": false") || !got.contains("\"tracingDistance\": 64")) throw new AssertionError("player value lost");
        System.out.println("ok baseline keeps player changes");
    }
}
