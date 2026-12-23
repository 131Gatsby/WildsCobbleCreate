package dev.wilds.targetmarker;

import com.gitlab.srcmc.rctmod.api.data.sync.PlayerState;
import com.gitlab.srcmc.rctmod.world.entities.TrainerMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypointManager;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypoints;
import xaero.hud.minimap.world.MinimapWorld;

/** Client only. Every second, shows the closest loaded rctmod key trainer (one the player still needs to beat and can battle) as a session-only Xaero third party waypoint. */
@Mod(value = "wildstargetmarker", dist = Dist.CLIENT)
public class WildsTargetMarker {
    private static final Logger LOG = LoggerFactory.getLogger("wildstargetmarker");
    private static final ResourceLocation ORIGIN = ResourceLocation.fromNamespaceAndPath("wildstargetmarker", "next_battle");
    private static final String ID = "next";
    private static final int INTERVAL = 20;

    private int ticks;
    private ThirdPartyWaypointManager lastManager;
    private boolean failed;
    private boolean shown;

    public WildsTargetMarker() {
        NeoForge.EVENT_BUS.addListener(this::onTick);
    }

    private void onTick(ClientTickEvent.Post event) {
        if (failed || ++ticks < INTERVAL) {
            return;
        }
        ticks = 0;
        try {
            update();
        } catch (Throwable t) {
            failed = true;
            LOG.error("Next battle marker disabled after error", t);
        }
    }

    private void update() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (session == null) {
            return;
        }
        Entity best = null;
        if (player != null && level != null) {
            PlayerState state = PlayerState.get(player);
            if (state != null && !state.isLoading()) {
                double bestDist = Double.MAX_VALUE;
                for (Entity e : level.entitiesForRendering()) {
                    if (e instanceof TrainerMob t && t.isAlive() && state.isKeyTrainer(t.getTrainerId())
                            && t.couldBattleAgainst(player)) {
                        double d = t.distanceToSqr(player);
                        if (d < bestDist) {
                            bestDist = d;
                            best = t;
                        }
                    }
                }
            }
        }
        MinimapWorld world = session.getWorldManager().getCurrentWorld();
        ThirdPartyWaypointManager manager = world == null ? null : world.getContainer().getThirdPartyWaypointManager();
        if (lastManager != null && lastManager != manager) {
            lastManager.clearOrigin(ORIGIN);
        }
        lastManager = manager;
        if (manager == null) {
            return;
        }
        ThirdPartyWaypoints waypoints = manager.get(ORIGIN);
        if (best == null) {
            if (shown) {
                LOG.info("Next battle marker cleared");
                shown = false;
            }
            waypoints.clear();
            return;
        }
        String name = "Next battle: " + best.getDisplayName().getString();
        Waypoint existing = waypoints.get(ID);
        int x = best.getBlockX(), y = best.getBlockY(), z = best.getBlockZ();
        if (existing != null && existing.getX() == x && existing.getY() == y && existing.getZ() == z
                && name.equals(existing.getName())) {
            return;
        }
        waypoints.add(ID, new Waypoint(x, y, z, name, "!", WaypointColor.RED));
        shown = true;
        LOG.info("Next battle marker set: {} at {} {} {}", name, x, y, z);
    }
}
