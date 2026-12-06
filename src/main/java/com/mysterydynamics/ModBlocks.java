package com.mysterydynamics;

import com.mysterydynamics.block.ArcaneTurbineBlock;
import com.mysterydynamics.block.ArcaneTurbineBlockEntity;
import com.mysterydynamics.block.GolemPowerBlock;
import com.mysterydynamics.block.GolemPowerBlockEntity;
import com.mysterydynamics.block.GolemPowerFrameBlock;
import com.mysterydynamics.block.InfernalBoilerBlock;
import com.mysterydynamics.block.InfusionPillarBlock;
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
import static com.mysterydynamics.MysteryDynamics.MODID;
import static com.mysterydynamics.ModBlocks.*;

/**
 * 方块注册。原在 MysteryDynamics 中，拆分以便主类只保留生命周期与配方逻辑。
 */
public final class ModBlocks {

    private ModBlocks() {
    }

public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);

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
    // 挖掘属性与原版 thaumcraft:infusion_matrix 一致：紫色、3.0/25.0、石头音效、需正确工具。
    public static final DeferredBlock<MatrixHubBlock> MATRIX_HUB = BLOCKS.register(
            "matrix_hub",
            () -> new MatrixHubBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.0F, 25.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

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

    /**
     * 奥法机械构材：装饰性建筑方块。
     *
     * <p>挖掘属性对齐原版 {@code thaumcraft:alchemical_construct}（炼金构材）：
     * METAL 色彩、3.0/17.0、金属音效、需要正确工具。</p>
     */
    /** 奥法机械构材：普通装饰方块，也是注魔柱下半段的组成部分。 */
    public static final DeferredBlock<Block> ARCANE_MECHANICAL_CONSTRUCT =
            BLOCKS.register("arcane_mechanical_construct",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.0F, 17.0F)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()));

    /** 未调配源质分流端：普通装饰方块，也是注魔柱上半段的组成部分。 */
    public static final DeferredBlock<Block> UNTUNED_ESSENTIA_SPLITTER =
            BLOCKS.register("untuned_essentia_splitter",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.0F, 17.0F)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()));

    /**
     * 注魔柱：注魔祭坛四角的柱子，结构与原版 {@code thaumcraft:infusion_pillar} 一致
     * （下格渲染 2 格高模型、上格不可见）。破坏时按上下半段分别掉出
     * 奥法机械构材 / 未调配源质分流端，因此不用战利品表。
     */
    public static final DeferredBlock<InfusionPillarBlock> INFUSION_PILLAR =
            BLOCKS.register("infusion_pillar",
                    () -> new InfusionPillarBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(3.0F, 25.0F)
                            .sound(SoundType.STONE)
                            .noOcclusion()
                            .noLootTable()
                            // 活塞推动会让拆柱逻辑在新旧两处各恢复一次建材（刷构材和分流端）
                            .pushReaction(PushReaction.BLOCK)));

    /** 仅用于加载 3×3×3 集成存储模型，不放置、不显示在创造模式。 */
    public static final DeferredBlock<EssentiaIntegrationStationBlock> ESSENTIA_INTEGRATION_STATION =
            BLOCKS.register("essentia_integration_station",
                    () -> new EssentiaIntegrationStationBlock(BlockBehaviour.Properties.of()
                            .noOcclusion()
                            .noLootTable()
                            .requiresCorrectToolForDrops()
                            .strength(4.0F, 20.0F)
                            .pushReaction(PushReaction.BLOCK)));

    /** 加固源质储罐：可接受源质管道输入的容器方块。 */
    public static final DeferredBlock<ReinforcedEssentiaTankBlock> REINFORCED_ESSENTIA_TANK =
            BLOCKS.register("reinforced_essentia_tank",
                    () -> new ReinforcedEssentiaTankBlock(tankProperties()));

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

    /** 注册到 Mod 事件总线。 */
    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
