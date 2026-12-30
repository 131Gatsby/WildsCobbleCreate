package dev.wilds.waystonelevels;

import net.blay09.mods.waystones.client.requirement.ExperienceLevelRequirementRenderer;
import net.blay09.mods.waystones.client.requirement.RequirementClientRegistry;
import net.blay09.mods.waystones.client.requirement.RequirementRenderer;
import net.blay09.mods.waystones.requirement.ExperienceLevelRequirement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;

/** Client only: waystone level costs above 3 show an orb with the real number instead of "3+". */
@Mod(value = "wildswaystonelevels", dist = Dist.CLIENT)
public class WildsWaystoneLevels {
    private static final ResourceLocation ORB = ResourceLocation.withDefaultNamespace("textures/entity/experience_orb.png");

    public WildsWaystoneLevels(IEventBus bus) {
        bus.addListener(FMLLoadCompleteEvent.class, e -> e.enqueueWork(WildsWaystoneLevels::register));
    }

    private static void register() {
        RequirementRenderer<ExperienceLevelRequirement> vanilla = new ExperienceLevelRequirementRenderer();
        RequirementClientRegistry.registerRenderer(ExperienceLevelRequirement.class, new RequirementRenderer<ExperienceLevelRequirement>() {
            @Override
            public void renderWidget(Player player, ExperienceLevelRequirement req, GuiGraphics g, int mouseX, int mouseY, float partial, int x, int y) {
                int levels = req.getLevels();
                if (levels <= 3) {
                    vanilla.renderWidget(player, req, g, mouseX, mouseY, partial, x, y);
                    return;
                }
                boolean ok = req.canAfford(player);
                if (!ok) g.setColor(0.6f, 0.6f, 0.6f, 1f);
                g.blit(ORB, x, y, 48, 0, 16, 16, 64, 64);
                g.setColor(1f, 1f, 1f, 1f);
                var font = Minecraft.getInstance().font;
                g.drawString(font, Integer.toString(levels), x + 17, y + 4, ok ? 0x80FF20 : 0xFF5555);
            }

            @Override
            public int getWidth(Player player, ExperienceLevelRequirement req) {
                int w = vanilla.getWidth(player, req);
                return req.getLevels() > 3 ? Math.max(w, 17 + Minecraft.getInstance().font.width(Integer.toString(req.getLevels()))) : w;
            }
        });
    }
}
