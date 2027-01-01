package com.mysterydynamics.item;

import com.mysterydynamics.ModItems;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 工作台无序合成：动力外骨骼胸甲 + 任意胸甲，或 动力外骨骼护腿 + 任意护腿 → 目标护甲（保留原有全部数据）附加「已添加动力外骨骼」。
 * 外骨骼本身被消耗；已经是外骨骼的装备不能作为目标。
 */
public class ExoskeletonAttachRecipe extends CustomRecipe {

    public ExoskeletonAttachRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static boolean isExoskeleton(ItemStack stack) {
        return stack.is(ModItems.POWER_EXOSKELETON_CHESTPLATE.get())
                || stack.is(ModItems.POWER_EXOSKELETON_LEGGINGS.get());
    }

    /** 可作为附加目标的护甲：任意胸甲 / 护腿（不是外骨骼本身、且还没有附加外骨骼）。 */
    private static boolean isTargetArmor(ItemStack stack) {
        if (stack.isEmpty() || isExoskeleton(stack)) {
            return false;
        }
        if (stack.getOrDefault(MysteryDynamics.EXOSKELETON_ATTACHED.get(), Boolean.FALSE)) {
            return false;
        }
        if (!(stack.getItem() instanceof ArmorItem armor)) {
            return false;
        }
        return armor.getType() == ArmorItem.Type.CHESTPLATE || armor.getType() == ArmorItem.Type.LEGGINGS;
    }

    private static boolean typesMatch(ItemStack exo, ItemStack armor) {
        if (!(armor.getItem() instanceof ArmorItem armorItem)) {
            return false;
        }
        if (exo.is(ModItems.POWER_EXOSKELETON_CHESTPLATE.get())) {
            return armorItem.getType() == ArmorItem.Type.CHESTPLATE;
        }
        if (exo.is(ModItems.POWER_EXOSKELETON_LEGGINGS.get())) {
            return armorItem.getType() == ArmorItem.Type.LEGGINGS;
        }
        return false;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack exo = ItemStack.EMPTY;
        ItemStack armor = ItemStack.EMPTY;
        int filled = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            filled++;
            if (isExoskeleton(stack)) {
                if (!exo.isEmpty()) {
                    return false;
                }
                exo = stack;
            } else if (isTargetArmor(stack)) {
                if (!armor.isEmpty()) {
                    return false;
                }
                armor = stack;
            } else {
                return false;
            }
        }
        return filled == 2 && !exo.isEmpty() && !armor.isEmpty() && typesMatch(exo, armor);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (isTargetArmor(stack)) {
                ItemStack result = stack.copyWithCount(1);
                result.set(MysteryDynamics.EXOSKELETON_ATTACHED.get(), Boolean.TRUE);
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return com.mysterydynamics.ModRecipes.EXOSKELETON_ATTACH_SERIALIZER.get();
    }
}
