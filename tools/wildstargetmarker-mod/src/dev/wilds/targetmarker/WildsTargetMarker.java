package dev.wilds.targetmarker;

import com.gitlab.srcmc.rctmod.api.data.sync.PlayerState;
import com.gitlab.srcmc.rctmod.world.entities.TrainerMob;
import com.gitlab.srcmc.rctmod.api.RCTMod;
import com.gitlab.srcmc.rctmod.api.data.pack.TrainerMobData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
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
        NeoForge.EVENT_BUS.addListener(this::onChat);
    }


    private static String pretty(String tag) {
        String t = tag.contains(":") ? tag.substring(tag.indexOf(':') + 1) : tag;
        if (t.startsWith("is_")) {
            t = t.substring(3);
        }
        return t.replace('_', ' ');
    }

    private static String describe(TrainerMobData d, String id) {
        String name = d.getTrainerTeam() != null && d.getTrainerTeam().getIdentity() != null ? d.getTrainerTeam().getIdentity() : id;
        Set<String> biomes = new LinkedHashSet<>();
        for (String b : d.getBiomeTagWhitelist()) {
            biomes.add(pretty(b));
        }
        return biomes.isEmpty() ? name : name + " (" + String.join(", ", biomes) + ")";
    }

    /** Names (with biomes) of key trainers the player can battle right now, lowest level first, one entry per name. */
    private List<String> nextTrainers(LocalPlayer player, PlayerState state) {
        RCTMod mod = RCTMod.getInstance();
        Map<String, String> byName = new LinkedHashMap<>();
        String series = state.getCurrentSeries();
        if (series == null) {
            return List.of();
        }
        List<Map.Entry<String, TrainerMobData>> list = new ArrayList<>();
        mod.getTrainerManager().getAllData(series).forEach(list::add);
        list.removeIf(e -> !state.isKeyTrainer(e.getKey()) || e.getValue().getMissingRequirements(state.getDefeatedTrainerIds()).findAny().isPresent());
        list.sort((a, b) -> Integer.compare(a.getValue().getRequiredLevelCap(player), b.getValue().getRequiredLevelCap(player)));
        for (Map.Entry<String, TrainerMobData> e : list) {
            String text = describe(e.getValue(), e.getKey());
            byName.putIfAbsent(text.contains(" (") ? text.substring(0, text.indexOf(" (")) : text, text);
        }
        return new ArrayList<>(byName.values());
    }

    private static boolean hasKey(Component c, String part) {
        ComponentContents k = c.getContents();
        if (k instanceof TranslatableContents tc) {
            if (tc.getKey().contains(part)) {
                return true;
            }
            for (Object a : tc.getArgs()) {
                if (a instanceof Component ac && hasKey(ac, part)) {
                    return true;
                }
            }
        }
        for (Component sib : c.getSiblings()) {
            if (hasKey(sib, part)) {
                return true;
            }
        }
        return false;
    }

    /** When a trainer refuses because another trainer is still unbeaten, say which one and where to find them. */
    private void onChat(ClientChatReceivedEvent event) {
        try {
            if (!hasKey(event.getMessage(), "missing_required_trainer")) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.level == null) {
                return;
            }
            PlayerState state = PlayerState.get(player);
            if (state == null || state.isLoading()) {
                return;
            }
            TrainerMob speaker = null;
            double best = 256;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof TrainerMob t && t.distanceToSqr(player) < best) {
                    best = t.distanceToSqr(player);
                    speaker = t;
                }
            }
            String shown = beatFirst(speaker, player, state);
            if (shown != null) {
                event.setMessage(event.getMessage().copy().append(Component.literal(" Beat first: " + shown + ".").withStyle(ChatFormatting.GOLD)));
            }
        } catch (Throwable t) {
            LOG.error("Required trainer hint failed", t);
        }
    }

    private Object lastBubble;
    private Object lastSeen;

    /** Trainers talk in speech bubbles, not chat. When one refuses because of a missing trainer, also say who in chat. */
    private void watchBubbles(LocalPlayer player, ClientLevel level, PlayerState state) {
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof TrainerMob t) || t.distanceToSqr(player) > 400) {
                continue;
            }
            TrainerMob.Message m = t.getActiveMessage();
            if (m != null && m != lastSeen && m.langKey() != null) {
                lastSeen = m;
                LOG.info("Trainer {} says {}", t.getTrainerId(), m.langKey());
            }
            if (m == null || m == lastBubble || m.langKey() == null || !m.langKey().contains("missing_required_trainer")) {
                continue;
            }
            lastBubble = m;
            String shown = beatFirst(t, player, state);
            if (shown != null) {
                Minecraft.getInstance().gui.getChat().addMessage(Component.literal("[WildLands] Beat first: " + shown + ".").withStyle(ChatFormatting.GOLD));
                LOG.info("Refusal by {}: beat first {}", t.getTrainerId(), shown);
            }
        }
    }

    /** Which trainer (and biomes) the player must beat before this one will battle: the first fightable one in the requirement chain. */
    private String beatFirst(TrainerMob speaker, LocalPlayer player, PlayerState state) {
        List<String> need = new ArrayList<>();
        if (speaker != null) {
            TrainerMobData d = RCTMod.getInstance().getTrainerManager().getData(speaker.getTrainerId());
            if (d != null) {
                d.getMissingRequirements(state.getDefeatedTrainerIds()).forEach(id -> {
                    String cur = id;
                    TrainerMobData rd = RCTMod.getInstance().getTrainerManager().getData(cur);
                    for (int depth = 0; rd != null && depth < 30; depth++) {
                        String prev = rd.getMissingRequirements(state.getDefeatedTrainerIds()).findFirst().orElse(null);
                        if (prev == null) {
                            break;
                        }
                        cur = prev;
                        rd = RCTMod.getInstance().getTrainerManager().getData(cur);
                    }
                    if (rd != null) {
                        need.add(describe(rd, cur));
                    }
                });
            }
        }
        List<String> names = new ArrayList<>(new LinkedHashSet<>(need));
        if (names.isEmpty()) {
            names = nextTrainers(player, state);
        }
        if (names.isEmpty()) {
            return null;
        }
        return String.join(" or ", names.subList(0, Math.min(2, names.size())));
    }

    private static final ResourceLocation CARD = ResourceLocation.fromNamespaceAndPath("rctmod", "trainer_card");
    private int holdTicks;
    private boolean holding;
    private Component holdText;
    private int holdRefresh;

    private static boolean isCard(net.minecraft.world.item.ItemStack stack) {
        return !stack.isEmpty() && CARD.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** While the Trainer Card is in either hand, keep the next-trainer hint on the overlay line; clear it when the card is put away. */
    private void cardHint() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean now = player != null && mc.level != null && (isCard(player.getMainHandItem()) || isCard(player.getOffhandItem()));
        if (!now) {
            if (holding) {
                holding = false;
                mc.gui.setOverlayMessage(Component.empty(), false);
            }
            return;
        }
        if (!holding || --holdRefresh <= 0) {
            holdRefresh = 4;
            PlayerState state = PlayerState.get(player);
            if (state != null && !state.isLoading()) {
                List<String> next = nextTrainers(player, state);
                holdText = next.isEmpty() ? Component.literal("Next trainer: none left to find").withStyle(ChatFormatting.GOLD)
                        : Component.literal("Next trainer to find: " + String.join("  |  ", next.subList(0, Math.min(2, next.size())))).withStyle(ChatFormatting.GOLD);
            }
        }
        holding = true;
        if (holdText != null) {
            mc.gui.setOverlayMessage(holdText, false);
        }
    }

    private void onTick(ClientTickEvent.Post event) {
        if (++holdTicks >= 10) {
            holdTicks = 0;
            try {
                cardHint();
            } catch (Throwable t) {
                LOG.error("Trainer card hint failed", t);
                holdText = null;
            }
        }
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
                try {
                    watchBubbles(player, level, state);
                } catch (Throwable t) {
                    LOG.error("Bubble watch failed", t);
                }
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
