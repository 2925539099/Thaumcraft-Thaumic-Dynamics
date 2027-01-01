package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mysterydynamics.ModItems;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** 动力背包穿戴渲染：把背包模型挂在玩家躯干（body）部位背后，随潜行/身体动作一起动。 */
public final class PowerBackpackRenderer {

    private PowerBackpackRenderer() {
    }

    public static boolean wearing(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(ModItems.POWER_BACKPACK.get());
    }

    public static void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, HumanoidModel<?> parent) {
        poseStack.pushPose();
        parent.body.translateAndRotate(poseStack);
        // 模型按玩家皮肤坐标绘制（x 2..14 居中 8；y 13..24 对应躯干高度；z 11..16 在背后），
        // 换算到 body 枢轴坐标：x-8、y-24、z-9。
        poseStack.translate(-0.5D, -1.5D, -9.0D / 16.0D);
        SuperByteBuffer buffer = CachedBuffers.partial(PowerBackpackModels.BACKPACK, Blocks.AIR.defaultBlockState());
        buffer.light(packedLight).overlay(OverlayTexture.NO_OVERLAY)
                .renderInto(poseStack, bufferSource.getBuffer(RenderType.cutoutMipped()));
        poseStack.popPose();
    }
}
