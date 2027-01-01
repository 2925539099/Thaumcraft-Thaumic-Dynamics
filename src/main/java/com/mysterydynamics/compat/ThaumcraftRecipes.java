package com.mysterydynamics.compat;
import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.ModItems;
import com.mysterydynamics.MysteryDynamics;

import com.mojang.logging.LogUtils;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchRecipePageRegistry;

import org.slf4j.Logger;

import java.util.List;

/**
 * 与神秘时代（port.265+）的奥术工作台配方对接。
 *
 * <p>只有在检测到 thaumcraft 模组时才会加载本类，避免未安装时出现类缺失。</p>
 */
public final class ThaumcraftRecipes {

    private static final Logger LOGGER = LogUtils.getLogger();

    private ThaumcraftRecipes() {
    }

    public static void register() {
        // 先登记全部物品的源质含量
        ItemAspects.register();
        ItemStack frame = new ItemStack(ModBlocks.GOLEM_POWER_FRAME.get());
        ItemStack thaumium = stack("thaumcraft", "thaumium_ingot");
        ItemStack cogwheel = stack("create", "cogwheel");
        ItemStack casing = stack("create", "andesite_casing");
        ItemStack strawGolem = stack("thaumcraft", "golem_straw");
        ItemStack woodGolem = stack("thaumcraft", "golem_wood");
        ItemStack fleshGolem = stack("thaumcraft", "golem_flesh");
        ItemStack clayGolem = stack("thaumcraft", "golem_clay");
        ItemStack tallowGolem = stack("thaumcraft", "golem_tallow");
        ItemStack stoneGolem = stack("thaumcraft", "golem_stone");
        ItemStack ironGolem = stack("thaumcraft", "golem_iron");
        ItemStack thaumiumGolem = stack("thaumcraft", "golem_thaumium");
        ItemStack bone = stack("minecraft", "bone");
        ItemStack clayBall = stack("minecraft", "clay_ball");
        ItemStack stoneBricks = stack("minecraft", "stone_bricks");
        ItemStack magicTallow = stack("thaumcraft", "magic_tallow");
        ItemStack airCrystal = stack("thaumcraft", "air_crystal_cluster");
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack thaumiumBlock = stack("thaumcraft", "thaumium_block");
        ItemStack redstoneBlock = new ItemStack(Items.REDSTONE_BLOCK);
        ItemStack alchemicalConstruct = stack("thaumcraft", "alchemical_construct");
        ItemStack precisionMechanism = stack("create", "precision_mechanism");
        ItemStack shaft = stack("create", "shaft");

        // 空傀儡动力系统框架：三神秘锭 + 齿轮/安山机壳/齿轮，六种元要素各 5 点
        arcane(
                "STRAW_GOLEM_POWER",
                frame,
                new AspectList()
                        .add(Aspect.AIR, 5)
                        .add(Aspect.EARTH, 5)
                        .add(Aspect.FIRE, 5)
                        .add(Aspect.WATER, 5)
                        .add(Aspect.ORDER, 5)
                        .add(Aspect.ENTROPY, 5),
                "TTT", "GCG",
                'T', thaumium,
                'G', cogwheel,
                'C', casing);

        // 稻草：框架 / 稻草傀儡 / 木棍，水 3 + 地 6
        centered("STRAW_GOLEM_POWER",
                new ItemStack(ModBlocks.STRAW_GOLEM_POWER.get()),
                new AspectList().add(Aspect.WATER, 3).add(Aspect.EARTH, 6),
                1, 3,
                " F ", " S ", " K ",
                'F', frame, 'S', strawGolem, 'K', stick);

        // 木头：框架 / 木头傀儡，水 3 + 地 6 + 风 3
        centered("WOOD_GOLEM_POWER",
                new ItemStack(ModBlocks.WOOD_GOLEM_POWER.get()),
                new AspectList().add(Aspect.WATER, 3).add(Aspect.EARTH, 6).add(Aspect.AIR, 3),
                1, 2,
                " F ", " W ",
                'F', frame, 'W', woodGolem);

        // 血肉：框架 / 骨头 / 血肉傀儡，水 20 + 地 20 + 秩序 20
        centered("FLESH_GOLEM_POWER",
                new ItemStack(ModBlocks.FLESH_GOLEM_POWER.get()),
                new AspectList().add(Aspect.WATER, 20).add(Aspect.EARTH, 20).add(Aspect.ORDER, 20),
                1, 3,
                " F ", " B ", " S ",
                'F', frame, 'B', bone, 'S', fleshGolem);

        // 粘土：框架居中 / 粘土·粘土傀儡·粘土，火 30
        arcane(
                "CLAY_GOLEM_POWER",
                new ItemStack(ModBlocks.CLAY_GOLEM_POWER.get()),
                new AspectList().add(Aspect.FIRE, 30),
                " F ", "CGC",
                'F', frame,
                'C', clayBall,
                'G', clayGolem);

        // 油脂：魔力油脂·框架·魔力油脂 / 木棍·油脂傀儡·木棍，
        // 风/秩序/混沌/地各 10 + 水 20
        arcane(
                "TALLOW_GOLEM_POWER",
                new ItemStack(ModBlocks.TALLOW_GOLEM_POWER.get()),
                new AspectList()
                        .add(Aspect.AIR, 10)
                        .add(Aspect.ORDER, 10)
                        .add(Aspect.ENTROPY, 10)
                        .add(Aspect.EARTH, 10)
                        .add(Aspect.WATER, 20),
                "TFT", "SGS",
                'T', magicTallow,
                'F', frame,
                'S', stick,
                'G', tallowGolem);

        // 石头：框架居中 / 石砖·石头傀儡·石砖，
        // 风/秩序/混沌/地各 10 + 水 20 + 火 10
        arcane(
                "STONE_GOLEM_POWER",
                new ItemStack(ModBlocks.STONE_GOLEM_POWER.get()),
                new AspectList()
                        .add(Aspect.AIR, 10)
                        .add(Aspect.ORDER, 10)
                        .add(Aspect.ENTROPY, 10)
                        .add(Aspect.EARTH, 10)
                        .add(Aspect.WATER, 20)
                        .add(Aspect.FIRE, 10),
                " F ", "BGB",
                'F', frame,
                'B', stoneBricks,
                'G', stoneGolem);

        // 铁卫：框架 / 铁卫傀儡，地 20 + 秩序 10
        centered("IRON_GOLEM_POWER",
                new ItemStack(ModBlocks.IRON_GOLEM_POWER.get()),
                new AspectList().add(Aspect.EARTH, 20).add(Aspect.ORDER, 10),
                1, 2,
                " F ", " G ",
                'F', frame, 'G', ironGolem);

        // 神秘：框架 / 神秘傀儡 / 风之魔晶，地 20 + 秩序 10 + 风 30
        centered("MYSTERY_GOLEM_POWER",
                new ItemStack(ModBlocks.MYSTERY_GOLEM_POWER.get()),
                new AspectList().add(Aspect.EARTH, 20).add(Aspect.ORDER, 10).add(Aspect.AIR, 30),
                1, 3,
                " F ", " G ", " A ",
                'F', frame, 'G', thaumiumGolem, 'A', airCrystal);

        // 红石发动机：
        // 神秘锭 / 红石块 / 神秘锭
        // 炼金构材 / 精密构件 / 传动杆
        // 神秘锭 / 神秘方块 / 神秘锭
        // 风 10、秩序 20、水 30、地 30、火 10、混沌 10
        arcane(
                "REDSTONE_ENGINE",
                new ItemStack(ModBlocks.REDSTONE_ENGINE.get()),
                new AspectList()
                        .add(Aspect.AIR, 10)
                        .add(Aspect.ORDER, 20)
                        .add(Aspect.WATER, 30)
                        .add(Aspect.EARTH, 30)
                        .add(Aspect.FIRE, 10)
                        .add(Aspect.ENTROPY, 10),
                "TBT", "ACS", "TMT",
                'T', thaumium,
                'B', redstoneBlock,
                'A', alchemicalConstruct,
                'C', precisionMechanism,
                'S', shaft,
                'M', thaumiumBlock);

        // 涅里伊德之庇：注魔祭坛
        // 用过的（掉过耐久的）也要能注魔：本体按耐久值比较，这里标记为 wildcard
        ItemStack copperDivingHelmet = wildcard("create", "copper_diving_helmet");
        ItemStack waterBreathingPotion = new ItemStack(Items.POTION);
        waterBreathingPotion.set(DataComponents.POTION_CONTENTS,
                new PotionContents(Potions.LONG_WATER_BREATHING));

        infusion(
                "NERIIDS_PROTECTION",
                new ItemStack(ModItems.NERIIDS_PROTECTION.get()),
                3,
                new AspectList()
                        .add(Aspect.MAGIC, 16)
                        .add(Aspect.WATER, 24)
                        .add(Aspect.TOOL, 4)
                        .add(Aspect.MOTION, 16),
                copperDivingHelmet,
                wildcard("thaumcraft", "thaumium_helm"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "air_crystal_cluster"),
                new ItemStack(Items.OAK_DOOR),
                wildcard(Items.TURTLE_HELMET),
                waterBreathingPotion);

        // 高压动力发射系统：注魔祭坛
        infusion(
                "HIGH_PRESSURE_LAUNCHER",
                new ItemStack(ModItems.HIGH_PRESSURE_LAUNCHER.get()),
                3,
                new AspectList()
                        .add(Aspect.WEAPON, 12)
                        .add(Aspect.TOOL, 24)
                        .add(Aspect.MECHANISM, 24)
                        .add(Aspect.AIR, 32)
                        .add(Aspect.FIRE, 32)
                        .add(Aspect.METAL, 32),
                wildcard("create", "potato_cannon"),
                stack("thaumcraft", "alchemical_construct"),
                stack("thaumcraft", "bellows"),
                stack("thaumcraft", "air_shard"),
                stack("thaumcraft", "fire_shard"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "thaumium_ingot"),
                stack("thaumcraft", "thaumium_ingot"));

        // 铅笔：空/原木/木炭 · 原木/木炭/原木 · 木炭/原木/空 → 4 支
        // 奥术工作台，消耗 1 点地魔力
        arcane(
                "PENCIL",
                new ItemStack(ModItems.PENCIL.get(), 4),
                new AspectList().add(Aspect.EARTH, 1),
                " XC", "XCX", "CX ",
                'X', ItemTags.LOGS,
                'C', new ItemStack(Items.CHARCOAL));

        // 神秘冲压机：奥术工作台，六种原生要素各 10 点，绑定研究 MYSTIC_PRESS
        // 神秘锭 / 大齿轮 / 神秘锭
        // 齿轮   / 动力冲压机 / 齿轮
        // 神秘锭 / 神秘块 / 神秘锭
        arcane(
                "MYSTIC_PRESS",
                new ItemStack(ModBlocks.MYSTIC_PRESS.get()),
                sixPrimal(10),
                "ABA", "CDC", "AEA",
                'A', thaumium,
                'B', stack("create", "large_cogwheel"),
                'C', cogwheel,
                'D', stack("create", "mechanical_press"),
                'E', thaumiumBlock);

        // 奥法冲压机（方块：奥法液压机）：奥术工作台，六种原生要素各 60 点，绑定研究 ARCANE_HYDRAULIC_PRESS
        // 皮革     / 水桶    / 干海带
        // 奥法机械构材 / 神秘冲压机 / 奥法机械构材
        // 空       / 神秘块   / 空
        arcane(
                "ARCANE_HYDRAULIC_PRESS",
                new ItemStack(ModBlocks.ARCANE_HYDRAULIC_PRESS.get()),
                sixPrimal(60),
                "LWK", "APA", " B ",
                'L', new ItemStack(Items.LEATHER),
                'W', new ItemStack(Items.WATER_BUCKET),
                'K', new ItemStack(Items.DRIED_KELP),
                'A', new ItemStack(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get()),
                'P', new ItemStack(ModBlocks.MYSTIC_PRESS.get()),
                'B', thaumiumBlock);

        // 动力系统改良：奥法涡轮机
        // 神秘锭 / 鼓风机 / 神秘锭
        // 宏伟之树木板 / 炼金构材 / 宏伟之树木板
        // 神秘锭 / 鼓风机 / 神秘锭
        arcane(
                "ARCANE_TURBINE",
                new ItemStack(ModBlocks.ARCANE_TURBINE.get()),
                new AspectList()
                        .add(Aspect.ENTROPY, 25)
                        .add(Aspect.ORDER, 25)
                        .add(Aspect.WATER, 25)
                        .add(Aspect.EARTH, 25)
                        .add(Aspect.FIRE, 25)
                        .add(Aspect.AIR, 25),
                "TFT", "GAG", "TFT",
                'T', thaumium,
                'F', stack("create", "encased_fan"),
                'G', stack("thaumcraft", "greatwood_planks"),
                'A', alchemicalConstruct);

        // 神秘使工作站：金杖端 / 宏伟之木杖柄 / 金杖端
        //               魔导手册 / 奥术工作台 / 知识碎片
        arcane(
                "THAUMATURGE_WORKSTATION",
                new ItemStack(ModItems.THAUMATURGE_WORKSTATION_ITEM.get()),
                new AspectList()
                        .add(Aspect.AIR, 10)
                        .add(Aspect.FIRE, 10)
                        .add(Aspect.WATER, 10)
                        .add(Aspect.EARTH, 10)
                        .add(Aspect.ORDER, 10)
                        .add(Aspect.ENTROPY, 10),
                "ABA", "CDE",
                'A', stack("thaumcraft", "wand_cap_gold"),
                'B', stack("thaumcraft", "wand_rod_greatwood"),
                'C', stack("thaumcraft", "thaumonomicon"),
                'D', stack("thaumcraft", "arcane_workbench"),
                'E', stack("thaumcraft", "knowledge_fragment"));

        // 小型炼金台：奥术蒸馏器 / 魔导手册 / 铁桶
        //             炼金炉 / 台桌 / 闪耀之光
        arcane(
                "ALCHEMY_WORKSHOP",
                new ItemStack(ModItems.ALCHEMY_WORKSHOP_ITEM.get()),
                new AspectList()
                        .add(Aspect.AIR, 30)
                        .add(Aspect.FIRE, 30)
                        .add(Aspect.WATER, 30)
                        .add(Aspect.EARTH, 30)
                        .add(Aspect.ORDER, 30)
                        .add(Aspect.ENTROPY, 30),
                "ABC", "DEF",
                'A', stack("thaumcraft", "arcane_alembic"),
                'B', stack("thaumcraft", "thaumonomicon"),
                'C', new ItemStack(Items.BUCKET),
                'D', stack("thaumcraft", "alchemical_furnace"),
                'E', stack("thaumcraft", "table"),
                'F', stack("thaumcraft", "nitor"));

        // 机械师工作站：扳手 / 奥术石台阶 / 黄铜手部零件
        //               宏伟之树木板 / 木棍 / 宏伟之树木板
        //               神秘锭 / 神秘方块 / 神秘锭
        arcane(
                "MECHANIST_WORKSTATION",
                new ItemStack(ModItems.MECHANIST_WORKSTATION_ITEM.get()),
                new AspectList()
                        .add(Aspect.AIR, 5)
                        .add(Aspect.FIRE, 5)
                        .add(Aspect.WATER, 5)
                        .add(Aspect.EARTH, 5)
                        .add(Aspect.ORDER, 5)
                        .add(Aspect.ENTROPY, 5),
                "ABC", "DEF", "GHG",
                'A', stack("create", "wrench"),
                'B', stack("thaumcraft", "arcane_stone_slab"),
                'C', stack("create", "brass_hand"),
                'D', stack("thaumcraft", "greatwood_planks"),
                'E', new ItemStack(Items.STICK),
                'F', stack("thaumcraft", "greatwood_planks"),
                'G', stack("thaumcraft", "thaumium_ingot"),
                'H', stack("thaumcraft", "thaumium_block"));

        // 工程构材：神秘锭 / 炼金构材 / 神秘锭
        //           炼金构材 / 炼金构材 / 炼金构材
        //           神秘锭 / 神秘锭 / 神秘锭
        arcane(
                "NEW_CONSTRUCTS",
                new ItemStack(ModItems.ENGINEERING_CONSTRUCT_ITEM.get(), 4),
                new AspectList()
                        .add(Aspect.AIR, 15)
                        .add(Aspect.FIRE, 15)
                        .add(Aspect.WATER, 15)
                        .add(Aspect.EARTH, 15)
                        .add(Aspect.ORDER, 15)
                        .add(Aspect.ENTROPY, 15),
                "ABA", "CCC", "AAA",
                'A', thaumium,
                'B', alchemicalConstruct,
                'C', alchemicalConstruct);

        // 加固源质储罐：神秘锭 / 源质罐子 / 神秘锭
        //               源质罐子 / 源质缓存器 / 源质罐子
        //               神秘锭 / 神秘锭 / 神秘锭
        ItemStack essentiaJar = stack("thaumcraft", "jar_of_essentia");
        ItemStack essentiaBuffer = stack("thaumcraft", "essentia_buffer");
        arcane(
                "NEW_CONSTRUCTS",
                new ItemStack(ModItems.REINFORCED_ESSENTIA_TANK_ITEM.get()),
                new AspectList()
                        .add(Aspect.AIR, 25)
                        .add(Aspect.FIRE, 25)
                        .add(Aspect.WATER, 25)
                        .add(Aspect.EARTH, 25)
                        .add(Aspect.ORDER, 25)
                        .add(Aspect.ENTROPY, 25),
                "ABA", "BCB", "AAA",
                'A', thaumium,
                'B', essentiaJar,
                'C', essentiaBuffer);

        // 旅行者战靴：注魔祭坛，旅行者之靴 + 神秘锭×5 + 风之碎片×2 + 生鱼标签 + 羽毛
        ItemStack travelerBoots = stack("thaumcraft", "boots_traveller");
        ItemStack airShard = stack("thaumcraft", "air_shard");
        TagKey<Item> rawFish = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("c", "raw_fish"));
        ThaumcraftApi.addCraftingRecipe(new TaggedInfusionRecipe(
                "TRAVELER_BOOTS",
                new ItemStack(ModItems.TRAVELER_BOOTS.get()),
                5,
                new AspectList()
                        .add(Aspect.METAL, 24)
                        .add(Aspect.MAGIC, 16)
                        .add(Aspect.ARMOR, 16)
                        .add(Aspect.TRAVEL, 25)
                        .add(Aspect.FLIGHT, 25),
                travelerBoots,
                rawFish,
                thaumium, thaumium, thaumium, thaumium, thaumium,
                airShard, airShard, new ItemStack(Items.COD), new ItemStack(Items.FEATHER)));

        // 复用型自加热流食壶：黄铜板 / 干海带 / 黄铜板
        //                     神秘锭 / 火之碎片 / 神秘锭
        //                     黄铜板 / 神秘锭 / 黄铜板
        arcane(
                "REUSABLE_SELF_HEATING_FOOD_JAR",
                new ItemStack(ModItems.REUSABLE_SELF_HEATING_FOOD_JAR.get()),
                new AspectList()
                        .add(Aspect.AIR, 25)
                        .add(Aspect.FIRE, 25)
                        .add(Aspect.WATER, 25)
                        .add(Aspect.EARTH, 25)
                        .add(Aspect.ORDER, 25)
                        .add(Aspect.ENTROPY, 25),
                "ABA", "CDC", "ACA",
                'A', stack("create", "brass_sheet"),
                'B', new ItemStack(Items.DRIED_KELP),
                'C', thaumium,
                'D', stack("thaumcraft", "fire_shard"));

        // 奥法机械构材：一次出 2 个，六种魔力各 25 点
        //   神秘锭 / 精密构件 / 神秘锭
        //   工程构材 / 黄铜机壳 / 工程构材
        //   黄铜锭   / 精密构件 / 黄铜锭
        arcane(
                "NEW_CONSTRUCTS",
                new ItemStack(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get(), 2),
                sixPrimal(25),
                "TPT", "ECE", "BPB",
                'T', thaumium,
                'P', precisionMechanism,
                'E', new ItemStack(ModBlocks.ENGINEERING_CONSTRUCT.get()),
                'C', stack("create", "brass_casing"),
                'B', stack("create", "brass_ingot"));

        // 未调配源质分流端：六种魔力各 50 点
        //   黄铜板   / 源质缓存器 / 神秘锭
        //   源质阀门 / 黄铜机壳   / 单向源质管道
        //   神秘锭   / 限制源质管道 / 黄铜板
        arcane(
                "NEW_CONSTRUCTS",
                new ItemStack(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get()),
                sixPrimal(50),
                "SFT", "VCO", "TRS",
                'S', stack("create", "brass_sheet"),
                'F', stack("thaumcraft", "essentia_buffer"),
                'T', thaumium,
                'V', stack("thaumcraft", "essentia_valve"),
                'C', stack("create", "brass_casing"),
                'O', stack("thaumcraft", "essentia_oneway"),
                'R', stack("thaumcraft", "essentia_restrict"));

        // 矩阵枢纽：注魔祭坛（注魔位 = 符文矩阵），风险 7
        //   材料：未调配源质分流端 / (元始魔力 × 神秘方块) ×4 / 奥法机械构材
        //   源质：工艺 64、魔力 32、工具 32、机械 16、贸易 16
        ItemStack primalCharm = stack("thaumcraft", "primal_charm");
        infusion(
                "MATRIX_HUB",
                new ItemStack(ModBlocks.MATRIX_HUB.get()),
                7,
                new AspectList()
                        .add(Aspect.CRAFT, 64)
                        .add(Aspect.MAGIC, 32)
                        .add(Aspect.TOOL, 32)
                        .add(Aspect.MECHANISM, 16)
                        .add(Aspect.EXCHANGE, 16),
                stack("thaumcraft", "infusion_matrix"),
                new ItemStack(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get()),
                primalCharm, thaumiumBlock,
                primalCharm, thaumiumBlock,
                primalCharm, thaumiumBlock,
                primalCharm, thaumiumBlock,
                new ItemStack(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get()));

        // 便携式助力系统：动力外骨骼胸甲
        //   黄铜板 / 精密构件 / 黄铜板
        //   黄铜锭 / 黄铜板   / 黄铜锭
        // 奥术工作台，六种魔力各 15 点，绑定研究 PORTABLE_POWER_SYSTEM
        arcane(
                "PORTABLE_POWER_SYSTEM",
                new ItemStack(ModItems.POWER_EXOSKELETON_CHESTPLATE.get()),
                sixPrimal(15),
                "ABA", "CAC",
                'A', stack("create", "brass_sheet"),
                'B', precisionMechanism,
                'C', stack("create", "brass_ingot"));

        // 便携式助力系统：动力外骨骼护腿
        //   黄铜板 / 精密构件 / 黄铜板
        //   黄铜板 / 空       / 黄铜板
        // 奥术工作台，六种魔力各 10 点，绑定研究 PORTABLE_POWER_SYSTEM
        arcane(
                "PORTABLE_POWER_SYSTEM",
                new ItemStack(ModItems.POWER_EXOSKELETON_LEGGINGS.get()),
                sixPrimal(10),
                "ABA", "A A",
                'A', stack("create", "brass_sheet"),
                'B', precisionMechanism);

        // 便携式助力系统：动力背包
        //   精密构件 / 电子管       / 精密构件
        //   铁桶     / 神秘傀儡动力系统 / 宏伟之树木板
        //   精密构件 / 转速控制器   / 精密构件
        // 奥术工作台，六种魔力各 25 点，绑定研究 PORTABLE_POWER_SYSTEM
        arcane(
                "PORTABLE_POWER_SYSTEM",
                new ItemStack(ModItems.POWER_BACKPACK.get()),
                sixPrimal(25),
                "PEP", "BGM", "PRP",
                'P', precisionMechanism,
                'E', stack("create", "electron_tube"),
                'B', new ItemStack(Items.BUCKET),
                'G', new ItemStack(ModBlocks.MYSTERY_GOLEM_POWER.get()),
                'M', stack("thaumcraft", "greatwood_planks"),
                'R', stack("create", "rotation_speed_controller"));

        // 便携式助力系统：研究书页里的「外骨骼附加」配方预览。
        // 外骨骼附加是特殊配方（CustomRecipe），没有固定的材料列表，必须登记示例输入，
        // 神秘时代才能生成显示用的合成表页（胸甲与护腿各一个示例，书页中自动轮换）。
        ResearchRecipePageRegistry.registerNormalRecipeExamples(
                ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "exoskeleton_attach"),
                List.of(
                        CraftingInput.of(3, 3, List.of(
                                new ItemStack(ModItems.POWER_EXOSKELETON_CHESTPLATE.get()),
                                new ItemStack(Items.IRON_CHESTPLATE),
                                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)),
                        CraftingInput.of(3, 3, List.of(
                                new ItemStack(ModItems.POWER_EXOSKELETON_LEGGINGS.get()),
                                new ItemStack(Items.IRON_LEGGINGS),
                                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY))));
    }

    /** 六种原生要素各给同样的点数（奥术工作台的"魔力需求"）。 */
    private static AspectList sixPrimal(int amount) {
        return new AspectList()
                .add(Aspect.AIR, amount)
                .add(Aspect.FIRE, amount)
                .add(Aspect.WATER, amount)
                .add(Aspect.EARTH, amount)
                .add(Aspect.ORDER, amount)
                .add(Aspect.ENTROPY, amount);
    }

    /** 书页居中显示（图案补到 3 格宽），合成时仍允许左右平移。 */
    private static void centered(String research, ItemStack output, AspectList aspects,
                                 int innerWidth, int innerHeight, Object... paddedRecipe) {
        if (hasMissing(research, output, paddedRecipe)) {
            return;
        }
        // 本体 0.6.0 起 getCraftingRecipes() 是只读视图，往里 add 会抛 UnsupportedOperationException
        ThaumcraftApi.addCraftingRecipe(new CenteredArcaneRecipe(research, output, aspects, innerWidth, innerHeight, paddedRecipe));
    }

    /** 奥术工作台配方；材料或产物缺失时跳过注册。 */
    private static void arcane(String research, ItemStack output, AspectList aspects, Object... recipe) {
        if (hasMissing(research, output, recipe)) {
            return;
        }
        ThaumcraftApi.addArcaneCraftingRecipe(research, output, aspects, recipe);
    }

    /** 注魔祭坛配方；材料或产物缺失时跳过注册。 */
    private static void infusion(String research, ItemStack output, int instability, AspectList aspects,
                                 ItemStack central, ItemStack... components) {
        if (hasMissing(research, output, central) || hasMissing(research, output, (Object[]) components)) {
            return;
        }
        ThaumcraftApi.addInfusionCraftingRecipe(research, output, instability, aspects, central, components);
    }

    /** 检查产物与配方里的 ItemStack 是否为空（通常是物品 ID 不存在）。 */
    private static boolean hasMissing(String research, ItemStack output, Object... parts) {
        boolean missing = output.isEmpty();
        for (Object part : parts) {
            if (part instanceof ItemStack stack && stack.isEmpty()) {
                missing = true;
            }
        }
        if (missing) {
            LOGGER.error("配方 {} 的材料或产物缺失，已跳过注册", research);
        }
        return missing;
    }

    /** 与本体 {@link thaumcraft.api.crafting.InfusionRecipe#wildcard} 一致：只比对物品类型，忽略耐久。 */
    private static ItemStack wildcard(String namespace, String path) {
        Item item = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(Items.AIR);
        if (item == Items.AIR) {
            LOGGER.error("找不到可损耗物品 {}:{}，相关配方将不会注册", namespace, path);
            return ItemStack.EMPTY;
        }
        return thaumcraft.api.crafting.InfusionRecipe.wildcard(item);
    }

    private static ItemStack wildcard(Item item) {
        return thaumcraft.api.crafting.InfusionRecipe.wildcard(item);
    }

    private static ItemStack stack(String namespace, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
        if (item == Items.AIR) {
            LOGGER.error("找不到配方物品 {}，相关配方将不会注册", id);
            return ItemStack.EMPTY;
        }
        return new ItemStack(item);
    }
}
