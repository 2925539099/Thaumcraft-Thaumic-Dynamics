package com.mysterydynamics;

import com.mysterydynamics.block.GolemPowerBlock;
import com.mysterydynamics.block.InfernalBoilerBlockEntity;
import com.mysterydynamics.block.RedstoneEngineBlockEntity;
import com.mysterydynamics.compat.InfernalBoilerConstruct;
import com.mysterydynamics.compat.InfernalBoilerStructure;
import com.mysterydynamics.compat.LargeCentrifugeConstruct;
import com.mysterydynamics.item.ReusableSelfHeatingFoodJarItem;
import com.mysterydynamics.mixin.BlockEntityTypeAccessor;
import com.mysterydynamics.villager.ModVillagers;
import static com.mysterydynamics.ModBlocks.*;
import static com.mysterydynamics.ModItems.*;
import static com.mysterydynamics.ModBlockEntities.*;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.api.aspects.EssentiaCapabilities;
import thaumcraft.api.research.ResearchBookApi;
import thaumcraft.api.research.ResearchRecipePageRegistry;
import thaumcraft.common.registry.TCBlockEntityTypes;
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
            if ("MECHANICAL_PILLAR".equalsIgnoreCase(key)) {
                return java.util.List.of(com.mysterydynamics.compat.MechanicalPillarConstruct.create());
            }
            return java.util.List.of();
        });
    }

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHOCOLATE_AMOUNT =
            DATA_COMPONENTS.register("chocolate_amount", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());
    /** 护甲是否已附加动力外骨骼（持久化 + 同步到客户端，供提示显示与机制判定）。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> EXOSKELETON_ATTACHED =
            DATA_COMPONENTS.register("exoskeleton_attached", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mystery_dynamics"))
                    .icon(() -> new ItemStack(REVEALING_ENGINEER_GOGGLES.get()))
                    .displayItems((params, output) -> {
                        GENERATORS.forEach(block -> output.accept(block.get()));
                        output.accept(GOLEM_POWER_FRAME.get());
                        output.accept(REDSTONE_ENGINE.get());
                        output.accept(INFERNAL_BOILER.get());
                        output.accept(INFERNAL_BOILER_FACE.get());
                        output.accept(REVEALING_ENGINEER_GOGGLES.get());
                        output.accept(NERIIDS_PROTECTION.get());
                        output.accept(TRAVELER_BOOTS.get());
                        output.accept(POWER_BACKPACK.get());
                        output.accept(POWER_EXOSKELETON_CHESTPLATE.get());
                        output.accept(POWER_EXOSKELETON_LEGGINGS.get());
                        output.accept(REUSABLE_SELF_HEATING_FOOD_JAR.get());
                        output.accept(MATRIX_HUB_ITEM.get());
                        output.accept(HIGH_PRESSURE_LAUNCHER.get());
                        output.accept(PENCIL.get());
                        output.accept(ALCHEMICAL_BRASS_INGOT.get());
                        output.accept(ARCANE_HYDRAULIC_PRESS_ITEM.get());
                        output.accept(MYSTIC_PRESS_ITEM.get());
                        output.accept(ARCANE_TURBINE_ITEM.get());
                        output.accept(MECHANIST_WORKSTATION_ITEM.get());
                        output.accept(ALCHEMY_WORKSHOP_ITEM.get());
                        output.accept(THAUMATURGE_WORKSTATION_ITEM.get());
                        output.accept(ENGINEERING_CONSTRUCT_ITEM.get());
                        output.accept(ARCANE_MECHANICAL_CONSTRUCT_ITEM.get());
                        output.accept(UNTUNED_ESSENTIA_SPLITTER_ITEM.get());
                        output.accept(REINFORCED_ESSENTIA_TANK_ITEM.get());
                    })
                    .build());

    public MysteryDynamics(IEventBus modEventBus) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModVillagers.register(modEventBus);
        modEventBus.addListener(MysteryDynamics::commonSetup);
        modEventBus.addListener(MysteryDynamics::registerCapabilities);
        // 护目镜彩蛋的模型要在资源重载前创建，Flywheel 才会把它们登记成可烘焙的 standalone 模型。
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            modEventBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, event ->
                    event.enqueueWork(() -> com.mysterydynamics.compat.create.RevealGogglesClient.preload()));
        }
    }




    /**
     * 与神秘方块（thaumcraft:thaumium_block）一致：
     * 金属地图色、硬度 4、抗性 20、石质音效、需要正确工具才掉落。
     * 额外保留 noOcclusion 以适配红石发动机的非满模型。
     */






















    private static IFluidHandler findBoilerTank(Level level, BlockPos pos) {
        InfernalBoilerBlockEntity controller = InfernalBoilerStructure.findController(level, pos);
        return controller == null ? null : controller.boiler.createHandler();
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // 机械注魔桩：底部接收源质（供注魔矩阵汲取）
        if (ModList.get().isLoaded("thaumcraft")) {
            event.registerBlockEntity(thaumcraft.api.aspects.EssentiaCapabilities.TRANSPORT,
                    ModBlockEntities.MECHANICAL_PILLAR_BE.get(), (be, side) -> be);
        }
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
            // 动力背包：Create 背罐同款 Shift 概要（同样的调色板、同样的 summary → condition → behaviour 排序）
            com.simibubi.create.foundation.item.ItemDescription.useKey(
                    POWER_BACKPACK.get(), "item.mystery_dynamics.power_backpack");
            com.simibubi.create.foundation.item.TooltipModifier.REGISTRY.register(
                    POWER_BACKPACK.get(),
                    new com.simibubi.create.foundation.item.ItemDescription.Modifier(
                            POWER_BACKPACK.get(),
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
            // 奥法液压机：应力源，固定 32 RPM / 256 SU
            BlockStressValues.CAPACITIES.register(ARCANE_HYDRAULIC_PRESS.get(),
                    () -> (double) (com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity.STRESS
                            / com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity.RPM));
            BlockStressValues.RPM.register(ARCANE_HYDRAULIC_PRESS.get(),
                    new BlockStressValues.GeneratedRpm(
                            Math.round(com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity.RPM), false));
            // 神秘冲压机：耗应力设备，冲击 16.0 SU/RPM（动力冲压机 8.0 的两倍）
            BlockStressValues.IMPACTS.register(MYSTIC_PRESS.get(),
                    () -> (double) com.mysterydynamics.block.MysticPressBlockEntity.STRESS_IMPACT);
            // 物品提示套用 Create 的动能统计：神秘冲压机显示「应力影响 16x RPM」，奥法液压机显示「应力量 8x RPM -> 256su」
            com.simibubi.create.foundation.item.TooltipModifier.REGISTRY.register(
                    MYSTIC_PRESS_ITEM.get(),
                    new com.simibubi.create.foundation.item.KineticStats(MYSTIC_PRESS.get()));
            com.simibubi.create.foundation.item.TooltipModifier.REGISTRY.register(
                    ARCANE_HYDRAULIC_PRESS_ITEM.get(),
                    new com.simibubi.create.foundation.item.KineticStats(ARCANE_HYDRAULIC_PRESS.get()));
            for (Block block : List.<Block>of(ARCANE_TURBINE.get(),
                    INFERNAL_BOILER.get(), INFERNAL_BOILER_FACE.get(),
                    INFERNAL_BOILER_CASING.get(), INFERNAL_BOILER_SHELL.get(),
                    LARGE_CENTRIFUGE_CONTROLLER.get(), LARGE_CENTRIFUGE_CASING.get(),
                    LARGE_CENTRIFUGE_INPUT.get(), LARGE_CENTRIFUGE_INPUT_PORT.get(),
                    LARGE_CENTRIFUGE_OUTPUT_PORT.get(), INFUSION_PILLAR.get(),
                    ESSENTIA_INTEGRATION_STATION.get())) {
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
