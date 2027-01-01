package com.mysterydynamics.mixin;

import com.mysterydynamics.MysteryDynamics;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.client.renderers.models.gear.RobeArmorClientItemExtensions;
import thaumcraft.client.renderers.models.gear.RobeArmorModel;

/**
 * 虚空神秘使法袍（Style.VOID）的胸铠或护腿附加了动力外骨骼后，不再渲染背部卷轴与魔导手册
 * （RobeArmorModel 的 Scroll / Book 部件），与神秘要塞甲胄的处理保持一致。
 *
 * <p>只有虚空神秘使法袍使用 {@code Style.VOID} 的模型扩展（兜帽、法袍、护腿）；卷轴与魔导手册
 * 仅由胸甲槽位的模型渲染，因此只在配置胸甲槽位时隐藏。</p>
 */
@Mixin(RobeArmorClientItemExtensions.class)
public abstract class RobeArmorClientItemExtensionsMixin {

    @Shadow
    @Final
    private RobeArmorClientItemExtensions.Style style;

    @Inject(method = "getHumanoidArmorModel", at = @At("RETURN"))
    private void mysterydynamics$hideVoidRobeBackAccessories(LivingEntity livingEntity, ItemStack itemStack,
                                                             EquipmentSlot equipmentSlot, HumanoidModel<?> original,
                                                             CallbackInfoReturnable<HumanoidModel<?>> cir) {
        if (this.style != RobeArmorClientItemExtensions.Style.VOID) {
            return;
        }
        if (equipmentSlot != EquipmentSlot.CHEST) {
            return;
        }
        if (!(cir.getReturnValue() instanceof RobeArmorModel model)) {
            return;
        }
        if (hasExoskeletonAttached(livingEntity.getItemBySlot(EquipmentSlot.CHEST))
                || hasExoskeletonAttached(livingEntity.getItemBySlot(EquipmentSlot.LEGS))) {
            model.body.getChild("Scroll").visible = false;
            model.body.getChild("Book").visible = false;
        }
    }

    private static boolean hasExoskeletonAttached(ItemStack stack) {
        return !stack.isEmpty()
                && Boolean.TRUE.equals(stack.get(MysteryDynamics.EXOSKELETON_ATTACHED.get()));
    }
}
