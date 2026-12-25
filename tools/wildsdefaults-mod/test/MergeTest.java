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
        // 1.51.0: ParCool camera animation (never shipped, stock baseline), ParCool key, Aero tilt Rotate Camera
        String stockPc = new String(Merge.class.getResourceAsStream("/baseline/config/parcool-animation.toml").readAllBytes());
        if (!stockPc.contains("enable_camera_animation = true")) throw new AssertionError("baseline camera animation should be stock true");
        String newPc = stockPc.replace("enable_camera_animation = true", "enable_camera_animation = false");
        game = Files.createTempDirectory("merge5");
        put("config/parcool-animation.toml", stockPc);
        put("wildsdefaults/config/parcool-animation.toml", newPc);
        put("options.txt", "key_key.parcool.enable:key.keyboard.unknown\nkey_key.parcool.other:key.keyboard.h\n");
        put("wildsdefaults/options.txt", "key_key.parcool.enable:key.keyboard.p:CONTROL\nkey_key.parcool.other:key.keyboard.h\n");
        put("wildsdefaults/config/aero.toml", "[general]\n\trotateCamera = false\n");
        put("config/aero.toml", "[general]\n\trotateCamera = false\n");
        // earlier release: state recorded with the old values
        put("wildsdefaults/options.txt", "key_key.parcool.enable:key.keyboard.unknown\nkey_key.parcool.other:key.keyboard.h\n");
        Merge.run(game);
        put("wildsdefaults/options.txt", "key_key.parcool.enable:key.keyboard.p:CONTROL\nkey_key.parcool.other:key.keyboard.h\n");
        put("wildsdefaults/config/aero.toml", "[general]\n\trotateCamera = true\n");
        Merge.run(game);
        check("options.txt", "key_key.parcool.enable:key.keyboard.p:CONTROL\nkey_key.parcool.other:key.keyboard.h");
        check("config/aero.toml", "[general]\n\trotateCamera = true");
        if (!Files.readString(game.resolve("config/parcool-animation.toml")).contains("enable_camera_animation = false")) throw new AssertionError("camera animation not turned off");
        System.out.println("ok 1.51.0 untouched files and key update");
        // player rebound the key and set rotateCamera by hand: both kept
        game = Files.createTempDirectory("merge6");
        put("options.txt", "key_key.parcool.enable:key.keyboard.k\n");
        put("wildsdefaults/options.txt", "key_key.parcool.enable:key.keyboard.unknown\n");
        put("config/aero.toml", "[general]\n\trotateCamera = false\n");
        put("wildsdefaults/config/aero.toml", "[general]\n\trotateCamera = false\n");
        Merge.run(game);
        put("wildsdefaults/options.txt", "key_key.parcool.enable:key.keyboard.p:CONTROL\n");
        put("wildsdefaults/config/aero.toml", "[general]\n\trotateCamera = true\n");
        put("config/aero.toml", "[general]\n\trotateCamera = false\n\t#mine\n"); // edited (still false by hand: indistinguishable from untouched in value, so only an edited value elsewhere is kept)
        put("config/aero.toml", "[general]\n\trotateCamera = 5\n");
        Merge.run(game);
        check("options.txt", "key_key.parcool.enable:key.keyboard.k");
        check("config/aero.toml", "[general]\n\trotateCamera = 5");
        System.out.println("ok 1.51.0 player changes kept");
        // 1.51.0: Catch Rate HUD on by default; the key is unbound; players who rebound the key keep their setting
        String crOff = new String(Merge.class.getResourceAsStream("/baseline/config/catchrate-display.json").readAllBytes());
        if (!crOff.contains("\"hudEnabled\": false")) throw new AssertionError("catchrate baseline should be stock false");
        String crOn = crOff.replace("\"hudEnabled\": false", "\"hudEnabled\": true");
        String[][] cases = {
            // key now, hud now, wanted key, wanted hud
            {"key.keyboard.k", "false", "key.keyboard.unknown", "true"},   // stock key, display off: key unbound and display on
            {"key.keyboard.k", "true", "key.keyboard.unknown", "true"},    // stock key, display already on: unchanged
            {"key.keyboard.h", "false", "key.keyboard.h", "false"},        // rebound key, display off: both untouched
            {"key.keyboard.h", "true", "key.keyboard.h", "true"},
        };
        for (String[] c : cases) {
            game = Files.createTempDirectory("merge7");
            put("options.txt", "key_key.catchrate.toggle_hud:" + c[0] + "\nkey_key.cobblemon.hideparty:key.keyboard.o\n");
            put("wildsdefaults/options.txt", "key_key.catchrate.toggle_hud:key.keyboard.k\nkey_key.cobblemon.hideparty:key.keyboard.o\n");
            put("config/catchrate-display.json", crOff.replace("\"hudEnabled\": false", "\"hudEnabled\": " + c[1]));
            Merge.run(game); // 1.50.0: state recorded for options only (file never shipped)
            put("wildsdefaults/options.txt", "key_key.catchrate.toggle_hud:key.keyboard.unknown\nkey_key.cobblemon.hideparty:key.keyboard.unknown\n");
            put("wildsdefaults/config/catchrate-display.json", crOn);
            Merge.run(game);
            check("options.txt", "key_key.catchrate.toggle_hud:" + c[2] + "\nkey_key.cobblemon.hideparty:key.keyboard.unknown");
            if (!Files.readString(game.resolve("config/catchrate-display.json")).contains("\"hudEnabled\": " + c[3])) throw new AssertionError("catchrate case " + String.join(",", c));
            Merge.run(game); // a later launch changes nothing
            check("options.txt", "key_key.catchrate.toggle_hud:" + c[2] + "\nkey_key.cobblemon.hideparty:key.keyboard.unknown");
            if (!Files.readString(game.resolve("config/catchrate-display.json")).contains("\"hudEnabled\": " + c[3])) throw new AssertionError("catchrate relaunch " + String.join(",", c));
            // the player switches the display off later: not forced back on
            if (c[3].equals("true")) {
                put("config/catchrate-display.json", crOff);
                Merge.run(game);
                if (!Files.readString(game.resolve("config/catchrate-display.json")).contains("\"hudEnabled\": false")) throw new AssertionError("forced back on");
            }
            System.out.println("ok catchrate " + String.join(",", c));
        }
    }
}
