package io.github.chakyl.cobblemonfarmers.blockentity;

import com.cobblemon.mod.common.api.types.ElementalTypes;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.block.MysteryMineBlock;
import io.github.chakyl.cobblemonfarmers.recipe.CraftStationRecipe;
import io.github.chakyl.cobblemonfarmers.recipe.MysteryMineRecipe;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.MysteryMineMenu;
import io.github.chakyl.cobblemonfarmers.utils.PokeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static io.github.chakyl.cobblemonfarmers.utils.PokeUtils.insertIntoFacingOrPopOut;

public class MysteryMineBlockEntity extends StationBaseBlockEntity implements MenuProvider {
    protected final ContainerData data;
    private int progress = 0;
    private int craftingTime;
    private ResourceLocation lastRecipeID;
    private boolean checkNewRecipe;
    private boolean swapPriority = false;

    private final ItemStackHandler inputInventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            checkNewRecipe = true;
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
                checkNewRecipe = true;
                initializeWorker();
                setChanged();
            }
        }
    };

    public MysteryMineBlockEntity(BlockPos pos, BlockState state) {
        super(CobblemonFarmersRegistery.BlockEntityRegistry.MYSTERY_MINE.get(), pos, state);
        this.checkNewRecipe = true;
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> getDataSendableTime(MysteryMineBlockEntity.this.progress);
                    case 1 -> getDataSendableTime(MysteryMineBlockEntity.this.craftingTime);
                    case 2 -> Mth.floor(MysteryMineBlockEntity.this.speedModifier * 100);
                    case 3 -> Mth.floor(MysteryMineBlockEntity.this.bonusSpeed * 100);
                    case 4 -> MysteryMineBlockEntity.this.multChance;
                    case 5 -> MysteryMineBlockEntity.this.bonusMult;
                    case 6 -> MysteryMineBlockEntity.this.swapPriority ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> MysteryMineBlockEntity.this.progress = pValue;
                    case 1 -> MysteryMineBlockEntity.this.craftingTime = pValue;
                    case 2 -> MysteryMineBlockEntity.this.speedModifier = (double) pValue / 100;
                    case 3 -> MysteryMineBlockEntity.this.bonusSpeed = (double) pValue / 100;
                    case 4 -> MysteryMineBlockEntity.this.multChance = pValue;
                    case 5 -> MysteryMineBlockEntity.this.bonusMult = pValue;
                    case 6 -> MysteryMineBlockEntity.this.swapPriority = pValue == 1;
                }

            }

            @Override
            public int getCount() {
                return 7;
            }
        };
    }

    @Override
    public ItemStack getPokemonItem() {
        return this.pokemonInventory.getStackInSlot(0);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        boolean didInventoryChange = false;
        super.tick(level, pos, state);
        if (!level.isClientSide()) {
            if (this.hasWorker() && this.hasInput()) {
                Optional<MysteryMineRecipe> recipe = this.getMatchingRecipe(new RecipeWrapper(this.inputInventory));
                if (recipe.isPresent() && this.canProcess(recipe.get()) && PokeUtils.validWorkerType(this, recipe.get().getElementalType(), level)) {
                    didInventoryChange = this.processRecipe(recipe.get());
                    if (this.speedModifier <= 0) {
                        this.fetchSpeedModifier(recipe.get().getSpeedStat());
                        this.fetchMultChance(recipe.get().getMultStat());
                    }
                } else {
                    this.speedModifier = 0;
                    this.multChance = 0;
                    this.progress = Mth.clamp(this.progress - 2, 0, this.craftingTime);
                }
            } else if (this.progress > 0) {
                this.progress = Mth.clamp(this.progress - 2, 0, this.craftingTime);
                this.speedModifier = 0;
                this.multChance = 0;
            }
            if (didInventoryChange) {
                setChanged();
            }
        }

    }

    public void setPrioritySwapped() {
        this.swapPriority = !this.swapPriority;
        checkNewRecipe = true;
        setChanged();
    }

    @Override
    public boolean hasWorker() {
        return !this.pokemonInventory.getStackInSlot(0).isEmpty() && this.primaryType != null;
    }

    public boolean hasInput() {
        return !this.inputInventory.getStackInSlot(0).isEmpty();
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
        return new MysteryMineMenu(pContainerId, pPlayerInventory, this, this.data);
    }

    private Optional<MysteryMineRecipe> getMatchingRecipe(RecipeWrapper inventoryWrapper) {
        if (level == null) return Optional.empty();
        if (lastRecipeID != null) {
            Recipe<RecipeWrapper> recipe = PokeUtils.getRecipeById(level, lastRecipeID);
            if (recipe instanceof MysteryMineRecipe) {
                if (recipe.matches(inventoryWrapper, level) && PokeUtils.validWorkerType(this, ((MysteryMineRecipe) recipe).getElementalType(), level)) {
                    return Optional.of((MysteryMineRecipe) recipe);
                }
            }
        }
        if (checkNewRecipe) {
            List<MysteryMineRecipe> validRecipes = level.getRecipeManager().getRecipesFor(MysteryMineRecipe.Type.INSTANCE, inventoryWrapper, level).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
            MysteryMineRecipe foundRecipe = null;
            for (MysteryMineRecipe recipe : validRecipes) {
                if (PokeUtils.priorityWorkerType(this, recipe.getElementalType(), level, this.swapPriority)) {
                    foundRecipe = recipe;
                    break;
                }
            }
            if (foundRecipe == null) {
                for (MysteryMineRecipe recipe : validRecipes) {
                    if (PokeUtils.priorityWorkerType(this, recipe.getElementalType(), level, !this.swapPriority)) {
                        foundRecipe = recipe;
                        break;
                    }
                }
            }
            if (foundRecipe != null) {
                ResourceLocation newRecipeID = PokeUtils.getRecipeId(level, foundRecipe);
                if (lastRecipeID != null && !lastRecipeID.equals(newRecipeID)) {
                    craftingTime = 0;
                }
                lastRecipeID = newRecipeID;
                return Optional.of(foundRecipe);
            }
        }
        checkNewRecipe = false;
        return Optional.empty();
    }

    private boolean processRecipe(MysteryMineRecipe recipe) {
        if (level == null) return false;

        ++progress;
        craftingTime = recipe.getCraftingTime();
        if (Mth.floor(progress * getBoostedSpeedModifier()) < craftingTime) {
            return false;
        }
        progress = 0;
        NonNullList<ItemStack> results = recipe.getResults(null);
        ItemStack outputItem;
        List<Integer> weights = recipe.getWeights(null);
        int weightTotal = 0;
        int currentWeight = 0;
        for (Integer weight : weights) weightTotal += weight;
        int result = 1;
        if (weightTotal > 1) {
            Random r = new Random();
            result = r.nextInt(weightTotal) + 1;
        }

        for (int i = 0; i < results.size(); i++) {
            currentWeight += weights.get(i);
            if (currentWeight >= result) {
                int mult = 1;
                int multChance = getBoostedMultChance();
                if (multChance > 0) {
                    int currentChance = multChance;
                    while (currentChance > 0) {
                        if (level.getRandom().nextDouble() * 100 <  Math.min(currentChance, 100)) {
                            mult++;
                        }
                        currentChance -= 100;
                    }
                }
                outputItem = results.get(i).copy();
                outputItem.setCount(Mth.clamp(outputItem.getCount() * mult, 0, outputItem.getMaxStackSize()));
                insertIntoFacingOrPopOut(level, this.getBlockPos(), this.getBlockState().getValue(MysteryMineBlock.FACING), outputItem.copy());
                if (recipe.getCraftingTime() > 30 || Math.random() < 0.25) {
                    this.bonusSpeed = 0;
                }
                this.bonusMult = 0;
                break;
            }
        }
        if (level.getRandom().nextDouble() < recipe.getConsumeChance()) {
            this.inputInventory.getStackInSlot(0).shrink(1);
            return true;
        }
        return false;
    }

    protected boolean canProcess(MysteryMineRecipe recipe) {
        ItemStack resultStack = recipe.getResultItem(this.level.registryAccess());
        if (resultStack.isEmpty()) {
            return false;
        }
        return true;
    }

    public MysteryMineRecipe getCurrentRecipe() {
        Optional<MysteryMineRecipe> recipe = this.getMatchingRecipe(new RecipeWrapper(this.inputInventory));
        if (recipe.isPresent() && this.canProcess(recipe.get()) && PokeUtils.validWorkerType(this, recipe.get().getElementalType(), level)) {
            return recipe.get();
        }
        return null;
    }

    @Override
    public boolean canReceiveBonusMult() {
        if (this.hasBonusMult()) return false;
        MysteryMineRecipe recipe = getCurrentRecipe();
        if (recipe != null) {
            return recipe.getMultStat() != null;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        if (owner != null) data.putUUID("Owner", owner);
        data.put("InputInventory", this.inputInventory.serializeNBT(registries));
        data.put("PokemonInventory", this.pokemonInventory.serializeNBT(registries));
        data.putString("PrimaryType", this.primaryType != null ? this.primaryType.getName() : "");
        data.putString("SecondaryType", this.secondaryType != null ? this.secondaryType.getName() : "");
        data.putInt("CraftingTime", craftingTime);
        data.putInt("Progress", progress);
        data.putInt("BonusMult", this.bonusMult);
        data.putDouble("BonusSpeed", this.bonusSpeed);
        data.putBoolean("SwapPriority", swapPriority);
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
        primaryType = ElementalTypes.INSTANCE.get(data.getString("PrimaryType"));
        secondaryType = ElementalTypes.INSTANCE.get(data.getString("SecondaryType"));
        craftingTime = data.getInt("CraftingTime");
        progress = data.getInt("Progress");
        bonusMult = data.getInt("BonusMult");
        bonusSpeed = data.getDouble("BonusSpeed");
        swapPriority = data.getBoolean("SwapPriority");
        publicContract = data.getBoolean("PublicContract");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.cobblemon_farmers.mystery_mine");
    }

}
