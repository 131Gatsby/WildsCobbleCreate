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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.Optional;

import static io.github.chakyl.cobblemonfarmers.utils.RanchingStationUtils.*;

public class RanchingStationMilkingRecipe implements Recipe<RecipeWrapper> {
    private final String pokemon;
    private final String form;
    private final boolean consumeBucket;
    private final ItemStack smallMilk;
    private final ItemStack largeMilk;

    public RanchingStationMilkingRecipe(String pokemon, String form, boolean consumeBucket, ItemStack smallMilk, ItemStack largeMilk) {
        this.pokemon = pokemon;
        this.form = form;
        this.consumeBucket = consumeBucket;
        this.smallMilk = smallMilk;
        this.largeMilk = largeMilk;
    }

    @Override
    public boolean matches(RecipeWrapper pContainer, Level pLevel) {
        return ranchingRecipeMatches(pContainer, pokemon, form);
    }

    @Override
    public ItemStack assemble(RecipeWrapper pContainer, HolderLookup.Provider registries) {
        return this.smallMilk.copy();
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.smallMilk.copy();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.RANCHING_STATION_MILK_SERIALIZER.get();
    }

    public boolean milkIsSized() {
        return !this.smallMilk.isEmpty() && !this.largeMilk.isEmpty();
    }

    public ItemStack getMilk(int hearts) {
        ItemStack result = ItemStack.EMPTY;
        if (this.smallMilk.isEmpty()) result = this.largeMilk.copy();
        if (this.largeMilk.isEmpty()) result = this.smallMilk.copy();
        if (this.milkIsSized()) {
            if (hearts > 5) {
                result = this.largeMilk.copy();
            } else {
                result = this.smallMilk.copy();
            }
        }
        if (!result.isEmpty()) {
            result = milkIsSized() ? applyMilkQuality(result, hearts) : applyQuality(result, hearts);
        }
        return result;
    }

    public String getPokemon() { return pokemon; }

    public String getForm() { return form; }

    public boolean getIsBucketConsumed() {
        return this.consumeBucket;
    }

    public ItemStack getSmallMilk() {
        return this.smallMilk;
    }

    public ItemStack getLargeMilk() {
        return this.largeMilk;
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<RanchingStationMilkingRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "ranching_station/milk";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<RanchingStationMilkingRecipe> {
        /** {"sm": {item,count}, "lg": {item,count}}, either optional. */
        private record Milk(Optional<ItemStack> sm, Optional<ItemStack> lg) {
        }

        private static final MapCodec<ItemStack> MILK_STACK = RecipeCodecs.STACK_MAP;
        private static final Codec<Milk> MILK_CODEC = RecordCodecBuilder.create(i -> i.group(
                MILK_STACK.codec().optionalFieldOf("sm").forGetter(Milk::sm),
                MILK_STACK.codec().optionalFieldOf("lg").forGetter(Milk::lg)
        ).apply(i, Milk::new));

        public static final MapCodec<RanchingStationMilkingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("pokemon").forGetter(RanchingStationMilkingRecipe::getPokemon),
                Codec.STRING.optionalFieldOf("form", "").forGetter(RanchingStationMilkingRecipe::getForm),
                Codec.BOOL.fieldOf("consume_bucket").forGetter(RanchingStationMilkingRecipe::getIsBucketConsumed),
                MILK_CODEC.optionalFieldOf("milk", new Milk(Optional.empty(), Optional.empty())).forGetter(r ->
                        new Milk(r.smallMilk.isEmpty() ? Optional.empty() : Optional.of(r.smallMilk), r.largeMilk.isEmpty() ? Optional.empty() : Optional.of(r.largeMilk)))
        ).apply(i, (pokemon, form, consume, milk) -> new RanchingStationMilkingRecipe(pokemon, form, consume, milk.sm().orElse(ItemStack.EMPTY), milk.lg().orElse(ItemStack.EMPTY))));

        public static final StreamCodec<RegistryFriendlyByteBuf, RanchingStationMilkingRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, RanchingStationMilkingRecipe::getPokemon,
                ByteBufCodecs.STRING_UTF8, RanchingStationMilkingRecipe::getForm,
                ByteBufCodecs.BOOL, RanchingStationMilkingRecipe::getIsBucketConsumed,
                ItemStack.OPTIONAL_STREAM_CODEC, RanchingStationMilkingRecipe::getSmallMilk,
                ItemStack.OPTIONAL_STREAM_CODEC, RanchingStationMilkingRecipe::getLargeMilk,
                RanchingStationMilkingRecipe::new
        );

        @Override
        public MapCodec<RanchingStationMilkingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RanchingStationMilkingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
