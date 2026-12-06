package com.mysterydynamics.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 取神秘时代物品的小工具（缺物品时返回空栈，不抛异常）。 */
final class ThaumcraftItems {

    private ThaumcraftItems() {
    }

    static ItemStack stack(String path) {
        Item item = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath("thaumcraft", path)).orElse(Items.AIR);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    static ItemStack pedestal() {
        // 原版物品 id 是 infusion_pedestal，不是 pedestal
        return stack("infusion_pedestal");
    }
}
