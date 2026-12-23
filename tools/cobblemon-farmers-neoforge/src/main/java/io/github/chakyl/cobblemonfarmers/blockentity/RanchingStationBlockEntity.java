package io.github.chakyl.cobblemonfarmers.blockentity;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.DropTable;
import com.cobblemon.mod.common.api.drop.ItemDropEntry;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.tags.CobblemonItemTags;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.block.RanchingStationBlock;
import io.github.chakyl.cobblemonfarmers.recipe.RanchingStationForageRecipe;
import io.github.chakyl.cobblemonfarmers.recipe.RanchingStationMilkingRecipe;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.RanchingStationMenu;
import io.github.chakyl.cobblemonfarmers.utils.PokeUtils;
import io.github.chakyl.cobblemonfarmers.tag.CobblemonFarmersTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import net.minecraft.core.registries.BuiltInRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

import static io.github.chakyl.cobblemonfarmers.utils.PokeUtils.*;
import static io.github.chakyl.cobblemonfarmers.utils.RanchingStationUtils.compareDay;
import static io.github.chakyl.cobblemonfarmers.utils.RanchingStationUtils.getDay;

public class RanchingStationBlockEntity extends StationBaseBlockEntity implements MenuProvider {
    protected final ContainerData data;
    private int dayLastForaged;
    private int dayLastMilked;
    private int dayLastMagicSheared;
    private int dayLastFed;

    private final ItemStackHandler inputInventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            setChanged();
        }
    };

    private final ItemStackHandler pokemonInventory = new ItemStackHandler(1) {
        private ItemStack previousWorker;

        @Override
        protected void onContentsChanged(int slot) {
            ItemStack current = getStackInSlot(slot);
            if (previousWorker == null || !ItemStack.matches(current, previousWorker)) {
                this.previousWorker = current.copy();
                super.onContentsChanged(slot);
                setChanged();
                initializeWorker();
            }
        }
    };

    public RanchingStationBlockEntity(BlockPos pos, BlockState state) {
        super(CobblemonFarmersRegistery.BlockEntityRegistry.RANCHING_STATION.get(), pos, state);
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> RanchingStationBlockEntity.this.dayLastMagicSheared;
                    case 1 -> RanchingStationBlockEntity.this.dayLastForaged;
                    case 2 -> RanchingStationBlockEntity.this.dayLastMilked;
                    case 3 -> RanchingStationBlockEntity.this.dayLastFed;
                    case 4 -> RanchingStationBlockEntity.this.bonusMult;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> RanchingStationBlockEntity.this.dayLastMagicSheared = pValue;
                    case 1 -> RanchingStationBlockEntity.this.dayLastForaged = pValue;
                    case 2 -> RanchingStationBlockEntity.this.dayLastMilked = pValue;
                    case 3 -> RanchingStationBlockEntity.this.dayLastFed = pValue;
                    case 4 -> RanchingStationBlockEntity.this.bonusMult = pValue;
                }

            }

            @Override
            public int getCount() {
                return 5;
            }
        };
    }

    public void generateParticles(ServerLevel level, BlockPos pos, SimpleParticleType particleType) {
        level.sendParticles(
                particleType,
                pos.getX(),
                pos.getY() + 1,
                pos.getZ(),
                8,
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.1
        );
    }

    @Override
    public ItemStack getPokemonItem() {
        return this.pokemonInventory.getStackInSlot(0);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        super.tick(level, pos, state);
        if (!level.isClientSide() && level.getGameTime() % 20 == 0) {
            if (this.hasWorker() && hasInput()) {
                if (this.isHungry(level) && this.inputInventory.getStackInSlot(0).is(CobblemonItemTags.BERRIES)) {
                    this.level.playSound(null, this.getBlockPos(), CobblemonSounds.BERRY_EAT, SoundSource.BLOCKS, 1.0F, 0.9F);
                    this.dayLastFed = getDay(level);
                    this.consumeBerry(this.inputInventory.getStackInSlot(0));
                    this.inputInventory.getStackInSlot(0).shrink(1);
                    setChanged();
                }
            }
        }
    }

    public void increaseFriendship(int amount) {
        ItemStack workerStack = this.pokemonInventory.getStackInSlot(0);
        CompoundTag pokeData = PokeUtils.getPokeData(workerStack);
        pokeData.putInt("Friendship", pokeData.getInt("Friendship") + amount);
        PokeUtils.setPokeData(workerStack, pokeData);
        ((ServerLevel) this.level).sendParticles(
                ParticleTypes.HEART,
                this.getBlockPos().getX(),
                this.getBlockPos().getY() + 1,
                this.getBlockPos().getZ(),
                amount,
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.2 * Mth.randomBetween(level.random, -2, 2),
                0.1
        );
    }

    public void consumeBerry(ItemStack berry) {
        if (berry.is(CobblemonFarmersTags.UNCOMMON_BERRIES)) {
            if (this.level.getRandom().nextDouble() < 0.5) this.increaseFriendship(1);
        }
        if (berry.is(CobblemonFarmersTags.RARE_BERRIES)) {
            this.increaseFriendship(1);
        }
        if (berry.is(CobblemonFarmersTags.LEGENDARY_BERRIES)) {
            this.increaseFriendship(2);
        }
    }

    public boolean isHungry(Level level) {
        return compareDay(getDay(level), this.dayLastFed, 1);
    }

    @Override
    public boolean hasWorker() {
        boolean hasWorker = !this.pokemonInventory.getStackInSlot(0).isEmpty();
        if (hasWorker && this.getWorkerEntity() == null) this.initializeWorker();
        return hasWorker;
    }

    public boolean hasInput() {
        return !this.inputInventory.getStackInSlot(0).isEmpty();
    }

    public void handleInteraction(Level level, ServerPlayer pPlayer, BlockPos pPos, Item item) {
        if (this.hasWorker()) {
            if (isHungry(level) && (item.getDefaultInstance().is(CobblemonFarmersTags.MAGIC_SHEARS_RANCHING_STATION) || item.getDefaultInstance().is(CobblemonFarmersTags.MILKS_RANCHING_STATION))) {
                pPlayer.displayClientMessage(
                        Component.translatable("message.cobblemon_farmers.ranching_station.hungry").withStyle(ChatFormatting.RED),
                        true
                );
            }
            if (!isHungry(level)) {
                if (item == Items.AIR && canForageToday(level) && hasForageRecipe()) {
                    if (harvestForage(level, null, null)) return;
                } else if (item.getDefaultInstance().is(CobblemonFarmersTags.MAGIC_SHEARS_RANCHING_STATION)) {
                    if (this.getRanchingPower() < 5) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.needs_hearts").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (!canMagicShearToday(level)) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.too_soon").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (!hasMagicShearDrops()) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.cannot_be_magic_sheared").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (magicShear(level, pPlayer, null, null)) return;
                } else if (item.getDefaultInstance().is(CobblemonFarmersTags.MILKS_RANCHING_STATION)) {
                    if (this.getRanchingPower() < 1) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.needs_hearts").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (!canMilkToday(level)) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.too_soon").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (!hasMilkingRecipe()) {
                        pPlayer.displayClientMessage(
                                Component.translatable("message.cobblemon_farmers.ranching_station.cannot_be_milked").withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (milkPokemon(level, pPlayer, null, null)) return;
                }
            }
        }
        pPlayer.openMenu(this, pPos);
    }

    private RanchingStationForageRecipe getForageRecipe() {
        List<RanchingStationForageRecipe> validRecipes = level.getRecipeManager().getRecipesFor(RanchingStationForageRecipe.Type.INSTANCE, new RecipeWrapper(this.pokemonInventory), level).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        for (RanchingStationForageRecipe recipe : validRecipes) {
            return recipe;
        }
        return null;
    }

    public boolean hasForageRecipe() {
        return hasWorker() && getForageRecipe() != null;
    }

    public boolean canForageToday(Level level) {
        return compareDay(getDay(level), this.dayLastForaged, 1);
    }

    public boolean harvestForage(Level level, BlockPos overridePos, Direction overrideDirection) {
        RanchingStationForageRecipe currentRecipe = getForageRecipe();
        if (currentRecipe != null) {
            this.dayLastForaged = getDay(level);
            List<ItemStack> drops = currentRecipe.getScaledDrops(this.getRanchingPower(), this.getWorkerEntity().getPokemon().getShiny(), ((double) this.bonusMult / 100));
            if (!drops.isEmpty()) {
                BlockPos pos = this.getBlockPos();
                for (ItemStack drop : drops) {
                    if (overridePos != null && overrideDirection != null) {
                        insertIntoFacingOrPopOut(level, overridePos, overrideDirection, drop.copy());
                    } else {
                        Block.popResourceFromFace(level, pos, Direction.UP, drop.copy());
                    }
                }
                this.level.playSound(null, this.getBlockPos(), CobblemonSounds.BERRY_HARVEST, SoundSource.BLOCKS, 1.0F, 0.9F);
                generateParticles((ServerLevel) level, pos, ParticleTypes.WAX_ON);
                this.bonusMult = 0;
                return true;
            }
        } else {
            return false;
        }
        return false;
    }

    private DropTable getMagicShearDrops() {
        if (!this.hasWorker()) return null;
        Species species = Objects.requireNonNull(PokemonSpecies.INSTANCE.getByName(getSpeciesFromStack(this.pokemonInventory.getStackInSlot(0))));
        return species.getDrops();
    }

    public boolean hasMagicShearDrops() {
        return hasWorker() && !getMagicShearDrops().getEntries().isEmpty();
    }

    public boolean canMagicShearToday(Level level) {
        return compareDay(getDay(level), this.dayLastMagicSheared, 1);
    }

    public boolean magicShear(Level level, Player player, BlockPos overridePos, Direction overrideDirection) {
        DropTable dropTable = getMagicShearDrops();
        if (dropTable != null) {
            this.dayLastMagicSheared = getDay(level);
            List<DropEntry> drops = dropTable.getDrops(dropTable.getAmount(), this.getWorkerEntity().getPokemon());
            this.level.playSound(null, this.getBlockPos(), SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (drops.isEmpty() && this.getWorkerEntity().getPokemon().getShiny())
                drops = dropTable.getDrops(dropTable.getAmount(), this.getWorkerEntity().getPokemon());
            if (!drops.isEmpty()) {
                BlockPos pos = this.getBlockPos();
                for (DropEntry drop : drops) {
                    if (overridePos != null && overrideDirection != null && drop instanceof ItemDropEntry itemDropEntry) {
                        Item dropItem = BuiltInRegistries.ITEM.get(itemDropEntry.getItem());
                        if (dropItem == null || dropItem instanceof AirItem) continue;
                        ItemStack item = new ItemStack(dropItem, itemDropEntry.getQuantityRange() == null ? itemDropEntry.getQuantity() : this.level.getRandom().nextIntBetweenInclusive(itemDropEntry.getQuantityRange().getFirst(), itemDropEntry.getQuantityRange().getLast()));
                        if (itemDropEntry.getComponents() != null && !itemDropEntry.getComponents().isJsonNull()) {
                            net.minecraft.core.component.DataComponentPatch.CODEC
                                    .parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, this.level.registryAccess()), itemDropEntry.getComponents())
                                    .result().ifPresent(item::applyComponents);
                        }
                        if (!item.isEmpty()) insertIntoFacingOrPopOut(level, overridePos, overrideDirection, item);
                    } else {
                        drop.drop(null, (ServerLevel) level, this.getBlockPos().getCenter(), null);
                    }
                }
                generateParticles((ServerLevel) level, pos, ParticleTypes.WAX_ON);
                generateParticles((ServerLevel) level, pos, ParticleTypes.WAX_OFF);
                return true;
            }
        }
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable("message.cobblemon_farmers.ranching_station.no_drops"),
                    true
            );
        }
        return true;
    }

    @Override
    public boolean canReceiveBonusMult() {
        return !this.hasBonusMult();
    }

    @Override
    public boolean canReceiveBonusSpeed() {
        return false;
    }

    private RanchingStationMilkingRecipe getMilkingRecipe() {
        List<RanchingStationMilkingRecipe> validRecipes = level.getRecipeManager().getRecipesFor(RanchingStationMilkingRecipe.Type.INSTANCE, new RecipeWrapper(this.pokemonInventory), level).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        for (RanchingStationMilkingRecipe recipe : validRecipes) {
            return recipe;
        }
        return null;
    }

    public boolean hasMilkingRecipe() {
        return hasWorker() && getMilkingRecipe() != null;
    }

    public boolean canMilkToday(Level level) {
        return compareDay(getDay(level), this.dayLastMilked, 1);
    }

    public void initializeDayData(Level level) {
        int day = getDay(level);
        this.dayLastFed = day;
        this.dayLastMilked = day;
        this.dayLastForaged = day;
        this.dayLastMagicSheared = day;
    }


    public boolean milkPokemon(Level level, Player player, BlockPos overridePos, Direction overrideDirection) {
        RanchingStationMilkingRecipe currentRecipe = getMilkingRecipe();
        if (currentRecipe != null) {
            this.dayLastMilked = getDay(level);
            ItemStack milk = currentRecipe.getMilk(this.getRanchingPower());
            if (!milk.isEmpty()) {
                BlockPos pos = this.getBlockPos();
                if (player != null && currentRecipe.getIsBucketConsumed()) {
                    ItemUtils.createFilledResult(player.getMainHandItem(), player, milk.copy(), true);
                } else {
                    if (overridePos != null && overrideDirection != null) {
                        insertIntoFacingOrPopOut(level, overridePos, overrideDirection, milk.copy());
                    } else {
                        Block.popResourceFromFace(level, pos, this.getBlockState().getValue(RanchingStationBlock.FACING), milk.copy());
                    }
                }
                this.level.playSound(null, this.getBlockPos(), SoundEvents.COW_MILK, SoundSource.BLOCKS, 1.0F, 1.0F);
                generateParticles((ServerLevel) level, pos, ParticleTypes.WAX_ON);
                return true;
            }
        } else {
            return false;
        }
        return false;
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        return this.inputInventory;
    }

    public IItemHandler getPokemonHandler() {
        return this.pokemonInventory;
    }

        @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null)
            this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

            public void drops() {
        SimpleContainer inventory = new SimpleContainer(2);
        inventory.setItem(0, inputInventory.getStackInSlot(0));
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new RanchingStationMenu(pContainerId, pPlayerInventory, this, this.data);
    }

    public int getRanchingPower() {
        int friendshipHearts = getFriendshipHearts();
        int hpHearts = getHPHearts();
        return Math.min(friendshipHearts + hpHearts, 10);
    }

    public int getFriendshipHearts() {
        ItemStack pokemonItem = getPokemonItem();
        if (pokemonItem.isEmpty()) return 0;
        Pokemon pokemon = getItemFormPokemon(pokemonItem, this.level);
        return ((int) (5 * ((double) pokemon.getFriendship() / Cobblemon.config.getMaxPokemonFriendship()))) * (pokemon.getShiny() ? 2 : 1);
    }

    public int getHPHearts() {
        ItemStack pokemonItem = getPokemonItem();
        if (pokemonItem.isEmpty()) return 0;
        Pokemon pokemon = getItemFormPokemon(pokemonItem, this.level);
        return ((int) (5 * ((double) pokemon.getStat(Stats.HP) / 250))) * (pokemon.getShiny() ? 2 : 1);  // Base Stat Max + IV + EV: 255 + 31 + 252) / 2 = 53.8
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        if (owner != null) data.putUUID("Owner", owner);
        data.put("InputInventory", this.inputInventory.serializeNBT(registries));
        data.put("PokemonInventory", this.pokemonInventory.serializeNBT(registries));
        data.putInt("DayLastMagicSheared", dayLastMagicSheared);
        data.putInt("DayLastForaged", dayLastForaged);
        data.putInt("DayLastMilked", dayLastMilked);
        data.putInt("DayLastFed", dayLastFed);
        data.putInt("BonusMult", bonusMult);
        data.putBoolean("PublicContract", publicContract);
        tag.put(CobblemonFarmers.MODID, data);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider registries) {
        super.loadAdditional(pTag, registries);
        CompoundTag data = pTag.getCompound(CobblemonFarmers.MODID);
        owner = data.hasUUID("Owner") ? data.getUUID("Owner") : null;
        if (data.contains("InputInventory", Tag.TAG_COMPOUND)) {
            this.inputInventory.deserializeNBT(registries, data.getCompound("InputInventory"));
        }
        if (data.contains("PokemonInventory", Tag.TAG_COMPOUND)) {
            CompoundTag newInvTag = data.getCompound("PokemonInventory");
            if (!this.pokemonInventory.serializeNBT(registries).equals(newInvTag)) {
                this.pokemonInventory.deserializeNBT(registries, newInvTag);
                this.initializeWorker();
            }
        }
        dayLastMagicSheared = data.getInt("DayLastMagicSheared");
        dayLastForaged = data.getInt("DayLastForaged");
        dayLastMilked = data.getInt("DayLastMilked");
        dayLastFed = data.getInt("DayLastFed");
        bonusMult = data.getInt("BonusMult");
        publicContract = data.getBoolean("PublicContract");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.cobblemon_farmers.ranching_station");
    }

}
