package com.mysterydynamics.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * 动力外骨骼护甲（胸甲 / 护腿）：本身没有护甲属性，装备动力背包后由 {@link ExoskeletonMechanics} 激活效果。
 */
public class PowerExoskeletonItem extends ArmorItem {

    public PowerExoskeletonItem(Holder<ArmorMaterial> material, Type type, Item.Properties properties) {
        super(material, type, properties);
    }

    /** 无护甲属性：不提供护甲值 / 盔甲韧性 / 击退抗性修饰。 */
    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ItemAttributeModifiers.builder().build();
    }
}
