package com.mysterydynamics.compat;

import com.mysterydynamics.MysteryDynamics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * 本模组全部物品的源质含量（供扫描 / JEI 源质显示 / 炼金等使用）。
 * 通过本体公开 API {@link ThaumcraftApi#registerObjectTag(Item, AspectList)} 登记，
 * 是本体 0.7.1 中附加模组登记物品源质的标准入口。
 */
public final class ItemAspects {

    private static final Logger LOGGER = LogUtils.getLogger();

    private ItemAspects() {
    }

    public static void register() {
        tag("straw_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.MOTION, 6)
                        .add(Aspect.MAGIC, 4)
                        .add(Aspect.PLANT, 4)
                        .add(Aspect.TREE, 2));
        tag("wood_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 5)
                        .add(Aspect.TREE, 8));
        tag("flesh_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 5)
                        .add(Aspect.FLESH, 6)
                        .add(Aspect.LIFE, 4));
        tag("clay_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 5)
                        .add(Aspect.EARTH, 8));
        tag("tallow_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 5)
                        .add(Aspect.FLESH, 6)
                        .add(Aspect.HUNGER, 2));
        tag("stone_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 5)
                        .add(Aspect.EARTH, 10));
        tag("iron_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 12)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.MAGIC, 6)
                        .add(Aspect.METAL, 12));
        tag("mystery_golem_power", new AspectList()
                        .add(Aspect.MECHANISM, 14)
                        .add(Aspect.MOTION, 10)
                        .add(Aspect.MAGIC, 10)
                        .add(Aspect.METAL, 10)
                        .add(Aspect.AURA, 4));
        tag("golem_power_frame", new AspectList()
                        .add(Aspect.MECHANISM, 4)
                        .add(Aspect.TOOL, 2)
                        .add(Aspect.ORDER, 2)
                        .add(Aspect.MAGIC, 2));
        tag("redstone_engine", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.ENERGY, 8)
                        .add(Aspect.MAGIC, 4)
                        .add(Aspect.METAL, 4));
        tag("infernal_boiler", new AspectList()
                        .add(Aspect.MECHANISM, 12)
                        .add(Aspect.FIRE, 12)
                        .add(Aspect.ENERGY, 8)
                        .add(Aspect.METAL, 8)
                        .add(Aspect.MAGIC, 4));
        tag("infernal_boiler_face", new AspectList()
                        .add(Aspect.MECHANISM, 4)
                        .add(Aspect.FIRE, 4)
                        .add(Aspect.CRYSTAL, 4)
                        .add(Aspect.METAL, 4));
        tag("matrix_hub", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MAGIC, 12)
                        .add(Aspect.METAL, 8)
                        .add(Aspect.AURA, 8)
                        .add(Aspect.MOTION, 4)
                        .add(Aspect.ORDER, 4));
        tag("arcane_turbine", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.ENERGY, 6)
                        .add(Aspect.MAGIC, 6)
                        .add(Aspect.METAL, 6));
        tag("mechanist_workstation", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.CRAFT, 8)
                        .add(Aspect.TOOL, 8)
                        .add(Aspect.TREE, 4)
                        .add(Aspect.METAL, 4));
        tag("alchemy_workshop", new AspectList()
                        .add(Aspect.CRAFT, 8)
                        .add(Aspect.TOOL, 8)
                        .add(Aspect.WATER, 6)
                        .add(Aspect.METAL, 4)
                        .add(Aspect.TREE, 4));
        tag("thaumaturge_workstation", new AspectList()
                        .add(Aspect.CRAFT, 8)
                        .add(Aspect.TOOL, 8)
                        .add(Aspect.MAGIC, 8)
                        .add(Aspect.MIND, 6)
                        .add(Aspect.TREE, 4));
        tag("engineering_construct", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.METAL, 6)
                        .add(Aspect.CRAFT, 4)
                        .add(Aspect.TOOL, 2));
        tag("arcane_mechanical_construct", new AspectList()
                        .add(Aspect.MECHANISM, 10)
                        .add(Aspect.MAGIC, 6)
                        .add(Aspect.METAL, 6)
                        .add(Aspect.CRAFT, 4)
                        .add(Aspect.CRYSTAL, 2));
        tag("untuned_essentia_splitter", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.CRYSTAL, 6)
                        .add(Aspect.EXCHANGE, 6)
                        .add(Aspect.MAGIC, 4));
        tag("reinforced_essentia_tank", new AspectList()
                        .add(Aspect.MECHANISM, 6)
                        .add(Aspect.CRYSTAL, 6)
                        .add(Aspect.METAL, 4)
                        .add(Aspect.ARMOR, 4)
                        .add(Aspect.VOID, 4));
        tag("revealing_engineer_goggles", new AspectList()
                        .add(Aspect.TOOL, 6)
                        .add(Aspect.SENSES, 8)
                        .add(Aspect.LIGHT, 4)
                        .add(Aspect.METAL, 4)
                        .add(Aspect.MIND, 4)
                        .add(Aspect.CRYSTAL, 4));
        tag("neriids_protection", new AspectList()
                        .add(Aspect.ARMOR, 8)
                        .add(Aspect.WATER, 8)
                        .add(Aspect.FLESH, 4)
                        .add(Aspect.MAGIC, 6)
                        .add(Aspect.TOOL, 4));
        tag("traveler_boots", new AspectList()
                        .add(Aspect.ARMOR, 6)
                        .add(Aspect.CLOTH, 6)
                        .add(Aspect.MOTION, 6)
                        .add(Aspect.FLIGHT, 4)
                        .add(Aspect.TOOL, 4));
        tag("reusable_self_heating_food_jar", new AspectList()
                        .add(Aspect.TOOL, 6)
                        .add(Aspect.HUNGER, 6)
                        .add(Aspect.LIFE, 6)
                        .add(Aspect.FLESH, 4)
                        .add(Aspect.FIRE, 4)
                        .add(Aspect.VOID, 2));
        tag("high_pressure_launcher", new AspectList()
                        .add(Aspect.WEAPON, 10)
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.ENERGY, 6)
                        .add(Aspect.AIR, 6)
                        .add(Aspect.TOOL, 4)
                        .add(Aspect.METAL, 4));
        tag("pencil", new AspectList()
                        .add(Aspect.TOOL, 4)
                        .add(Aspect.MIND, 4)
                        .add(Aspect.TREE, 4)
                        .add(Aspect.METAL, 2));
        tag("alchemical_brass_ingot", new AspectList()
                        .add(Aspect.METAL, 8)
                        .add(Aspect.EXCHANGE, 4)
                        .add(Aspect.TOOL, 2));
        tag("mystic_press", new AspectList()
                        .add(Aspect.MECHANISM, 12)
                        .add(Aspect.METAL, 8)
                        .add(Aspect.MOTION, 6)
                        .add(Aspect.CRAFT, 6)
                        .add(Aspect.MAGIC, 4));
        tag("arcane_hydraulic_press", new AspectList()
                        .add(Aspect.MECHANISM, 16)
                        .add(Aspect.METAL, 10)
                        .add(Aspect.MOTION, 8)
                        .add(Aspect.ENERGY, 8)
                        .add(Aspect.MAGIC, 8)
                        .add(Aspect.WATER, 4)
                        .add(Aspect.CRAFT, 4));
        tag("power_backpack", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.METAL, 6)
                        .add(Aspect.ARMOR, 6)
                        .add(Aspect.MOTION, 4)
                        .add(Aspect.MAGIC, 2));
        tag("power_exoskeleton_chestplate", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.METAL, 8)
                        .add(Aspect.ARMOR, 4)
                        .add(Aspect.MOTION, 4));
        tag("power_exoskeleton_leggings", new AspectList()
                        .add(Aspect.MECHANISM, 8)
                        .add(Aspect.METAL, 6)
                        .add(Aspect.ARMOR, 4)
                        .add(Aspect.MOTION, 6));
    }

    private static void tag(String path, AspectList aspects) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, path);
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            LOGGER.error("物品 {} 不存在，跳过其源质登记", id);
            return;
        }
        ThaumcraftApi.registerObjectTag(item, aspects);
    }
}
