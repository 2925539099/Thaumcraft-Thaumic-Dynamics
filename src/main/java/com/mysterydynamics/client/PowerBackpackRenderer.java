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
        // 玩家模型整条渲染链带 scale(-1,-1,1)：pose 的 +y 在游戏里朝下，直接把方块模型画进去会上下颠倒，
        // 且 y 取负会把背包顶到头部上方。这里先用 y 轴镜像把方块模型翻正（+y 朝上），
        // 再平移到躯干背后：body 枢轴在肩线，躯干向下延伸 0.75 格（世界 y 0 ~ -0.75）。
        // 平移量在镜像之后生效：localY = -translateY - modelY/16，模型 y 13..24 落在
        // 肩下 0.04 ~ 0.73 格 → 正好覆盖整个后背；z-9/16 让背包贴在躯干背面（+z 为背后）。
        poseStack.scale(1.0F, -1.0F, 1.0F);
        poseStack.translate(-0.5D, -1.54D, -9.0D / 16.0D);
        SuperByteBuffer buffer = CachedBuffers.partial(PowerBackpackModels.BACKPACK, Blocks.AIR.defaultBlockState());
        buffer.light(packedLight).overlay(OverlayTexture.NO_OVERLAY)
                .renderInto(poseStack, bufferSource.getBuffer(RenderType.cutoutMipped()));
        poseStack.popPose();
    }
}
