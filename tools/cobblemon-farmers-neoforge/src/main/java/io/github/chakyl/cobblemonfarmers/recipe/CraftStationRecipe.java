package io.github.chakyl.cobblemonfarmers.recipe;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.Optional;

public class CraftStationRecipe implements Recipe<RecipeWrapper> {
    private final Ingredient ingredient;
    private final ItemStack input;
    private final ItemStack result;
    private final int craftingTime;
    private final ElementalType elementalType;
    private final Stats speedStat;
    private final Stats multStat;

    public CraftStationRecipe(Ingredient ingredient, int craftingTime, ElementalType elementalType, Stats speedStat, Stats multStat, ItemStack result) {
        this.ingredient = ingredient;
        this.input = RecipeCodecs.firstItem(ingredient);
        this.result = result;
        this.craftingTime = craftingTime;
        this.elementalType = elementalType;
        this.speedStat = speedStat;
        this.multStat = multStat;
    }

    @Override
    public boolean matches(RecipeWrapper recipeWrapper, Level level) {
        return ingredient.test(recipeWrapper.getItem(0));
    }

    @Override
    public ItemStack assemble(RecipeWrapper recipeWrapper, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    public Ingredient getIngredient() { return ingredient; }
    public int getCraftingTime() { return craftingTime; }
    public ElementalType getElementalType() { return elementalType; }
    public Stats getSpeedStat() { return speedStat; }
    public Stats getMultStat() { return multStat; }

    public ItemStack getInputItem(HolderLookup.Provider registries) {
        return input.copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.CRAFT_STATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<CraftStationRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "craft_station";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<CraftStationRecipe> {
        public static final MapCodec<CraftStationRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.INGREDIENT.fieldOf("ingredient").forGetter(r -> r.ingredient),
                com.mojang.serialization.Codec.INT.fieldOf("crafting_time").forGetter(r -> r.craftingTime),
                RecipeCodecs.ELEMENTAL_TYPE.fieldOf("elemental_type").forGetter(r -> r.elementalType),
                RecipeCodecs.STAT.fieldOf("speed_stat").forGetter(r -> r.speedStat),
                RecipeCodecs.STAT.optionalFieldOf("mult_stat").forGetter(r -> Optional.ofNullable(r.multStat)),
                RecipeCodecs.STACK.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, (ingredient, time, type, speed, mult, result) -> new CraftStationRecipe(ingredient, time, type, speed, mult.orElse(null), result)));

        public static final StreamCodec<RegistryFriendlyByteBuf, CraftStationRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                ByteBufCodecs.VAR_INT, r -> r.craftingTime,
                RecipeCodecs.ELEMENTAL_TYPE_STREAM, r -> r.elementalType,
                RecipeCodecs.STAT_STREAM, r -> r.speedStat,
                ByteBufCodecs.optional(RecipeCodecs.STAT_STREAM), r -> Optional.ofNullable(r.multStat),
                ItemStack.STREAM_CODEC, r -> r.result,
                (ingredient, time, type, speed, mult, result) -> new CraftStationRecipe(ingredient, time, type, speed, mult.orElse(null), result)
        );

        @Override
        public MapCodec<CraftStationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CraftStationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
