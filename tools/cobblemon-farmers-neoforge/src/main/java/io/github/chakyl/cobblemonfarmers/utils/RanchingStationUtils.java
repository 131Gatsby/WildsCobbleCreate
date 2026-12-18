package io.github.chakyl.cobblemonfarmers.utils;

import com.cobblemon.mod.common.CobblemonItemComponents;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.item.components.PokemonItemComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

public class RanchingStationUtils {
    public static boolean ranchingRecipeMatches(RecipeWrapper pContainer, String pokemon, String form) {
        ItemStack workerItem = pContainer.getItem(0);
        if (workerItem.is(CobblemonItems.POKEMON_MODEL)) {
            PokemonItemComponent component = workerItem.get(CobblemonItemComponents.POKEMON_ITEM);
            if (component != null) {
                String species = component.getSpecies().toString();
                String formId = PokeUtils.getPokeData(workerItem).getString("FormId");
                boolean speciesMatches = pokemon.contains(":") ? species.equals(pokemon) : species.equals("cobblemon:" + pokemon);
                if (form.isEmpty() && formId.equals("normal")) return speciesMatches;
                else if (form.isEmpty()) return false;
                if (component.getAspects().isEmpty()) return false;
                return speciesMatches && component.getAspects().toString().contains(form);
            }
        }
        return true;
    }

    /** Stores the Quality Food style tag ({quality, effects}) on a copy of the stack. */
    private static ItemStack withQuality(ItemStack itemStack, int heartQuality) {
        ItemStack qualityItem = itemStack.copy();
        CompoundTag qualityFoodTag = new CompoundTag();
        qualityFoodTag.putInt("quality", heartQuality);
        qualityFoodTag.put("effects", new ListTag());
        CustomData.update(DataComponents.CUSTOM_DATA, qualityItem, tag -> tag.put("quality_food", qualityFoodTag));
        return qualityItem;
    }

    public static ItemStack applyQuality(ItemStack itemStack, int hearts) {
        int heartQuality = (int) (double) ((hearts % 11) / 2 - 2);
        if (heartQuality > 0) {
            return withQuality(itemStack, heartQuality);
        }
        return itemStack;
    }

    public static ItemStack applyMilkQuality(ItemStack itemStack, int hearts) {
        int heartQuality = 0;
        if (hearts >= 10 || (hearts > 0 && (hearts % 5) == 0)) {
            heartQuality = 3;
        } else {
            heartQuality = (int) (double) ((hearts % 11) / 2 - 2);
        }
        if (heartQuality > 0) {
            return withQuality(itemStack, heartQuality);
        }
        return itemStack;
    }

    public static boolean compareDay(int day, int checkedDay, int amount) {
        return day < checkedDay || day - checkedDay >= amount;
    }

    public static int getDay(Level level) {
        return (int) (Math.floor((double) level.dayTime() / 24000) + 1);
    }
}
