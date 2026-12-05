package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.mysterydynamics.MysteryDynamics;

/** 矩阵枢纽物品预览，复用世界渲染器的静态 BASE 部分。 */
public final class MatrixHubItemRenderer extends BlockEntityWithoutLevelRenderer {

    public MatrixHubItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        boolean reversed = stack.is(MysteryDynamics.MATRIX_HUB_REVERSED_ITEM.get());
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float scale = context == ItemDisplayContext.GUI ? 0.72F : 0.85F;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        MatrixHubRenderer.renderItem(poseStack, buffer, packedLight, reversed);
        poseStack.popPose();
    }
}
