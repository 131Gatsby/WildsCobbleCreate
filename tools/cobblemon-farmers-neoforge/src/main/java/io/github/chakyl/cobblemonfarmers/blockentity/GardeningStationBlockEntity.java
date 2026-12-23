package io.github.chakyl.cobblemonfarmers.blockentity;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.block.GardeningStationBlock;
import io.github.chakyl.cobblemonfarmers.block.MysteryMineBlock;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import io.github.chakyl.cobblemonfarmers.screen.GardeningStationMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

import static io.github.chakyl.cobblemonfarmers.utils.GeneralUtils.getBetween;
import static io.github.chakyl.cobblemonfarmers.utils.PokeUtils.getItemFormPokemon;
import static io.github.chakyl.cobblemonfarmers.utils.PokeUtils.insertIntoFacingOrPopOut;

public class GardeningStationBlockEntity extends StationBaseBlockEntity implements MenuProvider {
    protected final ContainerData data;
    private int progress = 0;
    private int actionTime;
    private ResourceLocation lastRecipeID;
    private boolean swapPriority = false;
    private static final int MAX_Y_RADIUS = 2;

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
                aoeRadius = 0;
            }
        }
    };

    public GardeningStationBlockEntity(BlockPos pos, BlockState state) {
        super(CobblemonFarmersRegistery.BlockEntityRegistry.GARDENING_STATION.get(), pos, state);
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> getDataSendableTime(GardeningStationBlockEntity.this.progress);
                    case 1 -> getDataSendableTime(GardeningStationBlockEntity.this.actionTime);
                    case 2 -> Mth.floor(GardeningStationBlockEntity.this.speedModifier * 100);
                    case 3 -> Mth.floor(GardeningStationBlockEntity.this.bonusSpeed * 100);
                    case 4 -> GardeningStationBlockEntity.this.aoeRadius;
                    case 5 -> GardeningStationBlockEntity.this.swapPriority ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> GardeningStationBlockEntity.this.progress = pValue;
                    case 1 -> GardeningStationBlockEntity.this.actionTime = pValue;
                    case 2 -> GardeningStationBlockEntity.this.speedModifier = (double) pValue / 100;
                    case 3 -> GardeningStationBlockEntity.this.bonusSpeed = (double) pValue / 100;
                    case 4 -> GardeningStationBlockEntity.this.aoeRadius = pValue;
                    case 5 -> GardeningStationBlockEntity.this.swapPriority = pValue == 1;
                }

            }

            @Override
            public int getCount() {
                return 6;
            }
        };
    }

    public boolean getPrioritySwapped() {
        return this.swapPriority;
    }

    public void setPrioritySwapped() {
        this.swapPriority = !this.swapPriority;

    }

    @Override
    public ItemStack getPokemonItem() {
        return this.pokemonInventory.getStackInSlot(0);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        super.tick(level, pos, state);
        if (!level.isClientSide() && hasWorker()) {
            if ((this.getBoostedSpeedModifier() == 0.0 || this.aoeRadius == 0) && getActionType() != null) {
                ElementalType type = getActionType();
                this.fetchSpeedModifier(getScalingStat(type));
                this.fetchAoeRadius();
            }
            ItemStack pokemonItem = getPokemonItem();
            if (pokemonItem == null || pokemonItem.isEmpty()) return;
            ElementalType actionType = getActionType();
            if (actionType != null) {
                ++progress;
                actionTime = getActionTime(actionType);
                int resolvedProgress = getActionProgress(actionType);
                if (resolvedProgress >= actionTime) {
                    Pokemon pokemon = getItemFormPokemon(pokemonItem, this.level);
                    runAction(actionType, pokemon);
                    progress = 0;
                    this.bonusSpeed = 0;
                    this.bonusMult = 0;
                }
            } else if (progress > 0) {
                --progress;
            }
        }
    }


    

    

    private void harvestFromRanchingStation(int radius, boolean fairy) {
        BlockPos centerPos = this.getBlockPos();
        for (BlockPos pos : getBetween(centerPos, radius, MAX_Y_RADIUS)) {
            BlockEntity entity = this.level.getBlockEntity(pos);
            if (entity instanceof RanchingStationBlockEntity ranchingStationBlockEntity) {
                if (!ranchingStationBlockEntity.hasWorker() || ranchingStationBlockEntity.isHungry(this.level))
                    continue;
                if (fairy) {
                    if (ranchingStationBlockEntity.getRanchingPower() > 1 && ranchingStationBlockEntity.canMagicShearToday(this.level) && ranchingStationBlockEntity.hasMagicShearDrops()) {
                        if (ranchingStationBlockEntity.magicShear(this.level, null, centerPos, this.getBlockState().getValue(GardeningStationBlock.FACING))) {
                            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_FAIRY, SoundSource.BLOCKS, 1.0F, 0.9F);
                            return;
                        }
                    }
                } else {
                    if (ranchingStationBlockEntity.canForageToday(this.level) && ranchingStationBlockEntity.hasForageRecipe()) {
                        if (ranchingStationBlockEntity.harvestForage(this.level, centerPos, this.getBlockState().getValue(GardeningStationBlock.FACING))) {
                            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_NORMAL, SoundSource.BLOCKS, 1.0F, 0.9F);
                            return;
                        }
                    }
                    if (ranchingStationBlockEntity.getRanchingPower() >= 1 && ranchingStationBlockEntity.canMilkToday(this.level) && ranchingStationBlockEntity.hasMilkingRecipe()) {
                        if (ranchingStationBlockEntity.milkPokemon(this.level, null, centerPos, this.getBlockState().getValue(GardeningStationBlock.FACING))) {
                            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_NORMAL, SoundSource.BLOCKS, 1.0F, 0.9F);
                            return;
                        }
                    }
                }
            }
        }
    }

    private void harvestNearbyBerries(int radius) {
        BlockPos centerPos = this.getBlockPos();
        boolean ateBerry = this.level.getRandom().nextDouble() < 1 - (radius * 0.1);
        for (BlockPos pos : getBetween(centerPos, radius, MAX_Y_RADIUS)) {
            if (this.level.getBlockEntity(pos) instanceof BerryBlockEntity berryBlockEntity) {
                BlockState berryState = this.level.getBlockState(pos);
                // Cobblemon declares its own private "age" property. On 1.21 block states look properties up by
                // identity, so BlockStateProperties.AGE_5 never matches: fetch the block's own property by name.
                if (berryState.getBlock() instanceof BerryBlock && berryState.getBlock().getStateDefinition().getProperty("age") instanceof net.minecraft.world.level.block.state.properties.IntegerProperty ageProperty) {
                    if (berryState.getValue(ageProperty) == BerryBlock.FRUIT_AGE) {
                        if (!ateBerry) {
                            List<ItemStack> mergedStacks = berryBlockEntity.berryAndGrowthPoint$common().stream()
                                    .collect(Collectors.groupingBy(
                                            pair -> pair.getFirst().item(),
                                            Collectors.summingInt(pair -> 1)
                                    ))
                                    .entrySet().stream()
                                    .map(entry -> new ItemStack(entry.getKey(), entry.getValue()))
                                    .collect(Collectors.toList());
                            for (ItemStack itemStack : mergedStacks) {
                                insertIntoFacingOrPopOut(level, this.getBlockPos(), this.getBlockState().getValue(MysteryMineBlock.FACING), itemStack);
                            }
                            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_FLYING, SoundSource.BLOCKS, 0.4F, 0.9F);
                        } else {
                            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.BERRY_EAT, SoundSource.BLOCKS, 0.4F, 1.0F);
                        }
                        level.setBlock(pos, berryState.setValue(ageProperty, BerryBlock.MATURE_AGE), 2);
                        return;
                    }
                }

            }
        }
    }

    /** Water type: keeps farmland in range fully hydrated (replaces the Growth Edition dependency of the original). */
    private void moistenNearbyFarmland(int radius) {
        boolean watered = false;
        for (BlockPos pos : getBetween(this.getBlockPos(), radius, MAX_Y_RADIUS)) {
            BlockState state = this.level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.FarmBlock
                    && state.getValue(net.minecraft.world.level.block.FarmBlock.MOISTURE) < 7) {
                this.level.setBlock(pos.immutable(), state.setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                watered = true;
            }
        }
        if (watered) {
            this.level.playSound(null, this.getBlockPos(), net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.5F, 1.2F);
            if (this.level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, this.getBlockPos().getX() + 0.5, this.getBlockPos().getY() + 1.0, this.getBlockPos().getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.1);
            }
        }
    }

    /** Grass type: bonemeals up to (radius) unripe crops in range (replaces the Growth Edition dependency of the original). */
    private void growNearbyCrops(int radius) {
        int budget = Math.max(1, radius);
        ServerLevel serverLevel = (ServerLevel) this.level;
        for (BlockPos pos : getBetween(this.getBlockPos(), radius, MAX_Y_RADIUS)) {
            if (budget <= 0) break;
            BlockState state = serverLevel.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop && !crop.isMaxAge(state)) {
                crop.growCrops(serverLevel, pos.immutable(), state);
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.25, 0.25, 0.25, 0.0);
                budget--;
            }
        }
        this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_GRASS, SoundSource.BLOCKS, 0.4F, 1.0F);
    }

    private void generateExp(int radius) {
        List<PokemonEntity> nearbyMons = level.getEntitiesOfClass(PokemonEntity.class, new AABB(this.getBlockPos()).inflate((double) radius / 2));

        for (PokemonEntity pokemon : nearbyMons) {
            if (!pokemon.isBattling() && !pokemon.isDeadOrDying() && pokemon.getPokemon().isWild()) {
                pokemon.kill();
            }
        }
        for (int i = 0; i < (radius / 2); i++) {
            insertIntoFacingOrPopOut(level, this.getBlockPos(), this.getBlockState().getValue(GardeningStationBlock.FACING), radius >= 5 ? CobblemonItems.EXPERIENCE_CANDY_S.getDefaultInstance() : CobblemonItems.EXPERIENCE_CANDY_XS.getDefaultInstance());
        }

    }

    private void runAction(ElementalType actionType, Pokemon pokemon) {
        ElementalTypes types = ElementalTypes.INSTANCE;
        int radius = this.getAoeRadius();
        // The grass (grow crops) and water (moisten farmland) actions need the optional 1.20.1-only
        // "Sturdy Farmland - Growth Edition" mod in the original; it has no 1.21.1 build, so they stay disabled here too.
        if (actionType.equals(types.getWATER())) {
            moistenNearbyFarmland(radius);
        } else if (actionType.equals(types.getGRASS())) {
            growNearbyCrops(radius);
        } else if (actionType.equals(types.getFLYING())) {
            harvestNearbyBerries(radius);
        } else if (actionType.equals(types.getNORMAL())) {
            harvestFromRanchingStation(radius, false);
        } else if (actionType.equals(types.getFAIRY())) {
            harvestFromRanchingStation(radius, true);
        } else if (actionType.equals(types.getDARK())) {
            generateExp(radius * 4);
            this.level.playSound(null, this.getBlockPos(), CobblemonSounds.IMPACT_DARK, SoundSource.BLOCKS, 0.5F, 0.9F);
        }
    }


    public ElementalType getActionType() {
        boolean hasSecondary = this.secondaryType != null && getScalingStat(this.secondaryType) != null;
        if (this.swapPriority && hasSecondary) return secondaryType;
        if (getScalingStat(this.primaryType) != null) return this.primaryType;
        if (hasSecondary) return this.secondaryType;
        return null;
    }


    private int getActionTime(ElementalType type) {
        ElementalTypes types = ElementalTypes.INSTANCE;
        if (type.equals(types.getGRASS())) return 2400;
        if (type.equals(types.getWATER())) return 600;
        if (type.equals(types.getNORMAL())) return 300;
        if (type.equals(types.getFAIRY())) return 800;
        if (type.equals(types.getFLYING())) return 200;
        if (type.equals(types.getDARK())) return 20000;
        return -1;
    }

    public Stats getScalingStat(ElementalType type) {
        if (type == null) return null;
        ElementalTypes types = ElementalTypes.INSTANCE;
        if (type.equals(types.getGRASS())) return Stats.SPEED;
        if (type.equals(types.getWATER())) return Stats.SPECIAL_ATTACK;
        if (type.equals(types.getNORMAL())) return Stats.SPEED;
        if (type.equals(types.getFAIRY())) return Stats.SPECIAL_ATTACK;
        if (type.equals(types.getFLYING())) return Stats.SPECIAL_DEFENCE;
        if (type.equals(types.getDARK())) return Stats.HP;
        return null;
    }

    @Override
    public void fetchAoeRadius(Stats scalingStat) {
        this.fetchAoeRadius();
    }

    public void fetchAoeRadius() {
        ItemStack pokemonItem = getPokemonItem();
        if (pokemonItem == null || pokemonItem.isEmpty()) {
            this.aoeRadius = 0;
        } else {
            Pokemon pokemon = getItemFormPokemon(pokemonItem, this.level);
            if (getActionType() == null) {
                this.aoeRadius = 0;
            } else {
                this.aoeRadius = Mth.clamp(pokemon.getLevel() / 10, 1, 10);
            }
        }
    }

    private int getActionProgress(ElementalType type) {
        return Mth.floor(progress * getBoostedSpeedModifier());
    }

    @Override
    public boolean hasWorker() {
        return !this.pokemonInventory.getStackInSlot(0).isEmpty() && this.primaryType != null;
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        return null;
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
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new GardeningStationMenu(pContainerId, pPlayerInventory, this, this.data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        if (owner != null) data.putUUID("Owner", owner);
        data.put("PokemonInventory", this.pokemonInventory.serializeNBT(registries));
        data.putString("PrimaryType", this.primaryType != null ? this.primaryType.getName() : "");
        data.putString("SecondaryType", this.secondaryType != null ? this.secondaryType.getName() : "");
        data.putInt("ActionTime", actionTime);
        data.putInt("AoeRadius", this.aoeRadius);
        data.putInt("Progress", progress);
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
        if (data.contains("PokemonInventory", Tag.TAG_COMPOUND)) {
            CompoundTag newInvTag = data.getCompound("PokemonInventory");
            if (!this.pokemonInventory.serializeNBT(registries).equals(newInvTag)) {
                this.pokemonInventory.deserializeNBT(registries, newInvTag);
                this.initializeWorker();
            }
        }
        primaryType = ElementalTypes.INSTANCE.get(data.getString("PrimaryType"));
        secondaryType = ElementalTypes.INSTANCE.get(data.getString("SecondaryType"));
        actionTime = data.getInt("ActionTime");
        aoeRadius = data.getInt("AoeRadius");
        progress = data.getInt("Progress");
        bonusSpeed = data.getDouble("BonusSpeed");
        swapPriority = data.getBoolean("SwapPriority");
        publicContract = data.getBoolean("PublicContract");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.cobblemon_farmers.gardening_station");
    }

}
