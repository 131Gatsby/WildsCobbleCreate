package io.github.chakyl.cobblemonfarmers.recipe;

import com.mojang.serialization.Codec;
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

public class EnergyPylonRecipe implements Recipe<RecipeWrapper> {
    private final Ingredient ingredient;
    private final ItemStack input;
    private final ItemStack result;
    private final float consumeChance;
    private final double bonusSpeed;

    public EnergyPylonRecipe(Ingredient ingredient, float consumeChance, double bonusSpeed, ItemStack result) {
        this.ingredient = ingredient;
        this.input = RecipeCodecs.firstItem(ingredient);
        this.result = result;
        this.consumeChance = consumeChance;
        this.bonusSpeed = bonusSpeed;
    }

    @Override
    public boolean matches(RecipeWrapper recipeWrapper, Level level) {
        return ingredient.test(recipeWrapper.getItem(0));
    }

    @Override
    public ItemStack assemble(RecipeWrapper recipeWrapper, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    public ItemStack getInputItem(HolderLookup.Provider registries) {
        return input.copy();
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public float getConsumeChance() {
        return consumeChance;
    }

    public double getBonusSpeed() {
        return bonusSpeed;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.ENERGY_PYLON_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<EnergyPylonRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "energy_pylon";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<EnergyPylonRecipe> {
        public static final MapCodec<EnergyPylonRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.INGREDIENT.fieldOf("ingredient").forGetter(r -> r.ingredient),
                Codec.FLOAT.fieldOf("consume_chance").forGetter(r -> r.consumeChance),
                Codec.DOUBLE.fieldOf("bonus_speed").forGetter(r -> r.bonusSpeed),
                RecipeCodecs.STACK.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, EnergyPylonRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, EnergyPylonRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                ByteBufCodecs.FLOAT, r -> r.consumeChance,
                ByteBufCodecs.DOUBLE, r -> r.bonusSpeed,
                ItemStack.STREAM_CODEC, r -> r.result,
                EnergyPylonRecipe::new
        );

        @Override
        public MapCodec<EnergyPylonRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnergyPylonRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
