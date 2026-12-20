package dev.wilds.naturaltrees;

import de.miraculixx.veinminer.event.VeinminerBreakContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Veinminer breaks the rest of a chain through normal block breaks (flagged "self inflicted"). When a player starts a
 * chain on a log, this mod decides once whether the connected logs are a natural tree: natural leaves (leaves that a
 * player did not place, i.e. not "persistent") or nether wart blocks must touch the cluster. If not, every log the
 * chain tries to break after the first one is cancelled, so only the log the player actually hit is broken.
 */
@Mod("wildsnaturaltrees")
public class WildsNaturalTrees {
    private static final Logger LOG = LoggerFactory.getLogger("wildsnaturaltrees");
    /** player -> verdict of the cluster they last started a chain on (true = natural tree). */
    private static final Map<UUID, Boolean> VERDICT = new ConcurrentHashMap<>();

    public WildsNaturalTrees() {
        Config.get(); // writes config/wildsnaturaltrees.json with the defaults on first start
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WildsNaturalTrees::onBreak);
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        Config config = Config.get();
        if (!config.enabled || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        BlockState state = event.getState();
        if (player == null || !state.is(BlockTags.LOGS)) {
            return;
        }
        if (!VeinminerBreakContext.INSTANCE.isSelfInflicted()) {
            // the log the player broke themselves: always allowed; decide whether a chain from here may continue
            VERDICT.put(player.getUUID(), isNaturalTree(level, event.getPos(), config.maxScan));
        } else if (Boolean.FALSE.equals(VERDICT.get(player.getUUID()))) {
            event.setCanceled(true);
            if (config.logDenied) {
                LOG.info("Veinminer chain stopped at {} (no natural leaves on this log cluster)", event.getPos().toShortString());
            }
        }
    }

    /** Flood-fills the connected logs (like Veinminer, diagonals included) and looks for natural leaves or wart blocks touching them. */
    static boolean isNaturalTree(ServerLevel level, BlockPos start, int maxScan) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos origin = start.immutable();
        seen.add(origin);
        queue.add(origin);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty() && seen.size() <= maxScan) {
            BlockPos at = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                        BlockState s = level.getBlockState(p);
                        if (s.is(BlockTags.LOGS)) {
                            if (seen.add(p.immutable())) {
                                queue.add(p.immutable());
                            }
                        } else if (isNaturalFoliage(s)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean isNaturalFoliage(BlockState s) {
        if (s.is(BlockTags.WART_BLOCKS)) {
            return true; // nether trees: crimson/warped stems grow with wart blocks, which cannot be told apart from placed ones
        }
        return s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT);
    }
}
