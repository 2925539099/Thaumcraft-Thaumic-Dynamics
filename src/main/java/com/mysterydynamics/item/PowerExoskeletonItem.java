package com.mysterydynamics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * 动力外骨骼护甲（胸甲 / 护腿）：本身没有护甲属性，装备动力背包后由 {@link ExoskeletonMechanics} 激活效果。
 */
public class PowerExoskeletonItem extends ArmorItem {

    private final String tooltipKey;

    public PowerExoskeletonItem(Holder<ArmorMaterial> material, Type type, Item.Properties properties, String tooltipKey) {
        super(material, type, properties);
        this.tooltipKey = tooltipKey;
    }

    /** 无护甲属性：不提供护甲值 / 盔甲韧性 / 击退抗性修饰。 */
    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ItemAttributeModifiers.builder().build();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.mystery_dynamics.power_exoskeleton.requires")
                .withStyle(ChatFormatting.GOLD));
    }
}
