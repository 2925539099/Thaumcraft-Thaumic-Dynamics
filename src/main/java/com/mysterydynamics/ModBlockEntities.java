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
import com.mysterydynamics.block.MechanicalPillarBlockEntity;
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

    /** 注册到 Mod 事件总线。 */
    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
