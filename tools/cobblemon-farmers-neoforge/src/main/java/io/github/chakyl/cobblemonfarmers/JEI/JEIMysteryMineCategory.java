package io.github.chakyl.cobblemonfarmers.JEI;

import com.cobblemon.mod.common.api.types.ElementalType;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.recipe.MysteryMineRecipe;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.utils.ElementalTypeUtils;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class JEIMysteryMineCategory implements IRecipeCategory<MysteryMineRecipe> {
    public static final RecipeType<MysteryMineRecipe> TYPE = RecipeType.create(CobblemonFarmers.MODID, "mystery_mine", MysteryMineRecipe.class);
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CobblemonFarmers.MODID, "textures/jei/mystery_mine.png");

    private final IDrawable background;
    private final IDrawable icon;
    private final Component name;

    private final int displayWidth = 160;
    private final int displayHeight = 94;

    public JEIMysteryMineCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(TEXTURE, 0, 0, displayWidth, displayHeight);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(CobblemonFarmersRegistery.BlockRegistry.MYSTERY_MINE.get()));
        this.name = Component.translatable(CobblemonFarmersRegistery.BlockRegistry.MYSTERY_MINE.get().getDescriptionId());
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public Component getTitle() {
        return this.name;
    }

    @Override
    public RecipeType<MysteryMineRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MysteryMineRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 0, 0).addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("jei.cobblemon_farmers.mystery_mine.consume_chance", Math.round(recipe.getConsumeChance() * 100) + "%").withStyle(ChatFormatting.GREEN)));

        builder.addSlot(RecipeIngredientRole.INPUT, 22, 0).addItemStack(ElementalTypeUtils.getItemFromElementalType(recipe.getElementalType()).getDefaultInstance());
        int row = 0;
        int rowLength = 8;
        List<ItemStack> allOutput = recipe.getResults(null);
        List<Integer> weights = recipe.getWeights(null);

        for (int i = 0; i < allOutput.toArray().length; i++) {
            if (i % rowLength == 0) row++;
            int finalI1 = i;
            builder.addSlot(RecipeIngredientRole.OUTPUT, (16 * rowLength) + 24 + ((i - (row * rowLength)) * 18), 35 + ((18 * (i / rowLength)))).addItemStack(allOutput.get(i)).addRichTooltipCallback((view, tooltip) -> {
                int weightTotal = 0;
                int currentWeight = weights.get(finalI1);
                for (Integer weight : weights) weightTotal += weight;
                tooltip.add(Component.translatable("jei.cobblemon_farmers.mystery_mine.chance", Math.round(((double) currentWeight / weightTotal) * 1000) / 10.0 + "%").withStyle(ChatFormatting.GREEN));
            });
        }
    }

    @Override
    public void draw(MysteryMineRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        IRecipeCategory.super.draw(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY);
        ElementalType elementalType = recipe.getElementalType();
        guiGraphics.drawString(Minecraft.getInstance().font, Language.getInstance().getVisualOrder(Component.translatable("jei.cobblemon_farmers.mystery_mine.elemental_type", elementalType.getDisplayName())), 42, 5, elementalType.getHue(), true);
        guiGraphics.drawString(Minecraft.getInstance().font,  Language.getInstance().getVisualOrder(Component.translatable("jei.cobblemon_farmers.mystery_mine.crafting_time", recipe.getCraftingTime() / 20)), 110, 22, 0xFF4b3658, false);
        if (mouseX >= displayWidth - 16 && mouseX <= displayWidth && mouseY >= 0 && mouseY <= 16) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.translatable("info.cobblemon_farmers.mystery_mine.type." + elementalType.getName(), recipe.getSpeedStat().getDisplayName()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("jei.cobblemon_farmers.mystery_mine.speed_stat", recipe.getSpeedStat().getDisplayName()).withStyle(ChatFormatting.AQUA));
            if (recipe.getMultStat() != null) {
                tooltip.add(Component.translatable("jei.cobblemon_farmers.mystery_mine.mult_stat", recipe.getMultStat().getDisplayName()).withStyle(ChatFormatting.GREEN));
            }
            guiGraphics.renderTooltip(Minecraft.getInstance().font, tooltip, java.util.Optional.empty(), (int) mouseX, (int) mouseY);
        }
    }
}