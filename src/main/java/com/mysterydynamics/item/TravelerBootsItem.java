package com.mysterydynamics.item;
import com.mysterydynamics.ModItems;

import com.mysterydynamics.MysteryDynamics;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import thaumcraft.api.IRepairable;
import thaumcraft.common.items.TCItemBehaviors;

/**
 * 旅行者战靴：神秘要塞甲胄套装第四件，同时继承旅行者之靴的移动机制。
 * 继承 TC 的 TravellerBootsItem，使原版旅行者靴的 tick、跳跃、水中移动等逻辑直接生效。
 */
public class TravelerBootsItem extends TCItemBehaviors.TravellerBootsItem implements IRepairable {

    private static final ResourceLocation ARMOR_MODIFIER =
            ResourceLocation.fromNamespaceAndPath("mystery_dynamics", "traveler_boots_armor");

    public TravelerBootsItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public Holder<ArmorMaterial> getMaterial() {
        return ModItems.TRAVELER_BOOTS_MATERIAL;
    }

    /**
     * 铁砧修复按本物品自己的材料（神秘锭）判定。
     *
     * <p>原版 {@code ArmorItem.isValidRepairItem} 读的是父类构造时写死的私有材料字段（旅行者之靴，修复材料为空），
     * 只覆写 {@link #getMaterial()} 不会影响它，所以以前战靴放进铁砧配神秘锭没有结果。</p>
     */
    @Override
    public boolean isValidRepairItem(net.minecraft.world.item.ItemStack stack,
                                     net.minecraft.world.item.ItemStack repairCandidate) {
        return getMaterial().value().repairIngredient().get().test(repairCandidate);
    }

    @Override
    public int getDefense() {
        return 3;
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR,
                        new AttributeModifier(ARMOR_MODIFIER, 3.0D,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.FEET)
                .add(Attributes.ARMOR_TOUGHNESS,
                        new AttributeModifier(ARMOR_MODIFIER.withSuffix("_toughness"), 0.0D,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.FEET)
                .build();
    }
}
