package com.mysterydynamics;

import com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity;
import com.mysterydynamics.block.MysticPressBlockEntity;
import com.mysterydynamics.block.ArcaneTurbineBlockEntity;
import com.mysterydynamics.block.GolemPowerBlockEntity;
import com.mysterydynamics.block.InfernalBoilerBlockEntity;
import com.mysterydynamics.block.InfernalBoilerCasingBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeCasingInfoBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeControllerBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeInputBlockEntity;
import com.mysterydynamics.block.LargeCentrifugePortBlockEntity;
import com.mysterydynamics.block.EssentiaIntegrationBlockEntity;
import com.mysterydynamics.block.MechanicalPillarBlockEntity;
import com.mysterydynamics.block.RedstoneEngineBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import static com.mysterydynamics.MysteryDynamics.MODID;
import static com.mysterydynamics.ModBlocks.*;

/**
 * 方块实体类型注册。
 */
public final class ModBlockEntities {

    private ModBlockEntities() {
    }

public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    // ---- 方块实体（8 台设备共用） ----
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemPowerBlockEntity>> GOLEM_POWER_BE =
            BLOCK_ENTITY_TYPES.register("golem_power", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GolemPowerBlockEntity(blockEntityType(), pos, state),
                    GENERATORS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RedstoneEngineBlockEntity>> REDSTONE_ENGINE_BE =
            BLOCK_ENTITY_TYPES.register("redstone_engine", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new RedstoneEngineBlockEntity(redstoneEngineType(), pos, state),
                    REDSTONE_ENGINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneHydraulicPressBlockEntity>> ARCANE_HYDRAULIC_PRESS_BE =
            BLOCK_ENTITY_TYPES.register("arcane_hydraulic_press", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ArcaneHydraulicPressBlockEntity(arcaneHydraulicPressType(), pos, state),
                    ARCANE_HYDRAULIC_PRESS.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MysticPressBlockEntity>> MYSTIC_PRESS_BE =
            BLOCK_ENTITY_TYPES.register("mystic_press", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new MysticPressBlockEntity(mysticPressType(), pos, state),
                    MYSTIC_PRESS.get()).build(null));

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


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaIntegrationBlockEntity>> ESSENTIA_INTEGRATION_BE =
            BLOCK_ENTITY_TYPES.register("essentia_integration", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new EssentiaIntegrationBlockEntity(
                            essentiaIntegrationType(), pos, state),
                    ESSENTIA_INTEGRATION_STATION.get()).build(null));

    /** 机械注魔桩：底部接收源质，供注魔矩阵汲取。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalPillarBlockEntity>> MECHANICAL_PILLAR_BE =
            BLOCK_ENTITY_TYPES.register("mechanical_infusion_pillar", () -> BlockEntityType.Builder.of(
                    MechanicalPillarBlockEntity::new,
                    INFUSION_PILLAR.get()).build(null));

    /** 独立创造模式标签页。 */

    private static BlockEntityType<?> blockEntityType() {
        return GOLEM_POWER_BE.get();
    }

    private static BlockEntityType<?> redstoneEngineType() {
        return REDSTONE_ENGINE_BE.get();
    }

    private static BlockEntityType<?> arcaneHydraulicPressType() {
        return ARCANE_HYDRAULIC_PRESS_BE.get();
    }

    private static BlockEntityType<?> mysticPressType() {
        return MYSTIC_PRESS_BE.get();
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


    private static BlockEntityType<?> essentiaIntegrationType() {
        return ESSENTIA_INTEGRATION_BE.get();
    }

    /** 注册到 Mod 事件总线。 */
    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
