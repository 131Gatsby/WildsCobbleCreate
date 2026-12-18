package dev.wilds.soultorch;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Natural (player-area) Cobblemon spawns are cancelled where a soul torch lights the ground, the way block light stops
 * monsters. A soul torch has light 10, so the ward reaches 9 blocks (light drops 1 per block, measured like Minecraft's
 * own light: Manhattan distance) and ignores walls only as far as the real block light there is still above 0.
 */
@Mod("wildssoultorch")
public class WildsSoulTorch {
    private static final Logger LOG = LoggerFactory.getLogger("wildssoultorch");
    private static List<String> cachedFrom;
    private static Set<ResourceLocation> cachedIds = Set.of();

    public WildsSoulTorch() {
        Config.get(); // writes config/wildssoultorch.json with the defaults on first start
        CobblemonEvents.ENTITY_SPAWN.subscribe(Priority.HIGHEST, WildsSoulTorch::onSpawn);
    }

    private static void onSpawn(SpawnEvent<?> event) {
        Config config = Config.get();
        if (!config.enabled || event.isCanceled() || !(event.getEntity() instanceof PokemonEntity)
                || !(event.getSpawner() instanceof PlayerSpawner)) {
            return;
        }
        ServerLevel level = event.getSpawnablePosition().getWorld();
        BlockPos pos = event.getSpawnablePosition().getPosition();
        // pos is the floor block (opaque, so its own block light is 0): the light that matters is in the air above it
        if (Math.max(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.BLOCK, pos.above())) < 1) {
            return; // not lit by anything, nothing to ward
        }
        boolean blocked = "ANY_LIGHT".equalsIgnoreCase(config.mode) || nearSoulLight(level, pos, config);
        if (blocked) {
            event.cancel();
            if (config.logBlocked) {
                LOG.info("Stopped a wild Pokemon spawn at {} in {} (soul light)", pos.toShortString(), level.dimension().location());
            }
        }
    }

    private static Set<ResourceLocation> ids(Config config) {
        if (cachedFrom != config.soulBlocks) {
            Set<ResourceLocation> set = new HashSet<>();
            for (String s : config.soulBlocks) {
                ResourceLocation id = ResourceLocation.tryParse(s);
                if (id != null) {
                    set.add(id);
                }
            }
            cachedIds = set;
            cachedFrom = config.soulBlocks;
        }
        return cachedIds;
    }

    private static boolean nearSoulLight(ServerLevel level, BlockPos pos, Config config) {
        Set<ResourceLocation> ids = ids(config);
        if (ids.isEmpty()) {
            return false;
        }
        int r = 14; // the strongest vanilla light is 15
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    int dist = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (dist > r) {
                        continue;
                    }
                    p.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!level.isLoaded(p)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(p);
                    int emission = state.getLightEmission();
                    if (emission - dist >= 1 && ids.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
