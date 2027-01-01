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
        // 玩家渲染链整体带 scale(-1,-1,1)，pose 的 +y 朝下、+x 朝左。
        // 这里必须用同一个 (-1,-1,1)（即绕 Z 轴转 180°，行列式 +1 的正常旋转）抵消：
        //  - x、y 同时取反后，方块模型在世界里 x 不再被镜像、y 正立，背面剔除绕序也保持正确；
        //  - 只翻 y（1,-1,1）是镜像反射，会让贴图左右反过来且面剔除反向，导致材质显示错乱。
        // 再平移：local = -(model/16 + t)，世界坐标 world = model/16 + t（相对 body 枢轴，肩线）。
        // 模型 x 2..14 → 居中 ±0.375 格；y 13..24 → 世界高度 -0.04 ~ -0.73 格（肩下到腰）；
        // z 11..16 → +0.125 ~ +0.4375 格（+z 为背后，紧贴躯干背面）。
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(-0.5D, -1.54D, -9.0D / 16.0D);
        SuperByteBuffer buffer = CachedBuffers.partial(PowerBackpackModels.BACKPACK, Blocks.AIR.defaultBlockState());
        buffer.light(packedLight).overlay(OverlayTexture.NO_OVERLAY)
                .renderInto(poseStack, bufferSource.getBuffer(RenderType.cutoutMipped()));
        poseStack.popPose();
    }
}
