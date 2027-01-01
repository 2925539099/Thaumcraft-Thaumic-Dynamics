package com.mysterydynamics;

import com.mysterydynamics.item.MatrixHubItem;
import com.mysterydynamics.item.HighPressureLauncherItem;
import com.mysterydynamics.item.NeriidsProtectionItem;
import com.mysterydynamics.item.PowerBackpackItem;
import com.mysterydynamics.item.PowerExoskeletonItem;
import com.mysterydynamics.item.RevealingEngineerGogglesItem;
import com.mysterydynamics.item.PencilItem;
import com.mysterydynamics.item.ReusableSelfHeatingFoodJarItem;
import com.mysterydynamics.item.TravelerBootsItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.common.registry.TCItems;
import java.util.List;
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

    // ---- 铅笔：32 耐久 + 可堆叠 16，替代笔与墨插进研究台笔槽 ----
    public static final DeferredItem<PencilItem> PENCIL =
            ITEMS.register("pencil",
                    PencilItem::create);

    // ---- 炼金黄铜锭：铁锭 / 铜锭 / 锌锭在坩埚里消耗 5 点工具源质炼成 ----
    public static final DeferredItem<Item> ALCHEMICAL_BRASS_INGOT =
            ITEMS.register("alchemical_brass_ingot", () -> new Item(new Item.Properties()));

    // ---- 动力背包：胸甲栏 / Curios 背部槽位双佩戴 ----
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> POWER_BACKPACK_MATERIAL =
            ARMOR_MATERIALS.register("power_backpack", () -> new ArmorMaterial(
                    java.util.Map.of(
                            ArmorItem.Type.BOOTS, 0,
                            ArmorItem.Type.LEGGINGS, 0,
                            ArmorItem.Type.CHESTPLATE, 4,
                            ArmorItem.Type.HELMET, 0),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(MODID, "power_backpack"), "", false)),
                    0.0F,
                    0.0F));

    public static final DeferredItem<PowerBackpackItem> POWER_BACKPACK =
            ITEMS.register("power_backpack",
                    () -> new PowerBackpackItem(
                            new Item.Properties().stacksTo(1)
                                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(15))
                                    .rarity(Rarity.UNCOMMON)));

    // ---- 动力外骨骼：胸甲 / 护腿，本身无护甲属性，需动力背包激活 ----
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> POWER_EXOSKELETON_MATERIAL =
            ARMOR_MATERIALS.register("power_exoskeleton", () -> new ArmorMaterial(
                    java.util.Map.of(
                            ArmorItem.Type.BOOTS, 0,
                            ArmorItem.Type.LEGGINGS, 0,
                            ArmorItem.Type.CHESTPLATE, 0,
                            ArmorItem.Type.HELMET, 0),
                    15,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(Items.IRON_INGOT),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(MODID, "power_exoskeleton"), "", false)),
                    0.0F,
                    0.0F));

    public static final DeferredItem<PowerExoskeletonItem> POWER_EXOSKELETON_CHESTPLATE =
            ITEMS.register("power_exoskeleton_chestplate",
                    () -> new PowerExoskeletonItem(ModItems.POWER_EXOSKELETON_MATERIAL, ArmorItem.Type.CHESTPLATE,
                            new Item.Properties().stacksTo(1)
                                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(15))
                                    .rarity(Rarity.UNCOMMON),
                            "tooltip.mystery_dynamics.power_exoskeleton_chestplate"));

    public static final DeferredItem<PowerExoskeletonItem> POWER_EXOSKELETON_LEGGINGS =
            ITEMS.register("power_exoskeleton_leggings",
                    () -> new PowerExoskeletonItem(ModItems.POWER_EXOSKELETON_MATERIAL, ArmorItem.Type.LEGGINGS,
                            new Item.Properties().stacksTo(1)
                                    .durability(ArmorItem.Type.LEGGINGS.getDurability(15))
                                    .rarity(Rarity.UNCOMMON),
                            "tooltip.mystery_dynamics.power_exoskeleton_leggings"));

    // ---- 神秘冲压机方块物品 ----
    public static final DeferredItem<BlockItem> MYSTIC_PRESS_ITEM =
            ITEMS.registerSimpleBlockItem(MYSTIC_PRESS);

    // ---- 奥法液压机方块物品 ----
    public static final DeferredItem<BlockItem> ARCANE_HYDRAULIC_PRESS_ITEM =
            ITEMS.registerSimpleBlockItem(ARCANE_HYDRAULIC_PRESS);

    /** 注册到 Mod 事件总线。 */
    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
