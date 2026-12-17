package dev.wilds.aggro;

import com.cobblemon.mod.common.battles.BattleRegistry;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A player who is in a Cobblemon battle cannot be targeted by mobs (hostile mobs, wild Pokemon and anything else that
 * uses Mob#setTarget), mobs already targeting them are told to stop, and mobs cannot damage them while the battle lasts.
 */
@Mod("wildsaggro")
public class WildsAggro {
    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final double SCAN_RADIUS = 64;
    private static final double RESUME_RADIUS = 40;
    private static final int MAX_PAUSED = 64;
    /** player -> mobs whose aggression is paused during that player's battle; they resume when it ends. */
    private static final Map<UUID, Set<UUID>> PAUSED = new HashMap<>();

    private static void pause(Mob mob, Entity player) {
        Set<UUID> set = PAUSED.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
        if (set.size() < MAX_PAUSED) {
            set.add(mob.getUUID());
        }
    }

    public WildsAggro() {
        NeoForge.EVENT_BUS.addListener(WildsAggro::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(WildsAggro::onTick);
        NeoForge.EVENT_BUS.addListener(WildsAggro::onDamage);
    }

    static boolean inBattle(Entity entity) {
        try {
            return entity instanceof ServerPlayer player && BattleRegistry.getBattleByParticipatingPlayer(player) != null;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!Config.get().protectBattlingPlayers) {
            return;
        }
        if (event.getEntity() instanceof Mob mob && inBattle(event.getNewAboutToBeSetTarget())) {
            pause(mob, event.getNewAboutToBeSetTarget());
            event.setNewAboutToBeSetTarget(null);
        }
    }

    private static void onTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0 || !Config.get().protectBattlingPlayers) {
            return;
        }
        PAUSED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!inBattle(player)) {
                resume(player);
                continue;
            }
            for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SCAN_RADIUS),
                    m -> m.getTarget() == player || m.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == player)) {
                pause(mob, player);
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                mob.getNavigation().stop();
                if (Config.get().logDecisions) {
                    org.slf4j.LoggerFactory.getLogger("wildsaggro").info("battle: {} stopped targeting {}",
                            mob.getType(), player.getName().getString());
                }
            }
        }
    }

    /** The battle is over: mobs whose aggression was paused go back to chasing the player if still close. */
    private static void resume(ServerPlayer player) {
        Set<UUID> ids = PAUSED.remove(player.getUUID());
        if (ids == null || !player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }
        if (Config.get().logDecisions) {
            org.slf4j.LoggerFactory.getLogger("wildsaggro").info("battle over for {}: resuming {} paused mobs",
                    player.getName().getString(), ids.size());
        }
        for (UUID id : ids) {
            if (player.serverLevel().getEntity(id) instanceof Mob mob && mob.isAlive()
                    && mob.distanceToSqr(player) < RESUME_RADIUS * RESUME_RADIUS && mob.getTarget() == null) {
                mob.setTarget(player);
                if (Config.get().logDecisions) {
                    org.slf4j.LoggerFactory.getLogger("wildsaggro").info("resumed: {} targets {} again", mob.getType(),
                            player.getName().getString());
                }
            }
        }
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        if (!Config.get().protectFromMobDamage || !inBattle(event.getEntity())) {
            return;
        }
        Entity source = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (source instanceof Mob || (source == null && direct instanceof Mob)
                || (direct instanceof Projectile p && p.getOwner() instanceof Mob)) {
            event.setCanceled(true);
        }
    }
}
