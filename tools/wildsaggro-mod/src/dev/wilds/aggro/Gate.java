package dev.wilds.aggro;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Decides whether a wild Pokemon may pick a player as an unprovoked target. */
public final class Gate {
    private static final Logger LOG = LoggerFactory.getLogger("wildsaggro");
    private static boolean warned;
    private static boolean announced;

    private Gate() {
    }

    /**
     * Pure rule: the wild level must be at least {@code minLevel} and MORE than {@code margin} above the average
     * party level. An empty party counts as an average of 0.
     */
    public static boolean allows(int wildLevel, int[] partyLevels, int margin, int minLevel) {
        if (wildLevel < minLevel) {
            return false;
        }
        if (partyLevels.length == 0) {
            return wildLevel > margin;
        }
        long sum = 0;
        for (int level : partyLevels) {
            sum += level;
        }
        // wildLevel > sum / n + margin, kept in integers
        return (long) wildLevel * partyLevels.length > sum + (long) margin * partyLevels.length;
    }

    /** True if {@code wild} may attack {@code player} without being provoked. */
    public static boolean allows(PokemonEntity wild, ServerPlayer player) {
        try {
            Config config = Config.get();
            if (!announced) {
                announced = true;
                LOG.info("Party level check is active (first wild Pokemon targeting check ran)");
            }
            Pokemon pokemon = wild.getPokemon();
            if (config.exemptAlphas && pokemon.isAlpha()) {
                return true;
            }
            int[] levels = Cobblemon.INSTANCE.getStorage().getParty(player).toGappyList().stream()
                    .filter(p -> p != null).mapToInt(Pokemon::getLevel).toArray();
            boolean ok = allows(pokemon.getLevel(), levels, config.levelMargin, config.minimumAggressiveLevel);
            if (config.logDecisions) {
                LOG.info("check wild level {} vs {} (party {}): {}", pokemon.getLevel(), player.getName().getString(),
                        java.util.Arrays.toString(levels), ok ? "may attack" : "left alone");
            }
            return ok;
        } catch (RuntimeException | LinkageError e) {
            if (!warned) {
                warned = true;
                LOG.error("Could not check party level; wild Pokemon will leave players alone", e);
            }
            return false;
        }
    }
}
