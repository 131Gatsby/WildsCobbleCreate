package io.github.chakyl.cobblemonfarmers.recipe;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared codecs for the recipe types. Recipe JSON keeps the 1.20.1 layout of the original mod:
 * result stacks are {"item": "...", "count": n} and enums are written by name.
 */
public final class RecipeCodecs {
    private RecipeCodecs() {
    }

    /** {"item": "ns:id", "count": n} (count optional), as written by the original mod's recipes. */
    public static final MapCodec<ItemStack> STACK_MAP = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(ItemStack::getItem),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ItemStack::getCount)
    ).apply(i, ItemStack::new));

    /** Legacy stack format, falling back to the vanilla 1.21 format ({"id": ..., "count": ...}). */
    public static final Codec<ItemStack> STACK = Codec.withAlternative(STACK_MAP.codec(), ItemStack.CODEC);

    public static final Codec<Stats> STAT = Codec.STRING.comapFlatMap(name -> {
        try {
            return DataResult.success(Stats.valueOf(name));
        } catch (IllegalArgumentException e) {
            return DataResult.error(() -> "Unknown stat: " + name);
        }
    }, Stats::name);
    public static final StreamCodec<ByteBuf, Stats> STAT_STREAM = ByteBufCodecs.STRING_UTF8.map(Stats::valueOf, Stats::name);

    public static final Codec<ElementalType> ELEMENTAL_TYPE = Codec.STRING.comapFlatMap(name -> {
        ElementalType type = ElementalTypes.INSTANCE.get(name);
        return type == null ? DataResult.error(() -> "Unknown elemental type: " + name) : DataResult.success(type);
    }, ElementalType::getName);
    public static final StreamCodec<ByteBuf, ElementalType> ELEMENTAL_TYPE_STREAM = ByteBufCodecs.stringUtf8(128)
            .map(name -> ElementalTypes.INSTANCE.get(name), ElementalType::getName);

    public static final StreamCodec<ByteBuf, List<ElementalType>> ELEMENTAL_TYPE_LIST_STREAM =
            ELEMENTAL_TYPE_STREAM.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACK_LIST_STREAM = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list());

    /** Ingredient written as {"item": ...} or {"tag": ...} (or an array of those). */
    public static final Codec<Ingredient> INGREDIENT = Ingredient.CODEC_NONEMPTY;

    /** First item of an ingredient, used as the "input" example shown in recipe viewers. */
    public static ItemStack firstItem(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1);
    }

    public static <T> List<T> copy(List<T> list) {
        return new ArrayList<>(list);
    }
}
