package io.github.chakyl.cobblemonfarmers.recipe;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MysteryMineRecipe implements Recipe<RecipeWrapper> {
    private final Ingredient ingredient;
    private final NonNullList<ItemStack> results;
    private final List<Integer> weights;
    private final int craftingTime;
    private final ElementalType elementalType;
    private final Stats speedStat;
    private final Stats multStat;
    private final float consumeChance;

    public MysteryMineRecipe(Ingredient ingredient, int craftingTime, ElementalType elementalType, Stats speedStat, Stats multStat, NonNullList<ItemStack> results, List<Integer> weights, float consumeChance) {
        this.ingredient = ingredient;
        this.results = results;
        this.weights = weights;
        this.craftingTime = craftingTime;
        this.elementalType = elementalType;
        this.speedStat = speedStat;
        this.multStat = multStat;
        this.consumeChance = consumeChance;
    }

    @Override
    public boolean matches(RecipeWrapper recipeWrapper, Level level) {
        return ingredient.test(recipeWrapper.getItem(0));
    }

    @Override
    public ItemStack assemble(RecipeWrapper recipeWrapper, HolderLookup.Provider registries) {
        return results.get(0).copy();
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return results.get(0).copy();
    }

    public Ingredient getIngredient() { return ingredient; }
    public int getCraftingTime() { return craftingTime; }
    public ElementalType getElementalType() { return elementalType; }
    public Stats getSpeedStat() { return speedStat; }
    public Stats getMultStat() { return multStat; }
    public float getConsumeChance() { return consumeChance; }

    public NonNullList<ItemStack> getResults(HolderLookup.Provider registries) {
        return results;
    }

    public List<Integer> getWeights(HolderLookup.Provider registries) {
        return weights;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.MYSTERY_MINE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<MysteryMineRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "mystery_mine";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<MysteryMineRecipe> {
        /** One entry of "results": {item, count, weight (default 1)}. */
        private record Entry(ItemStack stack, int weight) {
        }

        private static final MapCodec<Entry> ENTRY = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.STACK_MAP.forGetter(Entry::stack),
                Codec.INT.optionalFieldOf("weight", 1).forGetter(Entry::weight)
        ).apply(i, Entry::new));

        private static NonNullList<ItemStack> stacks(List<Entry> entries) {
            NonNullList<ItemStack> out = NonNullList.withSize(entries.size(), ItemStack.EMPTY);
            for (int i = 0; i < entries.size(); i++) out.set(i, entries.get(i).stack());
            return out;
        }

        private static List<Integer> weights(List<Entry> entries) {
            List<Integer> out = new ArrayList<>();
            for (Entry e : entries) out.add(e.weight());
            return out;
        }

        private static List<Entry> entries(MysteryMineRecipe r) {
            List<Entry> out = new ArrayList<>();
            for (int i = 0; i < r.results.size(); i++) out.add(new Entry(r.results.get(i), r.weights.get(i)));
            return out;
        }

        public static final MapCodec<MysteryMineRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.INGREDIENT.fieldOf("ingredient").forGetter(r -> r.ingredient),
                Codec.INT.fieldOf("crafting_time").forGetter(r -> r.craftingTime),
                RecipeCodecs.ELEMENTAL_TYPE.fieldOf("elemental_type").forGetter(r -> r.elementalType),
                RecipeCodecs.STAT.fieldOf("speed_stat").forGetter(r -> r.speedStat),
                RecipeCodecs.STAT.optionalFieldOf("mult_stat").forGetter(r -> Optional.ofNullable(r.multStat)),
                ENTRY.codec().listOf().fieldOf("results").forGetter(Serializer::entries),
                Codec.FLOAT.fieldOf("consume_chance").forGetter(r -> r.consumeChance)
        ).apply(i, (ingredient, time, type, speed, mult, entries, consume) ->
                new MysteryMineRecipe(ingredient, time, type, speed, mult.orElse(null), stacks(entries), weights(entries), consume)));

        public static final StreamCodec<RegistryFriendlyByteBuf, MysteryMineRecipe> STREAM_CODEC = StreamCodec.of(Serializer::write, Serializer::read);

        private static MysteryMineRecipe read(RegistryFriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            int size = buf.readVarInt();
            NonNullList<ItemStack> results = NonNullList.withSize(size, ItemStack.EMPTY);
            for (int i = 0; i < size; i++) results.set(i, ItemStack.STREAM_CODEC.decode(buf));
            List<Integer> weights = new ArrayList<>();
            for (int i = 0; i < size; i++) weights.add(buf.readVarInt());
            int craftingTime = buf.readVarInt();
            ElementalType type = RecipeCodecs.ELEMENTAL_TYPE_STREAM.decode(buf);
            Stats speedStat = RecipeCodecs.STAT_STREAM.decode(buf);
            Stats multStat = buf.readBoolean() ? RecipeCodecs.STAT_STREAM.decode(buf) : null;
            float consumeChance = buf.readFloat();
            return new MysteryMineRecipe(ingredient, craftingTime, type, speedStat, multStat, results, weights, consumeChance);
        }

        private static void write(RegistryFriendlyByteBuf buf, MysteryMineRecipe r) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.ingredient);
            buf.writeVarInt(r.results.size());
            for (ItemStack result : r.results) ItemStack.STREAM_CODEC.encode(buf, result);
            for (Integer weight : r.weights) buf.writeVarInt(weight);
            buf.writeVarInt(r.craftingTime);
            RecipeCodecs.ELEMENTAL_TYPE_STREAM.encode(buf, r.elementalType);
            RecipeCodecs.STAT_STREAM.encode(buf, r.speedStat);
            buf.writeBoolean(r.multStat != null);
            if (r.multStat != null) RecipeCodecs.STAT_STREAM.encode(buf, r.multStat);
            buf.writeFloat(r.consumeChance);
        }

        @Override
        public MapCodec<MysteryMineRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MysteryMineRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
