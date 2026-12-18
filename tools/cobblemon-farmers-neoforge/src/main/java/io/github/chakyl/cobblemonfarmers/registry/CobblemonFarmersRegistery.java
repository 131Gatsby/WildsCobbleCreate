package io.github.chakyl.cobblemonfarmers.registry;

import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.google.common.base.Suppliers;
import io.github.chakyl.cobblemonfarmers.CobblemonFarmers;
import io.github.chakyl.cobblemonfarmers.block.*;
import io.github.chakyl.cobblemonfarmers.blockentity.*;
import io.github.chakyl.cobblemonfarmers.items.PublicContractItem;
import io.github.chakyl.cobblemonfarmers.items.WorkerPermitItem;
import io.github.chakyl.cobblemonfarmers.items.WorkerTypeItem;
import io.github.chakyl.cobblemonfarmers.recipe.*;
import io.github.chakyl.cobblemonfarmers.screen.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public final class CobblemonFarmersRegistery {

    private static final String MODID = CobblemonFarmers.MODID;

    private static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
    private static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, MODID);
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, MODID);

    public static void register(IEventBus bus) {
        BlockRegistry.register(bus);
        BlockEntityRegistry.register(bus);
        ItemRegistry.register(bus);
        MenuRegistry.register(bus);
        RecipeRegistry.register(bus);
        AttributeRegistry.register(bus);
        CreativeTabReg.register(bus);
    }

    public static final class BlockRegistry {

        private static void register(IEventBus bus) {
            BLOCKS.register(bus);
        }

        public static final DeferredHolder<Block, Block> CRAFT_STATION = registerWithItem("craft_station", () ->
                new CraftStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.COPPER).noOcclusion().strength(1.5F, 6.0F)));
        public static final DeferredHolder<Block, Block> GARDENING_STATION = registerWithItem("gardening_station", () ->
                new GardeningStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).noOcclusion().strength(1.5F, 6.0F)));
        public static final DeferredHolder<Block, Block> MYSTERY_MINE = registerWithItem("mystery_mine", () ->
                new MysteryMineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).noOcclusion().strength(1.5F, 6.0F)));
        public static final DeferredHolder<Block, Block> RANCHING_STATION = registerWithItem("ranching_station", () ->
                new RanchingStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).noOcclusion().strength(1.5F, 6.0F)));
        public static final DeferredHolder<Block, Block> CRYSTAL_BALL = registerWithItem("crystal_ball", () ->
                new CrystalBallBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).noOcclusion().strength(1.5F, 6.0F)));
        public static final DeferredHolder<Block, Block> ENERGY_PYLON = registerWithItem("energy_pylon", () ->
                new EnergyPylonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.COPPER).noOcclusion().strength(1.5F, 6.0F)));

        private static DeferredHolder<Block, Block> registerWithItem(final String name, final Supplier<Block> supplier) {
            return registerWithItem(name, supplier, ItemRegistry::registerBlockItem);
        }

        private static DeferredHolder<Block, Block> registerWithItem(final String name, final Supplier<Block> blockSupplier, final Function<DeferredHolder<Block, Block>, DeferredHolder<Item, Item>> itemSupplier) {
            final DeferredHolder<Block, Block> block = BLOCKS.register(name, blockSupplier);
            final DeferredHolder<Item, Item> item = itemSupplier.apply(block);
            return block;
        }

        private static boolean never(BlockState blockState, BlockGetter blockGetter, BlockPos blockPos) {
            return false;
        }
    }

    public static final class BlockEntityRegistry {
        private static void register(IEventBus bus) {
            BLOCK_ENTITY_TYPES.register(bus);
        }

        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CraftStationBlockEntity>> CRAFT_STATION = BLOCK_ENTITY_TYPES.register("craft_station",
                () -> BlockEntityType.Builder.of(CraftStationBlockEntity::new, BlockRegistry.CRAFT_STATION.get()).build(null));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GardeningStationBlockEntity>> GARDENING_STATION = BLOCK_ENTITY_TYPES.register("gardening_station",
                () -> BlockEntityType.Builder.of(GardeningStationBlockEntity::new, BlockRegistry.GARDENING_STATION.get()).build(null));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MysteryMineBlockEntity>> MYSTERY_MINE = BLOCK_ENTITY_TYPES.register("mystery_mine",
                () -> BlockEntityType.Builder.of(MysteryMineBlockEntity::new, BlockRegistry.MYSTERY_MINE.get()).build(null));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RanchingStationBlockEntity>> RANCHING_STATION = BLOCK_ENTITY_TYPES.register("ranching_station",
                () -> BlockEntityType.Builder.of(RanchingStationBlockEntity::new, BlockRegistry.RANCHING_STATION.get()).build(null));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalBallBlockEntity>> CRYSTAL_BALL = BLOCK_ENTITY_TYPES.register("crystal_ball",
                () -> BlockEntityType.Builder.of(CrystalBallBlockEntity::new, BlockRegistry.CRYSTAL_BALL.get()).build(null));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyPylonBlockEntity>> ENERGY_PYLON = BLOCK_ENTITY_TYPES.register("energy_pylon",
                () -> BlockEntityType.Builder.of(EnergyPylonBlockEntity::new, BlockRegistry.ENERGY_PYLON.get()).build(null));
    }


    public static final class ItemRegistry {

        private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();

        private static void register(IEventBus bus) {
            ITEMS.register(bus);
        }

        public static final DeferredHolder<Item, Item> RETRIEVE_WORKER = register("retrieve_worker", () -> new Item(new Item.Properties().stacksTo(1)));

        public static final DeferredHolder<Item, Item> NORMAL_TYPE_WORKER = register("normal_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getNORMAL()));
        public static final DeferredHolder<Item, Item> FIRE_TYPE_WORKER = register("fire_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getFIRE()));
        public static final DeferredHolder<Item, Item> WATER_TYPE_WORKER = register("water_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getWATER()));
        public static final DeferredHolder<Item, Item> GRASS_TYPE_WORKER = register("grass_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getGRASS()));
        public static final DeferredHolder<Item, Item> FLYING_TYPE_WORKER = register("flying_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getFLYING()));
        public static final DeferredHolder<Item, Item> FIGHTING_TYPE_WORKER = register("fighting_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getFIGHTING()));
        public static final DeferredHolder<Item, Item> POISON_TYPE_WORKER = register("poison_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getPOISON()));
        public static final DeferredHolder<Item, Item> ELECTRIC_TYPE_WORKER = register("electric_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getELECTRIC()));
        public static final DeferredHolder<Item, Item> GROUND_TYPE_WORKER = register("ground_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getGROUND()));
        public static final DeferredHolder<Item, Item> ROCK_TYPE_WORKER = register("rock_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getROCK()));
        public static final DeferredHolder<Item, Item> PSYCHIC_TYPE_WORKER = register("psychic_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getPSYCHIC()));
        public static final DeferredHolder<Item, Item> ICE_TYPE_WORKER = register("ice_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getICE()));
        public static final DeferredHolder<Item, Item> BUG_TYPE_WORKER = register("bug_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getBUG()));
        public static final DeferredHolder<Item, Item> GHOST_TYPE_WORKER = register("ghost_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getGHOST()));
        public static final DeferredHolder<Item, Item> STEEL_TYPE_WORKER = register("steel_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getSTEEL()));
        public static final DeferredHolder<Item, Item> DRAGON_TYPE_WORKER = register("dragon_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getDRAGON()));
        public static final DeferredHolder<Item, Item> DARK_TYPE_WORKER = register("dark_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getDARK()));
        public static final DeferredHolder<Item, Item> FAIRY_TYPE_WORKER = register("fairy_type_worker", () -> new WorkerTypeItem(new Item.Properties().stacksTo(64), ElementalTypes.INSTANCE.getFAIRY()));

        public static final DeferredHolder<Item, Item> PUBLIC_CONTRACT = register("public_contract", () -> new PublicContractItem(new Item.Properties().stacksTo(64)));
        public static final DeferredHolder<Item, Item> WORKER_PERMIT = register("worker_permit", () -> new WorkerPermitItem(new Item.Properties().stacksTo(64)));
       
        public static final DeferredHolder<Item, Item> UNCHARGED_BATTERY = register("uncharged_battery", () -> new Item(new Item.Properties().stacksTo(64)));
        public static final DeferredHolder<Item, Item> BOOSTER_BATTERY = register("booster_battery", () -> new Item(new Item.Properties().stacksTo(64)));
        public static final DeferredHolder<Item, Item> SPECTRAL_BATTERY = register("spectral_battery", () -> new Item(new Item.Properties().stacksTo(64)));
        public static final DeferredHolder<Item, Item> ENDLESS_BATTERY = register("endless_battery", () -> new Item(new Item.Properties().stacksTo(64)));

        /**
         * Creates a registry object for a block item and adds it to the mod creative tab
         *
         * @param block the block
         * @return the registry object
         */
        private static DeferredHolder<Item, Item> registerBlockItem(final DeferredHolder<Block, Block> block) {
            return register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }

        /**
         * Creates a registry object for the given item and adds it to the mod creative tab
         *
         * @param name     the registry name
         * @param supplier the item supplier
         * @return the item registry object
         */
        private static DeferredHolder<Item, Item> register(final String name, final Supplier<Item> supplier) {
            final DeferredHolder<Item, Item> item = ITEMS.register(name, supplier);
            if (!name.equals("retrieve_worker"))
                ALL_ITEMS.add(item);
            return item;
        }
    }

    public static final class MenuRegistry {

        private static void register(IEventBus bus) {
            MENU_TYPES.register(bus);
        }

        public static final DeferredHolder<MenuType<?>, MenuType<CraftStationMenu>> CRAFT_STATION = MENU_TYPES.register("craft_station", () ->
                IMenuTypeExtension.create(CraftStationMenu::new)
        );
        public static final DeferredHolder<MenuType<?>, MenuType<GardeningStationMenu>> GARDENING_STATION = MENU_TYPES.register("gardening_station", () ->
                IMenuTypeExtension.create(GardeningStationMenu::new)
        );
        public static final DeferredHolder<MenuType<?>, MenuType<MysteryMineMenu>> MYSTERY_MINE = MENU_TYPES.register("mystery_mine", () ->
                IMenuTypeExtension.create(MysteryMineMenu::new)
        );
        public static final DeferredHolder<MenuType<?>, MenuType<RanchingStationMenu>> RANCHING_STATION = MENU_TYPES.register("ranching_station", () ->
                IMenuTypeExtension.create(RanchingStationMenu::new)
        );
        public static final DeferredHolder<MenuType<?>, MenuType<CrystalBallMenu>> CRYSTAL_BALL = MENU_TYPES.register("crystal_ball", () ->
                IMenuTypeExtension.create(CrystalBallMenu::new)
        );
        public static final DeferredHolder<MenuType<?>, MenuType<EnergyPylonMenu>> ENERGY_PYLON = MENU_TYPES.register("energy_pylon", () ->
                IMenuTypeExtension.create(EnergyPylonMenu::new)
        );
    }

    public static final class RecipeRegistry {

        private static void register(IEventBus bus) {
            RECIPE_TYPES.register(bus);
            RECIPE_SERIALIZERS.register(bus);
        }

        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CraftStationRecipe>> CRAFT_STATION_SERIALIZER = RECIPE_SERIALIZERS.register("craft_station", CraftStationRecipe.Serializer::new);
        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MysteryMineRecipe>> MYSTERY_MINE_SERIALIZER = RECIPE_SERIALIZERS.register("mystery_mine", MysteryMineRecipe.Serializer::new);
        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrystalBallRecipe>> CRYSTAL_BALL_SERIALIZER = RECIPE_SERIALIZERS.register("crystal_ball", CrystalBallRecipe.Serializer::new);
        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EnergyPylonRecipe>> ENERGY_PYLON_SERIALIZER = RECIPE_SERIALIZERS.register("energy_pylon", EnergyPylonRecipe.Serializer::new);
        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RanchingStationForageRecipe>> RANCHING_STATION_FORAGE_SERIALIZER = RECIPE_SERIALIZERS.register("ranching_station/forage", RanchingStationForageRecipe.Serializer::new);
        public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RanchingStationMilkingRecipe>> RANCHING_STATION_MILK_SERIALIZER = RECIPE_SERIALIZERS.register("ranching_station/milk", RanchingStationMilkingRecipe.Serializer::new);

        public static final DeferredHolder<RecipeType<?>, RecipeType<CraftStationRecipe>> CRAFT_STATION = RECIPE_TYPES.register("craft_station", () -> CraftStationRecipe.Type.INSTANCE);
        public static final DeferredHolder<RecipeType<?>, RecipeType<MysteryMineRecipe>> MYSTERY_MINE = RECIPE_TYPES.register("mystery_mine", () -> MysteryMineRecipe.Type.INSTANCE);
        public static final DeferredHolder<RecipeType<?>, RecipeType<CrystalBallRecipe>> CRYSTAL_BALL = RECIPE_TYPES.register("crystal_ball", () -> CrystalBallRecipe.Type.INSTANCE);
        public static final DeferredHolder<RecipeType<?>, RecipeType<EnergyPylonRecipe>> ENERGY_PYLON = RECIPE_TYPES.register("energy_pylon", () -> EnergyPylonRecipe.Type.INSTANCE);
        public static final DeferredHolder<RecipeType<?>, RecipeType<RanchingStationForageRecipe>> RANCHING_STATION_FORAGE = RECIPE_TYPES.register("ranching_station/forage", () -> RanchingStationForageRecipe.Type.INSTANCE);
        public static final DeferredHolder<RecipeType<?>, RecipeType<RanchingStationMilkingRecipe>> RANCHING_STATION_MILK = RECIPE_TYPES.register("ranching_station/milk", () -> RanchingStationMilkingRecipe.Type.INSTANCE);
    }

    public static final class AttributeRegistry {

        private static void register(IEventBus bus) {
            ATTRIBUTES.register(bus);
        }

        public static final DeferredHolder<Attribute, Attribute> WORKERS_ASSIGNED = ATTRIBUTES.register("workers_assigned", () -> new RangedAttribute("attribute.cobblemon_farmers.workers_assigned", 0, 0, 1024).setSyncable(true));
        public static final DeferredHolder<Attribute, Attribute> WORKER_CAP = ATTRIBUTES.register("worker_cap", () -> new RangedAttribute("attribute.cobblemon_farmers.worker_cap", 5, 0, 1024).setSyncable(true));
        public static final DeferredHolder<Attribute, Attribute> WORKER_PERMITS = ATTRIBUTES.register("worker_permits", () -> new RangedAttribute("attribute.cobblemon_farmers.worker_permits", 0, 0, 1024 - 5).setSyncable(true));
        public static final DeferredHolder<Attribute, Attribute> PUBLIC_CONTRACTS = ATTRIBUTES.register("public_contracts", () -> new RangedAttribute("attribute.cobblemon_farmers.public_contracts", 0, 0, 1024).setSyncable(true));
    }

    public static final class CreativeTabReg {

        private static void register(IEventBus bus) {
            CREATIVE_MODE_TABS.register(bus);
        }

        public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_MODE_TABS.register("tab", () ->
                CreativeModeTab.builder()
                        .icon(Suppliers.memoize(() -> new ItemStack(BlockRegistry.CRAFT_STATION.get())))
                        .title(Component.translatable("itemGroup." + CobblemonFarmers.MODID))
                        .withSearchBar()
                        .displayItems((parameters, output) ->
                                output.acceptAll(ItemRegistry.ALL_ITEMS
                                        .stream()
                                        .map(o -> new ItemStack(o.get()))
                                        .toList())
                        )
                        .build()
        );
    }

}