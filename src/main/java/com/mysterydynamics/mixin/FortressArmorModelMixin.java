package com.mysterydynamics.mixin;

import com.mysterydynamics.MysteryDynamics;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thaumcraft.client.renderers.models.gear.FortressArmorModel;

/**
 * 神秘要塞甲胄的胸铠或护腿附加了动力外骨骼后，不再渲染完整形态的背部卷轴与魔导手册
 * （即 FortressArmorModel 里的 Scroll / Book 部件），避免与动力外骨骼 / 动力背包背部的模型重叠。
 *
 * <p>判定条件：穿戴者胸甲栏或护腿栏的护甲带有 {@code mystery_dynamics:exoskeleton_attached} 组件。
 * 卷轴与魔导手册由胸甲槽位的模型渲染（护腿槽位不渲染这两个部件），因此只在配置胸甲槽位时隐藏。</p>
 */
@Mixin(FortressArmorModel.class)
public abstract class FortressArmorModelMixin {

    @Shadow
    @Final
    private ModelPart scroll;

    @Shadow
    @Final
    private ModelPart book;

    @Inject(method = "configure", at = @At("RETURN"))
    private void mysterydynamics$hideBackAccessories(LivingEntity wearer, ItemStack stack, EquipmentSlot slot,
                                                     CallbackInfo ci) {
        if (slot != EquipmentSlot.CHEST) {
            return;
        }
        if (hasExoskeletonAttached(wearer.getItemBySlot(EquipmentSlot.CHEST))
                || hasExoskeletonAttached(wearer.getItemBySlot(EquipmentSlot.LEGS))) {
            this.scroll.visible = false;
            this.book.visible = false;
        }
    }

    private static boolean hasExoskeletonAttached(ItemStack stack) {
        return !stack.isEmpty()
                && Boolean.TRUE.equals(stack.get(MysteryDynamics.EXOSKELETON_ATTACHED.get()));
    }
}
