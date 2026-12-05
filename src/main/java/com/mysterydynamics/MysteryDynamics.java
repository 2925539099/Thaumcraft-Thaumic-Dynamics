package com.mysterydynamics;

import com.mysterydynamics.block.ArcaneTurbineBlock;
import com.mysterydynamics.block.ArcaneTurbineBlockEntity;
import com.mysterydynamics.block.GolemPowerBlock;
import com.mysterydynamics.block.GolemPowerBlockEntity;
import com.mysterydynamics.block.GolemPowerFrameBlock;
import com.mysterydynamics.block.InfernalBoilerBlock;
import com.mysterydynamics.block.InfernalBoilerBlockEntity;
import com.mysterydynamics.block.InfernalBoilerCasingBlock;
import com.mysterydynamics.block.InfernalBoilerCasingBlockEntity;
import com.mysterydynamics.block.InfernalBoilerFaceBlock;
import com.mysterydynamics.block.InfernalBoilerShellBlock;
import com.mysterydynamics.block.LargeCentrifugeCasingBlock;
import com.mysterydynamics.block.LargeCentrifugeCasingInfoBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeControllerBlock;
import com.mysterydynamics.block.LargeCentrifugeControllerBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeInputBlock;
import com.mysterydynamics.block.LargeCentrifugeInputBlockEntity;
import com.mysterydynamics.block.LargeCentrifugePortBlock;
import com.mysterydynamics.block.LargeCentrifugePortBlockEntity;
import com.mysterydynamics.block.RedstoneEngineBlock;
import com.mysterydynamics.block.EngineeringConstructBlock;
import com.mysterydynamics.block.EssentiaIntegrationBlockEntity;
import com.mysterydynamics.block.EssentiaIntegrationStationBlock;
import com.mysterydynamics.block.ReinforcedEssentiaTankBlock;
import com.mysterydynamics.block.ReinforcedEssentiaTankBlockEntity;
import com.mysterydynamics.block.StationBlock;
import com.mysterydynamics.block.MatrixHubBlock;
import com.mysterydynamics.item.MatrixHubItem;
import com.mysterydynamics.block.RedstoneEngineBlockEntity;
import com.mysterydynamics.compat.InfernalBoilerConstruct;
import com.mysterydynamics.compat.InfernalBoilerStructure;
import com.mysterydynamics.compat.LargeCentrifugeConstruct;
import com.mysterydynamics.item.HighPressureLauncherItem;
import com.mysterydynamics.item.NeriidsProtectionItem;
import com.mysterydynamics.item.RevealingEngineerGogglesItem;
import com.mysterydynamics.item.ReusableSelfHeatingFoodJarItem;
import com.mysterydynamics.item.TravelerBootsItem;
import com.mysterydynamics.mixin.BlockEntityTypeAccessor;
import com.mysterydynamics.villager.ModVillagers;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.EssentiaCapabilities;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchBookApi;
import thaumcraft.api.research.ResearchRecipePageRegistry;
import thaumcraft.common.registry.TCBlockEntityTypes;
import thaumcraft.common.registry.TCItems;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Thaumcraft: 神秘动力学（Thaumic Dynamics）。
 *
 * <p>8 台傀儡动力系统（应力源）+ 1 个空框架。转速 / 应力来自「傀儡动力设计.txt」。</p>
 */
@Mod(MysteryDynamics.MODID)
public class MysteryDynamics {

    public static final String MODID = "mystery_dynamics";

    static {
        // 结构页必须双端可见，否则服务端加载研究会丢弃 CONSTRUCT 页面。
        ResearchBookApi.addConstructSource(key -> {
            if ("InfernalBoiler".equalsIgnoreCase(key)
                    || "INFERNAL_BOILER".equalsIgnoreCase(key)) {
                return java.util.List.of(InfernalBoilerConstruct.create());
            }
            if ("LargeCentrifuge".equalsIgnoreCase(key)
                    || "LARGE_CENTRIFUGE".equalsIgnoreCase(key)) {
                return java.util.List.of(LargeCentrifugeConstruct.create());
            }
            return java.util.List.of();
        });
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHOCOLATE_AMOUNT =
            DATA_COMPONENTS.registerComponentType("chocolate_amount",
                    builder -> builder.persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT));

    // ---- 8 台傀儡动力系统：id, 转速 RPM, 总应力 SU ----
    public static final DeferredBlock<GolemPowerBlock> STRAW_GOLEM_POWER =
            registerGolem("straw_golem_power", 160.0F, 128.0F);
    public static final DeferredBlock<GolemPowerBlock> WOOD_GOLEM_POWER =
            registerGolem("wood_golem_power", 128.0F, 256.0F);
    public static final DeferredBlock<GolemPowerBlock> FLESH_GOLEM_POWER =
            registerGolem("flesh_golem_power", 160.0F, 384.0F);
    public static final DeferredBlock<GolemPowerBlock> CLAY_GOLEM_POWER =
            registerGolem("clay_golem_power", 128.0F, 512.0F);
    public static final DeferredBlock<GolemPowerBlock> TALLOW_GOLEM_POWER =
            registerGolem("tallow_golem_power", 256.0F, 128.0F);
    public static final DeferredBlock<GolemPowerBlock> STONE_GOLEM_POWER =
            registerGolem("stone_golem_power", 64.0F, 1024.0F);
    public static final DeferredBlock<GolemPowerBlock> IRON_GOLEM_POWER =
            registerGolem("iron_golem_power", 32.0F, 2048.0F);
    public static final DeferredBlock<GolemPowerBlock> MYSTERY_GOLEM_POWER =
            registerGolem("mystery_golem_power", 128.0F, 4096.0F);

    public static final List<DeferredBlock<GolemPowerBlock>> GENERATORS = List.of(
            STRAW_GOLEM_POWER, WOOD_GOLEM_POWER, FLESH_GOLEM_POWER, CLAY_GOLEM_POWER,
            TALLOW_GOLEM_POWER, STONE_GOLEM_POWER, IRON_GOLEM_POWER, MYSTERY_GOLEM_POWER);

    /** 空框架：纯装饰。 */
    public static final DeferredBlock<GolemPowerFrameBlock> GOLEM_POWER_FRAME = BLOCKS.register(
            "golem_power_frame", () -> new GolemPowerFrameBlock(deviceProperties()));

    /** 红石发动机：红石信号 1~15 → 32~256 RPM、128~8192 SU。 */
    public static final DeferredBlock<RedstoneEngineBlock> REDSTONE_ENGINE = BLOCKS.register(
            "redstone_engine", () -> new RedstoneEngineBlock(redstoneEngineProperties()));

    /** 炼狱锅炉 3×3×3 主体，继承 Create 流体储罐。 */
    public static final DeferredBlock<InfernalBoilerBlock> INFERNAL_BOILER = BLOCKS.register(
            "infernal_boiler", () -> new InfernalBoilerBlock(infernalBoilerProperties()));

    // ---- 矩阵枢纽：复用神秘时代符文矩阵方块实体 ----
    public static final DeferredBlock<MatrixHubBlock> MATRIX_HUB = BLOCKS.register(
            "matrix_hub",
            () -> new MatrixHubBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion(), false));

    public static final DeferredBlock<MatrixHubBlock> MATRIX_HUB_REVERSED = BLOCKS.register(
            "matrix_hub_reversed",
            () -> new MatrixHubBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion(), true));

    /** 炼狱锅炉正面观察窗；超频时显示超级燃烧层。 */
    public static final DeferredBlock<InfernalBoilerFaceBlock> INFERNAL_BOILER_FACE = BLOCKS.register(
            "infernal_boiler_face", () -> new InfernalBoilerFaceBlock(infernalBoilerFaceProperties()));

    /** 成型后底座填充块；不渲染，由 shell 整体模型覆盖。 */
    public static final DeferredBlock<InfernalBoilerCasingBlock> INFERNAL_BOILER_CASING = BLOCKS.register(
            "infernal_boiler_casing", () -> new InfernalBoilerCasingBlock(infernalBoilerCasingProperties()));

    /** 整栋锅炉模型（4×4×5）的承载方块。 */
    public static final DeferredBlock<InfernalBoilerShellBlock> INFERNAL_BOILER_SHELL = BLOCKS.register(
            "infernal_boiler_shell", () -> new InfernalBoilerShellBlock(infernalBoilerShellProperties()));

    /** 大型奥法离心机：3×3×3 中间层中心控制器。 */
    public static final DeferredBlock<LargeCentrifugeControllerBlock> LARGE_CENTRIFUGE_CONTROLLER =
            BLOCKS.register("large_centrifuge_controller",
                    () -> new LargeCentrifugeControllerBlock(largeCentrifugeProperties()));

    /** 大型奥法离心机不可见填充块。 */
    public static final DeferredBlock<LargeCentrifugeCasingBlock> LARGE_CENTRIFUGE_CASING =
            BLOCKS.register("large_centrifuge_casing",
                    () -> new LargeCentrifugeCasingBlock(largeCentrifugeProperties()));

    /** 大型奥法离心机顶部应力输入口。 */
    public static final DeferredBlock<LargeCentrifugeInputBlock> LARGE_CENTRIFUGE_INPUT =
            BLOCKS.register("large_centrifuge_input",
                    () -> new LargeCentrifugeInputBlock(largeCentrifugeProperties()));

    /** 大型奥法离心机西面源质输入端口。 */
    public static final DeferredBlock<LargeCentrifugePortBlock> LARGE_CENTRIFUGE_INPUT_PORT =
            BLOCKS.register("large_centrifuge_input_port",
                    () -> new LargeCentrifugePortBlock(largeCentrifugeProperties(), true));

    /** 大型奥法离心机东面源质输出端口。 */
    public static final DeferredBlock<LargeCentrifugePortBlock> LARGE_CENTRIFUGE_OUTPUT_PORT =
            BLOCKS.register("large_centrifuge_output_port",
                    () -> new LargeCentrifugePortBlock(largeCentrifugeProperties(), false));

    /** 奥法涡轮机：两格高，一次放置成型。 */
    public static final DeferredBlock<ArcaneTurbineBlock> ARCANE_TURBINE =
            BLOCKS.register("arcane_turbine",
                    () -> new ArcaneTurbineBlock(arcaneTurbineProperties()));

    /** 器械制作台 / 机械师工作站。 */
    public static final DeferredBlock<Block> MECHANIST_WORKSTATION =
            BLOCKS.register("mechanist_workstation",
                    () -> new StationBlock(mechanistStationProperties()));

    /** 轻量化炼金作坊 / 小型炼金台。 */
    public static final DeferredBlock<Block> ALCHEMY_WORKSHOP =
            BLOCKS.register("alchemy_workshop",
                    () -> new StationBlock(arcaneStationProperties()));

    /** 神秘使工作站。 */
    public static final DeferredBlock<Block> THAUMATURGE_WORKSTATION =
            BLOCKS.register("thaumaturge_workstation",
                    () -> new StationBlock(arcaneStationProperties()));

    /** 工程构材：装饰性工程建筑材料，也可作为集成存储站控制器。 */
    public static final DeferredBlock<EngineeringConstructBlock> ENGINEERING_CONSTRUCT =
            BLOCKS.register("engineering_construct",
                    () -> new EngineeringConstructBlock(engineeringProperties()));

    /** 仅用于加载 3×3×3 集成存储模型，不放置、不显示在创造模式。 */
    public static final DeferredBlock<EssentiaIntegrationStationBlock> ESSENTIA_INTEGRATION_STATION =
            BLOCKS.register("essentia_integration_station",
                    () -> new EssentiaIntegrationStationBlock(BlockBehaviour.Properties.of()
                            .noOcclusion()
                            .noLootTable()
                            .requiresCorrectToolForDrops()
                            .strength(4.0F, 20.0F)));

    /** 加固源质储罐：可接受源质管道输入的容器方块。 */
    public static final DeferredBlock<ReinforcedEssentiaTankBlock> REINFORCED_ESSENTIA_TANK =
            BLOCKS.register("reinforced_essentia_tank",
                    () -> new ReinforcedEssentiaTankBlock(tankProperties()));

    // ---- 物品 ----
    public static final DeferredItem<BlockItem> STRAW_ITEM = ITEMS.registerSimpleBlockItem(STRAW_GOLEM_POWER);
    public static final DeferredItem<BlockItem> WOOD_ITEM = ITEMS.registerSimpleBlockItem(WOOD_GOLEM_POWER);
    public static final DeferredItem<BlockItem> FLESH_ITEM = ITEMS.registerSimpleBlockItem(FLESH_GOLEM_POWER);
    public static final DeferredItem<BlockItem> CLAY_ITEM = ITEMS.registerSimpleBlockItem(CLAY_GOLEM_POWER);
    public static final DeferredItem<BlockItem> TALLOW_ITEM = ITEMS.registerSimpleBlockItem(TALLOW_GOLEM_POWER);
    public static final DeferredItem<BlockItem> STONE_ITEM = ITEMS.registerSimpleBlockItem(STONE_GOLEM_POWER);
    public static final DeferredItem<BlockItem> IRON_ITEM = ITEMS.registerSimpleBlockItem(IRON_GOLEM_POWER);
    public static final DeferredItem<BlockItem> MYSTERY_ITEM = ITEMS.registerSimpleBlockItem(MYSTERY_GOLEM_POWER);
    public static final DeferredItem<BlockItem> FRAME_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_POWER_FRAME);
    public static final DeferredItem<BlockItem> REDSTONE_ENGINE_ITEM = ITEMS.registerSimpleBlockItem(REDSTONE_ENGINE);
    public static final DeferredItem<BlockItem> INFERNAL_BOILER_ITEM = ITEMS.registerSimpleBlockItem(INFERNAL_BOILER);
    public static final DeferredItem<BlockItem> INFERNAL_BOILER_FACE_ITEM = ITEMS.registerSimpleBlockItem(INFERNAL_BOILER_FACE);
    public static final DeferredItem<MatrixHubItem> MATRIX_HUB_ITEM = ITEMS.register(
            "matrix_hub", () -> new MatrixHubItem(MATRIX_HUB.get(), new Item.Properties()));
    public static final DeferredItem<MatrixHubItem> MATRIX_HUB_REVERSED_ITEM = ITEMS.register(
            "matrix_hub_reversed", () -> new MatrixHubItem(MATRIX_HUB_REVERSED.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ARCANE_TURBINE_ITEM = ITEMS.registerSimpleBlockItem(ARCANE_TURBINE);
    public static final DeferredItem<BlockItem> MECHANIST_WORKSTATION_ITEM =
            ITEMS.registerSimpleBlockItem(MECHANIST_WORKSTATION);
    public static final DeferredItem<BlockItem> ALCHEMY_WORKSHOP_ITEM =
            ITEMS.registerSimpleBlockItem(ALCHEMY_WORKSHOP);
    public static final DeferredItem<BlockItem> THAUMATURGE_WORKSTATION_ITEM =
            ITEMS.registerSimpleBlockItem(THAUMATURGE_WORKSTATION);
    public static final DeferredItem<BlockItem> ENGINEERING_CONSTRUCT_ITEM =
            ITEMS.registerSimpleBlockItem(ENGINEERING_CONSTRUCT);
    public static final DeferredItem<BlockItem> REINFORCED_ESSENTIA_TANK_ITEM =
            ITEMS.registerSimpleBlockItem(REINFORCED_ESSENTIA_TANK);

    // ---- 揭示之工程师护目镜：护甲值继承揭示之护目镜，无耐久 ----
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> REVEALING_ENGINEER_GOGGLES_MATERIAL =
            ARMOR_MATERIALS.register("revealing_engineer_goggles", () -> new ArmorMaterial(
                    java.util.Map.of(
                            ArmorItem.Type.BOOTS, 1,
                            ArmorItem.Type.LEGGINGS, 2,
                            ArmorItem.Type.CHESTPLATE, 3,
                            ArmorItem.Type.HELMET, 1),
                    25,
                    SoundEvents.ARMOR_EQUIP_GOLD,
                    () -> Ingredient.of(Items.SLIME_BALL),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(MODID, "revealing_engineer_goggles"), "", false)),
                    0.0F,
                    0.0F));

    public static final DeferredItem<RevealingEngineerGogglesItem> REVEALING_ENGINEER_GOGGLES =
            ITEMS.register("revealing_engineer_goggles",
                    () -> new RevealingEngineerGogglesItem(
                            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // ---- 涅里伊德之庇：3 点护甲，耐久与神秘头盔一致 ----
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> NERIIDS_PROTECTION_MATERIAL =
            ARMOR_MATERIALS.register("neriids_protection", () -> new ArmorMaterial(
                    java.util.Map.of(
                            ArmorItem.Type.BOOTS, 1,
                            ArmorItem.Type.LEGGINGS, 2,
                            ArmorItem.Type.CHESTPLATE, 3,
                            ArmorItem.Type.HELMET, 3),
                    25,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(TCItems.THAUMIUM_INGOT.get()),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(MODID, "neriids_protection"), "", false)),
                    0.0F,
                    0.0F));

    public static final DeferredItem<NeriidsProtectionItem> NERIIDS_PROTECTION =
            ITEMS.register("neriids_protection",
                    () -> new NeriidsProtectionItem(
                            // 与神秘头盔一致：耐久系数 25 → 头盔 275 点
                            new Item.Properties().stacksTo(1)
                                    .durability(ArmorItem.Type.HELMET.getDurability(25))
                                    .rarity(Rarity.RARE)));

    // ---- 旅行者战靴：神秘要塞甲胄套装第四件，3 护甲、440 耐久 ----
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TRAVELER_BOOTS_MATERIAL =
            ARMOR_MATERIALS.register("traveler_boots", () -> new ArmorMaterial(
                    java.util.Map.of(
                            ArmorItem.Type.BOOTS, 3,
                            ArmorItem.Type.LEGGINGS, 0,
                            ArmorItem.Type.CHESTPLATE, 0,
                            ArmorItem.Type.HELMET, 0),
                    25,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(TCItems.THAUMIUM_INGOT.get()),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(MODID, "traveler_boots"), "", false)),
                    0.0F,
                    0.0F));

    public static final DeferredItem<TravelerBootsItem> TRAVELER_BOOTS =
            ITEMS.register("traveler_boots",
                    () -> new TravelerBootsItem(
                            new Item.Properties().stacksTo(1).durability(440).rarity(Rarity.RARE)));

    // ---- 复用型自加热流食壶：8000 mB 巧克力，自动补充饥饿与饱和度 ----
    public static final DeferredItem<ReusableSelfHeatingFoodJarItem> REUSABLE_SELF_HEATING_FOOD_JAR =
            ITEMS.register("reusable_self_heating_food_jar",
                    () -> new ReusableSelfHeatingFoodJarItem(
                            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // ---- 高压动力发射器：暂用土豆加农炮的全部数据 ----
    public static final DeferredItem<HighPressureLauncherItem> HIGH_PRESSURE_LAUNCHER =
            ITEMS.register("high_pressure_launcher",
                    () -> new HighPressureLauncherItem(
                            new Item.Properties().stacksTo(1).durability(400).rarity(Rarity.UNCOMMON)));

    // ---- 方块实体（8 台设备共用） ----
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemPowerBlockEntity>> GOLEM_POWER_BE =
            BLOCK_ENTITY_TYPES.register("golem_power", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GolemPowerBlockEntity(blockEntityType(), pos, state),
                    GENERATORS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RedstoneEngineBlockEntity>> REDSTONE_ENGINE_BE =
            BLOCK_ENTITY_TYPES.register("redstone_engine", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new RedstoneEngineBlockEntity(redstoneEngineType(), pos, state),
                    REDSTONE_ENGINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfernalBoilerBlockEntity>> INFERNAL_BOILER_BE =
            BLOCK_ENTITY_TYPES.register("infernal_boiler", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new InfernalBoilerBlockEntity(infernalBoilerType(), pos, state),
                    INFERNAL_BOILER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfernalBoilerCasingBlockEntity>> INFERNAL_BOILER_CASING_BE =
            BLOCK_ENTITY_TYPES.register("infernal_boiler_casing", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new InfernalBoilerCasingBlockEntity(infernalBoilerCasingType(), pos, state),
                    INFERNAL_BOILER_CASING.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneTurbineBlockEntity>> ARCANE_TURBINE_BE =
            BLOCK_ENTITY_TYPES.register("arcane_turbine", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ArcaneTurbineBlockEntity(arcaneTurbineType(), pos, state),
                    ARCANE_TURBINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeCentrifugeControllerBlockEntity>> LARGE_CENTRIFUGE_CONTROLLER_BE =
            BLOCK_ENTITY_TYPES.register("large_centrifuge_controller", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new LargeCentrifugeControllerBlockEntity(
                            largeCentrifugeControllerType(), pos, state),
                    LARGE_CENTRIFUGE_CONTROLLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeCentrifugeInputBlockEntity>> LARGE_CENTRIFUGE_INPUT_BE =
            BLOCK_ENTITY_TYPES.register("large_centrifuge_input", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new LargeCentrifugeInputBlockEntity(
                            largeCentrifugeInputType(), pos, state),
                    LARGE_CENTRIFUGE_INPUT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeCentrifugePortBlockEntity>> LARGE_CENTRIFUGE_PORT_BE =
            BLOCK_ENTITY_TYPES.register("large_centrifuge_port", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new LargeCentrifugePortBlockEntity(
                            largeCentrifugePortType(), pos, state,
                            state.is(LARGE_CENTRIFUGE_INPUT_PORT.get())),
                    LARGE_CENTRIFUGE_INPUT_PORT.get(), LARGE_CENTRIFUGE_OUTPUT_PORT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeCentrifugeCasingInfoBlockEntity>> LARGE_CENTRIFUGE_CASING_BE =
            BLOCK_ENTITY_TYPES.register("large_centrifuge_casing", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new LargeCentrifugeCasingInfoBlockEntity(
                            largeCentrifugeCasingType(), pos, state),
                    LARGE_CENTRIFUGE_CASING.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReinforcedEssentiaTankBlockEntity>> REINFORCED_ESSENTIA_TANK_BE =
            BLOCK_ENTITY_TYPES.register("reinforced_essentia_tank", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ReinforcedEssentiaTankBlockEntity(
                            reinforcedEssentiaTankType(), pos, state),
                    REINFORCED_ESSENTIA_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaIntegrationBlockEntity>> ESSENTIA_INTEGRATION_BE =
            BLOCK_ENTITY_TYPES.register("essentia_integration", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new EssentiaIntegrationBlockEntity(
                            essentiaIntegrationType(), pos, state),
                    ESSENTIA_INTEGRATION_STATION.get()).build(null));

    /** 独立创造模式标签页。 */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mystery_dynamics"))
                    .icon(() -> new ItemStack(MYSTERY_ITEM.get()))
                    .displayItems((params, output) -> {
                        GENERATORS.forEach(block -> output.accept(block.get()));
                        output.accept(GOLEM_POWER_FRAME.get());
                        output.accept(REDSTONE_ENGINE.get());
                        output.accept(INFERNAL_BOILER.get());
                        output.accept(INFERNAL_BOILER_FACE.get());
                        output.accept(REVEALING_ENGINEER_GOGGLES.get());
                        output.accept(NERIIDS_PROTECTION.get());
                        output.accept(TRAVELER_BOOTS.get());
                        output.accept(REUSABLE_SELF_HEATING_FOOD_JAR.get());
                        output.accept(MATRIX_HUB_ITEM.get());
                        output.accept(MATRIX_HUB_REVERSED_ITEM.get());
                        output.accept(HIGH_PRESSURE_LAUNCHER.get());
                        output.accept(ARCANE_TURBINE_ITEM.get());
                        output.accept(MECHANIST_WORKSTATION_ITEM.get());
                        output.accept(ALCHEMY_WORKSHOP_ITEM.get());
                        output.accept(THAUMATURGE_WORKSTATION_ITEM.get());
                        output.accept(ENGINEERING_CONSTRUCT_ITEM.get());
                        output.accept(REINFORCED_ESSENTIA_TANK_ITEM.get());
                    })
                    .build());

    public MysteryDynamics(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        ModVillagers.register(modEventBus);
        modEventBus.addListener(MysteryDynamics::commonSetup);
        modEventBus.addListener(MysteryDynamics::registerCapabilities);
    }

    private static DeferredBlock<GolemPowerBlock> registerGolem(String name, float rpm, float stressUnits) {
        return BLOCKS.register(name, () -> new GolemPowerBlock(deviceProperties(), rpm, stressUnits));
    }

    private static BlockBehaviour.Properties deviceProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                // 与石头一致：硬度 1.5，爆炸抗性 6.0
                .strength(1.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                // 模型不是满方块（前后开口），不能按满方块遮挡邻居，
                // 否则贴着设备的方块面会被剔除，出现“透视”破洞
                .noOcclusion();
    }

    private static BlockEntityType<?> blockEntityType() {
        return GOLEM_POWER_BE.get();
    }

    /**
     * 与神秘方块（thaumcraft:thaumium_block）一致：
     * 金属地图色、硬度 4、抗性 20、石质音效、需要正确工具才掉落。
     * 额外保留 noOcclusion 以适配红石发动机的非满模型。
     */
    private static BlockBehaviour.Properties redstoneEngineProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.0F, 20.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .noOcclusion();
    }

    private static BlockEntityType<?> redstoneEngineType() {
        return REDSTONE_ENGINE_BE.get();
    }

    private static BlockEntityType<?> infernalBoilerType() {
        return INFERNAL_BOILER_BE.get();
    }

    private static BlockEntityType<?> infernalBoilerCasingType() {
        return INFERNAL_BOILER_CASING_BE.get();
    }

    private static BlockEntityType<?> largeCentrifugeControllerType() {
        return LARGE_CENTRIFUGE_CONTROLLER_BE.get();
    }

    private static BlockEntityType<?> arcaneTurbineType() {
        return ARCANE_TURBINE_BE.get();
    }

    private static BlockEntityType<?> largeCentrifugeInputType() {
        return LARGE_CENTRIFUGE_INPUT_BE.get();
    }

    private static BlockEntityType<?> largeCentrifugePortType() {
        return LARGE_CENTRIFUGE_PORT_BE.get();
    }

    private static BlockEntityType<?> largeCentrifugeCasingType() {
        return LARGE_CENTRIFUGE_CASING_BE.get();
    }

    private static BlockEntityType<?> reinforcedEssentiaTankType() {
        return REINFORCED_ESSENTIA_TANK_BE.get();
    }

    private static BlockEntityType<?> essentiaIntegrationType() {
        return ESSENTIA_INTEGRATION_BE.get();
    }

    private static BlockBehaviour.Properties stationProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5F, 6.0F)
                .sound(SoundType.WOOD)
                .noOcclusion();
    }

    /** 与神秘时代奥术工作台一致：2.5 硬度、0 抗爆、木质。 */
    private static BlockBehaviour.Properties arcaneStationProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5F, 0.0F)
                .sound(SoundType.WOOD)
                .noOcclusion();
    }

    /** 与神秘块一致：4.0 硬度、20 抗爆、需要正确工具。 */
    private static BlockBehaviour.Properties mechanistStationProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.0F, 20.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties engineeringProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 17.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties tankProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.0F, 17.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }

    private static BlockBehaviour.Properties arcaneTurbineProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(2.0F, 6.0F)
                .sound(SoundType.COPPER)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .dynamicShape();
    }

    private static BlockBehaviour.Properties largeCentrifugeProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.0F, 20.0F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .noLootTable()
                // 多方块部件：活塞推动会让结构与控制器失联
                .pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties infernalBoilerProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.0F, 20.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties infernalBoilerFaceProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_BLUE)
                .strength(0.3F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties infernalBoilerCasingProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.NETHER)
                .strength(50.0F, 1200.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHER_BRICKS)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties infernalBoilerShellProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.NETHER)
                .strength(50.0F, 1200.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHER_BRICKS)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    private static IFluidHandler findBoilerTank(Level level, BlockPos pos) {
        InfernalBoilerBlockEntity controller = InfernalBoilerStructure.findController(level, pos);
        return controller == null ? null : controller.boiler.createHandler();
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, INFERNAL_BOILER_BE.get(),
                (be, side) -> {
                    FluidTankBlockEntity controller = be.isController() ? be : be.getControllerBE();
                    return controller == null ? null : controller.boiler.createHandler();
                });
        // 底座 BE 直接代理到储罐；必须先于下面的方块级搜索注册（先注册者优先），
        // 否则每次管道查询都会走一遍结构搜索。
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                INFERNAL_BOILER_CASING_BE.get(), (be, side) -> be);
        // 正面/shell（以及旧存档里没有 BE 的底座）通过结构搜索找到储罐。
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> findBoilerTank(level, pos),
                INFERNAL_BOILER_CASING.get(), INFERNAL_BOILER_SHELL.get(),
                INFERNAL_BOILER_FACE.get());
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new ReusableSelfHeatingFoodJarItem.FluidHandler(stack),
                REUSABLE_SELF_HEATING_FOOD_JAR.get());
        if (ModList.get().isLoaded("thaumcraft")) {
            event.registerBlockEntity(EssentiaCapabilities.TRANSPORT,
                    ESSENTIA_INTEGRATION_BE.get(), (be, side) -> be);
            com.mysterydynamics.compat.InfernalBoilerCompat.registerCapabilities(event);
            com.mysterydynamics.compat.LargeCentrifugeCompat.registerCapabilities(event);
        }
    }

    private static void registerMatrixHubToTcType() {
        BlockEntityType<?> type = TCBlockEntityTypes.INFUSION_MATRIX.get();
        BlockEntityTypeAccessor accessor = (BlockEntityTypeAccessor) (Object) type;
        Set<Block> validBlocks = new HashSet<>(accessor.mysterydynamics$getValidBlocks());
        validBlocks.add(MATRIX_HUB.get());
        validBlocks.add(MATRIX_HUB_REVERSED.get());
        accessor.mysterydynamics$setValidBlocks(validBlocks);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            registerMatrixHubToTcType();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    com.mysterydynamics.block.EssentiaIntegrationStructure::onBreak);
            // 高压动力发射器沿用土豆加农炮的 Shift 概要，但移除蔬菜那句。
            com.simibubi.create.foundation.item.ItemDescription.useKey(
                    HIGH_PRESSURE_LAUNCHER.get(), "item.mystery_dynamics.high_pressure_launcher");
            com.simibubi.create.foundation.item.TooltipModifier.REGISTRY.register(
                    HIGH_PRESSURE_LAUNCHER.get(),
                    new com.simibubi.create.foundation.item.ItemDescription.Modifier(
                            HIGH_PRESSURE_LAUNCHER.get(),
                            net.createmod.catnip.lang.FontHelper.Palette.STANDARD_CREATE));
            for (DeferredBlock<GolemPowerBlock> holder : GENERATORS) {
                GolemPowerBlock block = holder.get();
                BlockStressValues.CAPACITIES.register(block, () -> (double) block.capacityPerRpm());
                BlockStressValues.RPM.register(block,
                        new BlockStressValues.GeneratedRpm(Math.round(block.rpm()), false));
            }
            // 红石发动机的容量随信号变化，具体由方块实体覆盖；这里登记满信号值供提示使用
            BlockStressValues.CAPACITIES.register(REDSTONE_ENGINE.get(),
                    () -> (double) (RedstoneEngineBlockEntity.MAX_STRESS / RedstoneEngineBlockEntity.MAX_RPM));
            BlockStressValues.RPM.register(REDSTONE_ENGINE.get(),
                    new BlockStressValues.GeneratedRpm(Math.round(RedstoneEngineBlockEntity.MAX_RPM), false));
            for (Block block : List.<Block>of(ARCANE_TURBINE.get(),
                    INFERNAL_BOILER.get(), INFERNAL_BOILER_FACE.get(),
                    INFERNAL_BOILER_CASING.get(), INFERNAL_BOILER_SHELL.get(),
                    LARGE_CENTRIFUGE_CONTROLLER.get(), LARGE_CENTRIFUGE_CASING.get(),
                    LARGE_CENTRIFUGE_INPUT.get(), LARGE_CENTRIFUGE_INPUT_PORT.get(),
                    LARGE_CENTRIFUGE_OUTPUT_PORT.get())) {
                // 多方块部件被装置带走会留下失联的隐形方块。
                com.simibubi.create.api.contraption.ContraptionMovementSetting.REGISTRY.register(
                        block, () -> com.simibubi.create.api.contraption.ContraptionMovementSetting.UNMOVABLE);
            }
            // 安装了神秘时代时才注册奥术工作台配方（未安装时不加载 compat 类）
            if (net.neoforged.fml.ModList.get().isLoaded("thaumcraft")) {
                com.mysterydynamics.compat.ThaumcraftRecipes.register();
                com.mysterydynamics.compat.InfernalBoilerCompat.register();
                com.mysterydynamics.compat.LargeCentrifugeCompat.register();
            }
            // 让工程师护目镜的信息覆盖层也识别本物品：头盔栏或 Curio 头部栏。
            GogglesItem.addIsWearingPredicate(player ->
                    player.getItemBySlot(EquipmentSlot.HEAD).is(REVEALING_ENGINEER_GOGGLES.get())
                            || CuriosApi.getCuriosInventory(player)
                            .map(inv -> inv.isEquipped(REVEALING_ENGINEER_GOGGLES.get()))
                            .orElse(false));
            // 两种无序合成都放进同一个研究页，页面内可切换/分组显示。
            ResearchRecipePageRegistry.registerNormalRecipes("REVEALING_ENGINEER_GOGGLES",
                    ResourceLocation.fromNamespaceAndPath(MODID, "revealing_engineer_goggles_slime"),
                    ResourceLocation.fromNamespaceAndPath(MODID, "revealing_engineer_goggles_string"));
        });
    }
}
