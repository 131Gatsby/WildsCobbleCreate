package dev.wilds.intro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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
 * Mods-list entry with a Config screen to switch the WildLands video intro off/on.
 * The early loading window is chosen from config/fml.toml before any mod config exists, so this mod keeps
 * fml.toml's earlyWindowProvider in step with its own option; the change applies on the next start.
 * The wildsloadsound library (music) reads the same fml.toml line.
 */
@Mod(value = "wildsintro", dist = Dist.CLIENT)
public class WildsIntro {
    static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ENABLE = B
            .comment("Play the WildLands video intro (with music) while the game loads. Applies the next time the game starts.")
            .translation("wildsintro.configuration.enableIntro")
            .define("enableIntro", true);
    static final ModConfigSpec SPEC = B.build();

    public WildsIntro(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        bus.addListener(WildsIntro::onLoad);
        bus.addListener(WildsIntro::onReload);
    }

    static void onLoad(ModConfigEvent.Loading e) { if (e.getConfig().getSpec() == SPEC) sync(); }
    static void onReload(ModConfigEvent.Reloading e) { if (e.getConfig().getSpec() == SPEC) sync(); }

    /** Write earlyWindowProvider into config/fml.toml to match the option. */
    static void sync() {
        String want = ENABLE.get() ? "SimpleCustomEarlyLoading" : "fmlearlywindow";
        Path p = FMLPaths.CONFIGDIR.get().resolve("fml.toml");
        try {
            if (!Files.exists(p)) return;
            List<String> in = Files.readAllLines(p, StandardCharsets.UTF_8), out = new ArrayList<>();
            boolean found = false, changed = false;
            for (String line : in) {
                if (line.trim().startsWith("earlyWindowProvider")) {
                    String n = "earlyWindowProvider = \"" + want + "\"";
                    found = true; if (!line.equals(n)) changed = true; out.add(n);
                } else out.add(line);
            }
            if (!found) { out.add("earlyWindowProvider = \"" + want + "\""); changed = true; }
            if (changed) Files.write(p, out, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.out.println("[wildsintro] could not update fml.toml: " + ex);
        }
    }
}
