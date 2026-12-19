package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** 奥法液压机渲染：固定基座（两格高）+ 上下运动的冲头。 */
public class ArcaneHydraulicPressRenderer implements BlockEntityRenderer<ArcaneHydraulicPressBlockEntity> {

    public ArcaneHydraulicPressRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ArcaneHydraulicPressBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                       int light, int overlay) {
        Direction facing = be.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        ms.pushPose();
        ms.translate(0.5D, 0.0D, 0.5D);
        ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        ms.translate(-0.5D, 0.0D, -0.5D);
        SuperByteBuffer base = CachedBuffers.partial(ArcaneHydraulicPressModels.BASE, be.getBlockState());
        base.light(light).overlay(overlay).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        // 原版 PressRenderer：收回位置为 0，下压时向下平移 renderedHeadOffset * mode.headOffset 格
        float offset = be.getRenderedHeadOffset(partialTicks) * be.mode.headOffset;
        // 传动轴：绕自身轴线（模型局部 Z）按转速旋转
        float angle = (be.getLevel() == null ? 0.0F : (be.getLevel().getGameTime() + partialTicks) * be.getSpeed() * 0.3F);
        ms.pushPose();
        ms.translate(0.5D, 0.5D, 0.5D);
        ms.mulPose(Axis.ZP.rotationDegrees(angle));
        ms.translate(-0.5D, -0.5D, -0.5D);
        CachedBuffers.partial(ArcaneHydraulicPressModels.SHAFT, be.getBlockState()).light(light).overlay(overlay)
                .renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        ms.popPose();
        ms.translate(0.0D, -offset, 0.0D);
        SuperByteBuffer head = CachedBuffers.partial(ArcaneHydraulicPressModels.HEAD, be.getBlockState());
        head.light(light).overlay(overlay).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        ms.popPose();
    }
}
