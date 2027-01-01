package com.mysterydynamics.item;

import com.mysterydynamics.ModItems;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 工作台无序合成（只放一件已附加外骨骼的胸甲/护腿）：取出外骨骼。
 * 输出为去掉附加标记的原护甲，外骨骼作为合成剩余物返还到背包/掉落。
 */
public class ExoskeletonDetachRecipe extends CustomRecipe {

    public ExoskeletonDetachRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static boolean isAttachedArmor(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armor)) {
            return false;
        }
        if (armor.getType() != ArmorItem.Type.CHESTPLATE && armor.getType() != ArmorItem.Type.LEGGINGS) {
            return false;
        }
        return stack.getOrDefault(MysteryDynamics.EXOSKELETON_ATTACHED.get(), Boolean.FALSE);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!found.isEmpty() || !isAttachedArmor(stack)) {
                return false;
            }
            found = stack;
        }
        return !found.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (isAttachedArmor(stack)) {
                ItemStack result = stack.copyWithCount(1);
                result.remove(MysteryDynamics.EXOSKELETON_ATTACHED.get());
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 取出外骨骼：按护甲部位返还胸甲 / 护腿外骨骼。 */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (isAttachedArmor(stack) && stack.getItem() instanceof ArmorItem armor) {
                if (armor.getType() == ArmorItem.Type.CHESTPLATE) {
                    remaining.set(i, new ItemStack(ModItems.POWER_EXOSKELETON_CHESTPLATE.get()));
                } else if (armor.getType() == ArmorItem.Type.LEGGINGS) {
                    remaining.set(i, new ItemStack(ModItems.POWER_EXOSKELETON_LEGGINGS.get()));
                }
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return com.mysterydynamics.ModRecipes.EXOSKELETON_DETACH_SERIALIZER.get();
    }
}
