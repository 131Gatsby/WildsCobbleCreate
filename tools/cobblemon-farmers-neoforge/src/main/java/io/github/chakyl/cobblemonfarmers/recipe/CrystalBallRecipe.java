package io.github.chakyl.cobblemonfarmers.recipe;

import com.cobblemon.mod.common.api.types.ElementalType;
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

import java.util.List;

public class CrystalBallRecipe implements Recipe<RecipeWrapper> {
    private final Ingredient ingredient;
    private final List<ElementalType> affectedTypes;
    private final float consumeChance;
    private final float bonusChance;

    public CrystalBallRecipe(Ingredient ingredient, List<ElementalType> affectedTypes, float consumeChance, float bonusChance) {
        this.ingredient = ingredient;
        this.affectedTypes = affectedTypes;
        this.consumeChance = consumeChance;
        this.bonusChance = bonusChance;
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
        return ItemStack.EMPTY;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public List<ElementalType> getAffectedTypes() {
        return affectedTypes;
    }

    public boolean canAffectType(ElementalType type) {
        return affectedTypes.isEmpty() || affectedTypes.contains(type);
    }

    public float getConsumeChance() {
        return consumeChance;
    }

    public float getBonusChance() {
        return bonusChance;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.CRYSTAL_BALL_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<CrystalBallRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "crystal_ball";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<CrystalBallRecipe> {
        public static final MapCodec<CrystalBallRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.INGREDIENT.fieldOf("ingredient").forGetter(r -> r.ingredient),
                RecipeCodecs.ELEMENTAL_TYPE.listOf().fieldOf("affected_types").forGetter(r -> r.affectedTypes),
                Codec.FLOAT.fieldOf("consume_chance").forGetter(r -> r.consumeChance),
                Codec.FLOAT.fieldOf("bonus_chance").forGetter(r -> r.bonusChance)
        ).apply(i, CrystalBallRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, CrystalBallRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                RecipeCodecs.ELEMENTAL_TYPE_LIST_STREAM, r -> r.affectedTypes,
                ByteBufCodecs.FLOAT, r -> r.consumeChance,
                ByteBufCodecs.FLOAT, r -> r.bonusChance,
                CrystalBallRecipe::new
        );

        @Override
        public MapCodec<CrystalBallRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrystalBallRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
