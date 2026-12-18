package io.github.chakyl.cobblemonfarmers.blockentity;

import com.cobblemon.mod.common.api.types.ElementalTypes;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.recipe.CraftStationRecipe;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.CraftStationMenu;
import io.github.chakyl.cobblemonfarmers.utils.PokeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class CraftStationBlockEntity extends StationBaseBlockEntity implements MenuProvider {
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
    private final ItemStackHandler outputInventory = new ItemStackHandler(1) {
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

    public CraftStationBlockEntity(BlockPos pos, BlockState state) {
        super(CobblemonFarmersRegistery.BlockEntityRegistry.CRAFT_STATION.get(), pos, state);
        this.checkNewRecipe = true;
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> getDataSendableTime(CraftStationBlockEntity.this.progress);
                    case 1 -> getDataSendableTime(CraftStationBlockEntity.this.craftingTime);
                    case 2 -> Mth.floor(CraftStationBlockEntity.this.speedModifier * 100);
                    case 3 -> Mth.floor(CraftStationBlockEntity.this.bonusSpeed * 100);
                    case 4 -> CraftStationBlockEntity.this.multChance;
                    case 5 -> CraftStationBlockEntity.this.bonusMult;
                    case 6 -> CraftStationBlockEntity.this.swapPriority ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> CraftStationBlockEntity.this.progress = pValue;
                    case 1 -> CraftStationBlockEntity.this.craftingTime = pValue;
                    case 2 -> CraftStationBlockEntity.this.speedModifier = (double) pValue / 100;
                    case 3 -> CraftStationBlockEntity.this.bonusSpeed = (double) pValue / 100;
                    case 4 -> CraftStationBlockEntity.this.multChance = pValue;
                    case 5 -> CraftStationBlockEntity.this.bonusMult = pValue;
                    case 6 -> CraftStationBlockEntity.this.swapPriority = pValue == 1;
                }

            }

            @Override
            public int getCount() {
                return 7;
            }
        };
    }

    public List<ItemStack> getRenderItems() {
        List<ItemStack> stacks = new ArrayList<>(2);
        ItemStack inputStack = this.inputInventory.getStackInSlot(0);
        ItemStack outputStack = this.outputInventory.getStackInSlot(0);
        if (!inputStack.isEmpty()) stacks.add(inputStack);
        if (!outputStack.isEmpty()) stacks.add(outputStack);
        return stacks;
    }

    public void setPrioritySwapped() {
        this.swapPriority = !this.swapPriority;
        checkNewRecipe = true;
        setChanged();
    }

    @Override
    public ItemStack getPokemonItem() {
        return this.pokemonInventory.getStackInSlot(0);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        boolean hasWorker = this.hasWorker();
        boolean hasInput = !this.inputInventory.getStackInSlot(0).isEmpty();
        boolean didInventoryChange = false;
        super.tick(level, pos, state);
        if (!level.isClientSide()) {
            if (hasWorker && hasInput) {
                Optional<CraftStationRecipe> recipe = this.getMatchingRecipe(new RecipeWrapper(this.inputInventory));
                if (recipe.isPresent() && this.canProcess(recipe.get()) && PokeUtils.validWorkerType(this, recipe.get().getElementalType(), level)) {
                    didInventoryChange = this.processRecipe(recipe.get());
                    if (this.speedModifier <= 0) {
                        this.fetchSpeedModifier(recipe.get().getSpeedStat());
                        this.fetchMultChance(recipe.get().getMultStat());
                    }
                } else {
                    recipe.ifPresent(craftStationRecipe -> PokeUtils.validWorkerType(this, craftStationRecipe.getElementalType(), level));
                }
            } else if (this.progress > 0) {
                this.progress = Mth.clamp(this.progress - 2, 0, this.craftingTime);
                this.speedModifier = 0;
                this.multChance = 0;
            }
            if (didInventoryChange) {
                setChanged();
                level.sendBlockUpdated(pos, state, state, 3);
            }
        }

    }

    @Override
    public boolean hasWorker() {
        return !this.pokemonInventory.getStackInSlot(0).isEmpty() && this.primaryType != null;
    }

    private boolean processRecipe(CraftStationRecipe recipe) {
        if (level == null) return false;

        ++progress;
        craftingTime = recipe.getCraftingTime();
        if (Mth.floor(progress * this.getBoostedSpeedModifier()) < craftingTime) {
            return false;
        }
        ItemStack outputStack = outputInventory.getStackInSlot(0);
        ItemStack inputStack = inputInventory.getStackInSlot(0);
        ItemStack resultStack = recipe.getResultItem(this.level.registryAccess());
        ItemStack nbtResultStack = resultStack.copy();
        nbtResultStack.applyComponents(inputStack.getComponentsPatch());
        if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, nbtResultStack)) return false;
        progress = 0;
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
        if (outputStack.isEmpty()) {
            ItemStack newResult = resultStack.copy();
            newResult.applyComponents(inputStack.getComponentsPatch());
            newResult.setCount(newResult.getCount() * mult);
            outputInventory.setStackInSlot(0, newResult);
        } else if (ItemStack.isSameItem(outputStack, resultStack)) {
            for (int i = 0; i < mult; i++) {
                if (outputStack.getCount() < outputStack.getMaxStackSize()) outputStack.grow(resultStack.getCount());
            }
        }
        if (!inputStack.isEmpty()) inputStack.shrink(1);
        if (recipe.getCraftingTime() > 30 || Math.random() < 0.25) {
            this.bonusSpeed = 0;
        }
        this.bonusMult = 0;
        return true;
    }

    public CraftStationRecipe getCurrentRecipe() {
        Optional<CraftStationRecipe> recipe = this.getMatchingRecipe(new RecipeWrapper(this.inputInventory));
        if (recipe.isPresent() && this.canProcess(recipe.get()) && PokeUtils.validWorkerType(this, recipe.get().getElementalType(), level)) {
            return recipe.get();
        }
        return null;
    }

    @Override
    public boolean canReceiveBonusMult() {
        if (this.hasBonusMult()) return false;
        CraftStationRecipe recipe = getCurrentRecipe();
        if (recipe != null) {
            return recipe.getMultStat() != null;
        }
        return false;
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == Direction.DOWN) return this.outputInventory;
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
        inventory.setItem(1, outputInventory.getStackInSlot(0));
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new CraftStationMenu(pContainerId, pPlayerInventory, this, this.data);
    }

    private Optional<CraftStationRecipe> getMatchingRecipe(RecipeWrapper inventoryWrapper) {
        if (level == null) return Optional.empty();
        if (lastRecipeID != null) {
            Recipe<RecipeWrapper> recipe = PokeUtils.getRecipeById(level, lastRecipeID);
            if (recipe instanceof CraftStationRecipe) {
                if (recipe.matches(inventoryWrapper, level) && PokeUtils.validWorkerType(this, ((CraftStationRecipe) recipe).getElementalType(), level)) {
                    return Optional.of((CraftStationRecipe) recipe);
                }
                if (ItemStack.isSameItem(recipe.getResultItem(this.level.registryAccess()), this.outputInventory.getStackInSlot(0))) {
                    return Optional.empty();
                }
            }
        }

        if (checkNewRecipe) {
            List<CraftStationRecipe> validRecipes = level.getRecipeManager().getRecipesFor(CraftStationRecipe.Type.INSTANCE, inventoryWrapper, level).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
            CraftStationRecipe foundRecipe = null;
            for (CraftStationRecipe recipe : validRecipes) {
                if (PokeUtils.priorityWorkerType(this, recipe.getElementalType(), level, this.swapPriority)) {
                    foundRecipe = recipe;
                    break;
                }
            }
            if (foundRecipe == null) {
                for (CraftStationRecipe recipe : validRecipes) {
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


    protected boolean canProcess(CraftStationRecipe recipe) {
        ItemStack resultStack = recipe.getResultItem(this.level.registryAccess());

        if (resultStack.isEmpty()) {
            return false;
        } else {
            int mult = 1;
            int multChance = getBoostedMultChance();
            if (multChance >= 100) mult = 2;
            if (multChance >= 200) mult = 3;
            return outputInventory.getStackInSlot(0).getCount() + (resultStack.getCount() * mult) <= resultStack.getMaxStackSize();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        if (owner != null) data.putUUID("Owner", owner);
        data.put("InputInventory", this.inputInventory.serializeNBT(registries));
        data.put("OutputInventory", this.outputInventory.serializeNBT(registries));
        data.put("PokemonInventory", this.pokemonInventory.serializeNBT(registries));
        data.putString("PrimaryType", this.primaryType != null ? this.primaryType.getName() : "");
        data.putString("SecondaryType", this.secondaryType != null ? this.secondaryType.getName() : "");
        data.putInt("CraftingTime", craftingTime);
        data.putInt("Progress", progress);
        ;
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

        if (data.contains("OutputInventory", Tag.TAG_COMPOUND)) {
            this.outputInventory.deserializeNBT(registries, data.getCompound("OutputInventory"));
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
        return Component.translatable("block.cobblemon_farmers.craft_station");
    }

}
