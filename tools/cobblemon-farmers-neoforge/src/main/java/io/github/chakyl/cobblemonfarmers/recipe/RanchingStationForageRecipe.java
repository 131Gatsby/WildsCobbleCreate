package io.github.chakyl.cobblemonfarmers.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.utils.RanchingForage;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.ArrayList;
import java.util.List;

import static io.github.chakyl.cobblemonfarmers.utils.RanchingStationUtils.applyQuality;
import static io.github.chakyl.cobblemonfarmers.utils.RanchingStationUtils.ranchingRecipeMatches;

public class RanchingStationForageRecipe implements Recipe<RecipeWrapper> {
    private final String pokemon;
    private final String form;
    private final NonNullList<RanchingForage> forages;

    public RanchingStationForageRecipe(String pokemon, String form, NonNullList<RanchingForage> forages) {
        this.pokemon = pokemon;
        this.form = form;
        this.forages = forages;
    }

    @Override
    public boolean matches(RecipeWrapper pContainer, Level pLevel) {
        return ranchingRecipeMatches(pContainer, pokemon, form);
    }

    @Override
    public ItemStack assemble(RecipeWrapper pContainer, HolderLookup.Provider registries) {
        return forages.get(0).getItem().copy();
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return forages.get(0).getItem().copy();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CobblemonFarmersRegistery.RecipeRegistry.RANCHING_STATION_FORAGE_SERIALIZER.get();
    }

    public List<ItemStack> getScaledDrops(int hearts, boolean shiny, double bonusMult) {
        List<ItemStack> drops = new ArrayList<>(this.forages.size());
        for (RanchingForage forage : forages) {
            if (forage.getMinHearts() <= hearts) {
                if (Math.random() < ((forage.getChance() * (shiny ? 2 : 1)) * (bonusMult > 0 ? 1 + (bonusMult * 0.01) : 1))) {
                    ItemStack result = forage.getItem();
                    if (forage.hasQuality()) {
                        result = applyQuality(result, hearts);
                    }
                    drops.add(result);
                }
            }
        }
        return drops;
    }

    public String getPokemon() { return pokemon; }

    public String getForm() { return form; }

    public NonNullList<RanchingForage> getForages(HolderLookup.Provider registries) {
        return this.forages;
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<RanchingStationForageRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "ranching_station/forage";

        @Override
        public String toString() {
            return ID;
        }
    }

    public static class Serializer implements RecipeSerializer<RanchingStationForageRecipe> {
        private static final MapCodec<RanchingForage> FORAGE_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                RecipeCodecs.STACK_MAP.forGetter(RanchingForage::getItem),
                Codec.DOUBLE.optionalFieldOf("chance", 0.0).forGetter(RanchingForage::getChance),
                Codec.BOOL.optionalFieldOf("has_quality", false).forGetter(RanchingForage::hasQuality),
                Codec.INT.optionalFieldOf("min_hearts", 0).forGetter(RanchingForage::getMinHearts)
        ).apply(i, RanchingForage::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, RanchingForage> FORAGE_STREAM = StreamCodec.composite(
                ItemStack.STREAM_CODEC, RanchingForage::getItem,
                ByteBufCodecs.DOUBLE, RanchingForage::getChance,
                ByteBufCodecs.BOOL, RanchingForage::hasQuality,
                ByteBufCodecs.VAR_INT, RanchingForage::getMinHearts,
                RanchingForage::new
        );

        public static final MapCodec<RanchingStationForageRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("pokemon").forGetter(RanchingStationForageRecipe::getPokemon),
                Codec.STRING.optionalFieldOf("form", "").forGetter(RanchingStationForageRecipe::getForm),
                FORAGE_CODEC.codec().listOf().fieldOf("forages").forGetter(r -> r.forages)
        ).apply(i, (pokemon, form, forages) -> new RanchingStationForageRecipe(pokemon, form, toNonNull(forages))));

        public static final StreamCodec<RegistryFriendlyByteBuf, RanchingStationForageRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, RanchingStationForageRecipe::getPokemon,
                ByteBufCodecs.STRING_UTF8, RanchingStationForageRecipe::getForm,
                FORAGE_STREAM.apply(ByteBufCodecs.list()), r -> r.forages,
                (pokemon, form, forages) -> new RanchingStationForageRecipe(pokemon, form, toNonNull(forages))
        );

        private static NonNullList<RanchingForage> toNonNull(List<RanchingForage> list) {
            NonNullList<RanchingForage> out = NonNullList.withSize(list.size(), RanchingForage.getDefaultInstance());
            for (int i = 0; i < list.size(); i++) out.set(i, list.get(i));
            return out;
        }

        @Override
        public MapCodec<RanchingStationForageRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RanchingStationForageRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
