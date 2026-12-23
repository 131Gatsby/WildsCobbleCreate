package io.github.chakyl.cobblemonfarmers.utils;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.item.PokemonItem;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.chakyl.cobblemonfarmers.block.CraftStationBlock;
import io.github.chakyl.cobblemonfarmers.blockentity.StationBaseBlockEntity;
import io.github.chakyl.cobblemonfarmers.entity.ClientSidePokemon;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.helpers.WorkerSlot;
import io.github.chakyl.cobblemonfarmers.screen.helpers.WorkstationPartySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import com.cobblemon.mod.common.CobblemonItemComponents;
import com.cobblemon.mod.common.item.components.PokemonItemComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.chakyl.cobblemonfarmers.utils.GeneralUtils.getWorkerCap;

public class PokeUtils {

    public static ItemStack getPokemonItemForm(Pokemon pokemon) {
        if (pokemon == null) return new ItemStack(CobblemonFarmersRegistery.ItemRegistry.RETRIEVE_WORKER.get());
        ItemStack itemStack = PokemonItem.from(pokemon);
        RegistryAccess registryAccess = ServerLifecycleHooks.getCurrentServer().registryAccess();
        setPokeData(itemStack, pokemon.saveToNBT(registryAccess, new CompoundTag()));
        return itemStack;
    }

    /** The full serialized Pokemon stored on a worker item (empty tag if the item has none). */
    public static CompoundTag getPokeData(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return new CompoundTag();
        return customData.copyTag().getCompound("pokeData");
    }

    public static void setPokeData(ItemStack stack, CompoundTag pokeData) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("pokeData", pokeData));
    }

    public static boolean validWorkerType(StationBaseBlockEntity stationBaseBlockEntity, ElementalType type, Level level) {
        if (stationBaseBlockEntity.getPrimaryType() == null) return false;
        if (stationBaseBlockEntity.getPrimaryType().equals(type)) return true;
        return (stationBaseBlockEntity.getSecondaryType() != null && stationBaseBlockEntity.getSecondaryType().equals(type));
    }

    public static boolean priorityWorkerType(StationBaseBlockEntity stationBaseBlockEntity, ElementalType type, Level level, boolean secondary) {
        if (stationBaseBlockEntity.getPrimaryType() == null) return false;
        if (secondary && stationBaseBlockEntity.getSecondaryType() != null)
            return stationBaseBlockEntity.getSecondaryType().equals(type);
        return stationBaseBlockEntity.getPrimaryType().equals(type);
    }

    public static String getSpeciesFromStack(ItemStack stack) {
        CompoundTag pokeData = getPokeData(stack);
        if (pokeData.isEmpty()) throw new RuntimeException("Horrible thing happened! The Pokemon doesn't exist!!!!");
        String species = pokeData.getString("Species");
        return species.substring(species.indexOf(":") + 1);
    }

    public static Pokemon getItemFormPokemon(ItemStack pokeItem, Level level) {
        CompoundTag pokeData = getPokeData(pokeItem);
        if (pokeData.isEmpty()) throw new RuntimeException("Horrible thing happened! The Pokemon doesn't exist!!!!");

        if (level.isClientSide) {
            ClientSidePokemon clientPokemon = new ClientSidePokemon();
            clientPokemon.loadFromNBTClient(level.registryAccess(), pokeData);
            PokemonItemComponent component = pokeItem.get(CobblemonItemComponents.POKEMON_ITEM);
            if (component != null) {
                clientPokemon.setForcedAspects(new HashSet<>(component.getAspects()));
                clientPokemon.updateAspects();
            }
            return clientPokemon;
        }

        return new Pokemon().loadFromNBT(level.registryAccess(), pokeData);
    }

    public static float getPokemonRotation(BlockState blockState) {
        Direction facingDirection = blockState.getValue(CraftStationBlock.FACING).getOpposite();
        float rotation;
        switch (facingDirection) {
            case SOUTH -> rotation = 180f;
            case EAST -> rotation = 90f;
            case WEST -> rotation = 270f;
            default -> rotation = 0f;
        }
        return rotation;
    }

    public static float getPokemonOffset(BlockState blockState, float hitbox, boolean xOffset) {
        float resolvedHitbox = hitbox - 0.25f;
        Direction facingDirection = blockState.getValue(CraftStationBlock.FACING);
        float offset;
        switch (facingDirection) {
            case SOUTH -> offset = xOffset ? 0.5f : -1 * resolvedHitbox;
            case EAST -> offset = xOffset ? -1 * resolvedHitbox : 0.5f;
            case WEST -> offset = xOffset ? 1f + resolvedHitbox : 0.5f;
            default -> offset = xOffset ? 0.5f : 1f + resolvedHitbox;
        }
        return offset;
    }

    public static boolean hasWorkerSlot(Player player) {
        return Mth.floor(player.getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKERS_ASSIGNED).getValue()) < getWorkerCap(player);
    }

    public static void handlePartySlot(Player player, Level level, PlayerPartyStore party, WorkstationPartySlot partySlot, WorkerSlot workerSlot, boolean publicContract) {
        if (level.isClientSide()) return;
        int difference = 0;
        int slotIndex = partySlot.index - 36;
        ItemStack newWorker = partySlot.getItem().copy();
        Pokemon newWorkerPokemon = null;
        ItemStack oldWorker = workerSlot.getItem().copy();
        boolean noWorker = oldWorker.isEmpty();
        if (noWorker && (!publicContract && !hasWorkerSlot(player))) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp && partySlot.getItem().is(CobblemonItems.POKEMON_MODEL)) {
                sp.displayClientMessage(Component.translatable("message.cobblemon_farmers.no_free_worker_slot").withStyle(net.minecraft.ChatFormatting.RED), true);
            }
            return;
        }
        Pokemon oldWorkerPokemon = null;
        if (!oldWorker.isEmpty()) {
            oldWorkerPokemon = PokeUtils.getItemFormPokemon(oldWorker, level);
        }
        if (newWorker.is(CobblemonItems.POKEMON_MODEL)) {
            newWorkerPokemon = party.get(slotIndex);
        }
        if (newWorkerPokemon == null && noWorker) return;
        if (noWorker) {
            partySlot.set(CobblemonFarmersRegistery.ItemRegistry.RETRIEVE_WORKER.get().getDefaultInstance());
            party.remove(Objects.requireNonNull(newWorkerPokemon));
            difference--;
        } else {
            if (newWorkerPokemon != null && oldWorkerPokemon != null) {
                party.remove(Objects.requireNonNull(newWorkerPokemon));
                party.set(slotIndex, oldWorkerPokemon);
            }
            partySlot.set(oldWorker);
        }
        partySlot.setChanged();
        if (newWorker.is(CobblemonFarmersRegistery.ItemRegistry.RETRIEVE_WORKER.get())) {
            workerSlot.set(ItemStack.EMPTY);
            party.set(slotIndex, PokeUtils.getItemFormPokemon(oldWorker, level));
            difference++;
        } else if (newWorker.is(CobblemonItems.POKEMON_MODEL)) {
            workerSlot.set(newWorker);
        }
        if (!publicContract && difference != 0) {
            AttributeInstance attr = player.getAttribute(CobblemonFarmersRegistery.AttributeRegistry.WORKERS_ASSIGNED);
            attr.setBaseValue(attr.getValue() - difference);
        }
        level.playSound(null, player.getOnPos(), CobblemonSounds.GUI_CLICK, SoundSource.BLOCKS, 0.5F, 1.0F);
        workerSlot.setChanged();
    }

    public static String getStringifiedAspects(Set<String> aspects) {
        String aspectsString = "";
        if (!aspects.isEmpty()) {
            aspectsString = "-" + aspects.stream().sorted().collect(Collectors.joining("-")).toLowerCase().replace("?", "question").replace("!", "exclamation").replaceAll("[^a-z0-9/._-]", "");
        }
        return aspectsString;
    }

    public static void insertIntoFacingOrPopOut(Level level, BlockPos pos, Direction facing, ItemStack item) {
        BlockPos facingBlockPos = pos.relative(facing);
        boolean inserted = false;
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, facingBlockPos, facing.getOpposite());
        if (handler != null) {
            ItemStack remainder = ItemHandlerHelper.insertItem(handler, item, false);
            if (!remainder.isEmpty()) {
                Block.popResourceFromFace(level, facingBlockPos, Direction.UP, remainder);
            }
            inserted = true;
        }
        if (!inserted) {
            Block.popResourceFromFace(level, pos, Direction.UP, item);
        }
    }

    @SuppressWarnings("unchecked")
    public static net.minecraft.world.item.crafting.Recipe<net.neoforged.neoforge.items.wrapper.RecipeWrapper> getRecipeById(Level level, net.minecraft.resources.ResourceLocation id) {
        return level.getRecipeManager().byKey(id)
                .map(holder -> (net.minecraft.world.item.crafting.Recipe<net.neoforged.neoforge.items.wrapper.RecipeWrapper>) holder.value())
                .orElse(null);
    }

    public static net.minecraft.resources.ResourceLocation getRecipeId(Level level, net.minecraft.world.item.crafting.Recipe<?> recipe) {
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
            if (holder.value() == recipe) return holder.id();
        }
        return null;
    }
}
