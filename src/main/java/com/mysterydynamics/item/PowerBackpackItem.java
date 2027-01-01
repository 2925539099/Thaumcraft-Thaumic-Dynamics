package com.mysterydynamics.item;

import com.mysterydynamics.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * 动力背包：胸甲类装备（胸甲栏），同时可作为 Curios 饰品装备在背部槽位（back）。
 */
public class PowerBackpackItem extends ArmorItem implements ICurioItem {

    public PowerBackpackItem(Item.Properties properties) {
        super(ModItems.POWER_BACKPACK_MATERIAL, Type.CHESTPLATE, properties);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "back".equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return canEquip(slotContext, stack);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mystery_dynamics.power_backpack")
                .withStyle(ChatFormatting.GRAY));
    }
}
