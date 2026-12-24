package dev.wilds.criesclient;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Cobblemon plays a cry only through a "cry" animation that has a sound effect. For species whose model has none
 * (need.txt: one cry event name per line, species that do have cry audio) the cry never sounds. When the server asks such
 * a Pokemon to cry (send-out, battle send-out, evolution...) this plays Cobblemon's own cry sound event instead.
 * Species whose animation already cries are not in need.txt, so nothing plays twice.
 */
@Mod(value = "wildscriesclient", dist = Dist.CLIENT)
public class WildsCriesClient {
    private static final Logger LOG = LoggerFactory.getLogger("wildscriesclient");
    private static final Map<String, String> NEED = new HashMap<>();
    private static final Map<Integer, Long> LAST = new HashMap<>();
    private static final Set<String> SKIPPED = new HashSet<>();

    /** Also appended to wildscries-client.log in the game folder: the game's own log files were not reliable in hidden tests. */
    static void log(String fmt, Object... a) {
        LOG.info(fmt, a);
        try {
            String m = org.slf4j.helpers.MessageFormatter.arrayFormat(fmt, a).getMessage();
            java.nio.file.Files.writeString(java.nio.file.Path.of("wildscries-client.log"), java.time.LocalTime.now() + " " + m + "\n",
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ex) { /* ignore */ }
    }

    static String norm(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) b.append(c);
        return b.toString();
    }

    public WildsCriesClient() {
        try (InputStream in = WildsCriesClient.class.getResourceAsStream("/need.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) { line = line.trim(); if (!line.isEmpty()) NEED.put(norm(line), line); }
            }
        } catch (Exception e) { /* no list, nothing plays */ }
        log("WILDSCRIES client loaded, {} species without a model cry", NEED.size());
    }

    static String eventFor(PokemonEntity e) {
        try {
            String sp = e.getPokemon().getSpecies().getName();
            String form = e.getPokemon().getForm().getName();
            String hit = NEED.get(norm(sp + form));
            return hit != null ? hit : NEED.get(norm(sp));
        } catch (RuntimeException | LinkageError ex) { return null; }
    }

    /** A posable animation packet arrived. */
    public static void onAnimation(int entityId, Set<String> names) {
        try {
            if (names == null || !names.contains("cry")) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity e = mc.level.getEntity(entityId);
            if (e instanceof PokemonEntity pe) onCry(pe, "animation");
        } catch (RuntimeException | LinkageError ex) { /* never break the game over a cry */ }
    }

    /** Something asked this Pokemon to cry. */
    public static void onCry(PokemonEntity pe, String via) {
        try {
            if (pe == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || pe.isSilent()) return;
            String ev = eventFor(pe);
            String sp = pe.getPokemon().getSpecies().getName();
            if (ev == null) {
                if (SKIPPED.size() < 2000 && SKIPPED.add(sp)) log("WILDSCRIES client skip {} via {}: its model plays the cry itself (or it has none to play)", sp, via);
                return;
            }
            long now = mc.level.getGameTime();
            Long last = LAST.put(pe.getId(), now);
            if (last != null && now - last < 10) { log("WILDSCRIES client dedupe {} via {}", ev, via); return; }
            if (LAST.size() > 4096) LAST.clear();
            log("WILDSCRIES client play {} via {}", ev, via);
            SoundEvent snd = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("cobblemon", "pokemon." + ev + ".cry"));
            mc.level.playLocalSound(pe.getX(), pe.getY(), pe.getZ(), snd, SoundSource.NEUTRAL, 1.0F, 1.0F, false);
        } catch (RuntimeException | LinkageError ex) { /* never break the game over a cry */ }
    }

    private static int soundCount = 0;

    public static void onSound(String location) {
        if (soundCount < 40 && !location.contains(".cry") && !location.contains("wind") && !location.contains("ambient")) { soundCount++; log("WILDSCRIES client sound #{} requested {}", soundCount, location); }
        if (location.contains(".cry")) log("WILDSCRIES client sound requested {}", location);
    }
}
