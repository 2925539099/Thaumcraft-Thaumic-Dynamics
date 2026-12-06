package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import thaumcraft.client.renderers.item.ItemRenderTuning;

/**
 * 矩阵枢纽的物品形态（物品栏、手持、掉地）。
 *
 * <p>变换链与原版符文矩阵的 {@code InfusionMatrixItemRenderer} 完全一致：
 * {@code ItemRenderTuning.apply} → 平移到方块中心 → {@code LegacyBlockItemTransforms}
 * → 平移回方块空间 → 绘制矩阵。原版的 {@code LegacyBlockItemTransforms} 是包私有类，
 * 无法直接调用，这里按反编译结果原样复刻。</p>
 */
public final class MatrixHubItemRenderer extends BlockEntityWithoutLevelRenderer {

    public MatrixHubItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        poseStack.pushPose();
        // 原版允许通过 thaumcraft-item-render-tuning.json 微调物品姿态；没有对应
        // profile 时它是空操作，这里照原版调用，行为随整合包配置走。
        ItemRenderTuning.apply(stack, context, poseStack);
        poseStack.translate(0.5F, 0.5F, 0.5F);
        applyLegacyTransforms(context, poseStack);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        MatrixHubRenderer.renderItem(poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    /** 原版 thaumcraft.client.renderers.item.LegacyBlockItemTransforms 的复刻。 */
    private static void applyLegacyTransforms(ItemDisplayContext context, PoseStack poseStack) {
        switch (context) {
            case GUI -> {
                poseStack.mulPose(Axis.XP.rotationDegrees(30.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(225.0F));
                poseStack.scale(0.625F, 0.625F, 0.625F);
            }
            case GROUND -> {
                poseStack.translate(0.0F, 0.1875F, 0.0F);
                poseStack.scale(0.25F, 0.25F, 0.25F);
            }
            case FIXED -> poseStack.scale(0.5F, 0.5F, 0.5F);
            case FIRST_PERSON_RIGHT_HAND -> {
                poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
                poseStack.scale(0.4F, 0.4F, 0.4F);
            }
            case FIRST_PERSON_LEFT_HAND -> {
                poseStack.mulPose(Axis.YP.rotationDegrees(225.0F));
                poseStack.scale(0.4F, 0.4F, 0.4F);
            }
            case THIRD_PERSON_RIGHT_HAND -> {
                poseStack.translate(0.0F, 0.15625F, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(75.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
                poseStack.scale(0.375F, 0.375F, 0.375F);
            }
            case THIRD_PERSON_LEFT_HAND -> {
                poseStack.translate(0.0F, 0.15625F, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(75.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(225.0F));
                poseStack.scale(0.375F, 0.375F, 0.375F);
            }
            default -> {
                // NONE / HEAD / 其它上下文：原版也不做任何变换
            }
        }
    }
}
