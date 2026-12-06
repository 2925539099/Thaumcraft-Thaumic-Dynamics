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
import static com.mysterydynamics.MysteryDynamics.MODID;
import static com.mysterydynamics.ModBlocks.*;

/**
 * 物品注册（含方块物品、护甲材质、工具与饰品）。
 */
public final class ModItems {


    private ModItems() {
    }

/** 与原版符文矩阵一致的名称颜色（Rarity.UNCOMMON = 黄色）。 */
    public static final Item.Properties UNCOMMON = new Item.Properties().rarity(Rarity.UNCOMMON);

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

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
            "matrix_hub", () -> new MatrixHubItem(MATRIX_HUB.get(),
                    new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<BlockItem> ARCANE_TURBINE_ITEM = ITEMS.registerSimpleBlockItem(ARCANE_TURBINE);
    public static final DeferredItem<BlockItem> MECHANIST_WORKSTATION_ITEM =
            ITEMS.registerSimpleBlockItem(MECHANIST_WORKSTATION);
    public static final DeferredItem<BlockItem> ALCHEMY_WORKSHOP_ITEM =
            ITEMS.registerSimpleBlockItem(ALCHEMY_WORKSHOP);
    public static final DeferredItem<BlockItem> THAUMATURGE_WORKSTATION_ITEM =
            ITEMS.registerSimpleBlockItem(THAUMATURGE_WORKSTATION);
    public static final DeferredItem<BlockItem> ENGINEERING_CONSTRUCT_ITEM =
            ITEMS.registerSimpleBlockItem(ENGINEERING_CONSTRUCT, UNCOMMON);
    public static final DeferredItem<BlockItem> ARCANE_MECHANICAL_CONSTRUCT_ITEM =
            ITEMS.registerSimpleBlockItem(ARCANE_MECHANICAL_CONSTRUCT, UNCOMMON);
    public static final DeferredItem<BlockItem> UNTUNED_ESSENTIA_SPLITTER_ITEM =
            ITEMS.registerSimpleBlockItem(UNTUNED_ESSENTIA_SPLITTER, UNCOMMON);
    // 注魔柱与原版一致：没有物品形态，只由祭坛成型仪式生成（避免 1 个物品换 2 份材料）。
    public static final DeferredItem<BlockItem> REINFORCED_ESSENTIA_TANK_ITEM =
            ITEMS.registerSimpleBlockItem(REINFORCED_ESSENTIA_TANK, UNCOMMON);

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

    /** 注册到 Mod 事件总线。 */
    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
