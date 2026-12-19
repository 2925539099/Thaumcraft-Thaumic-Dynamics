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
        ms.translate(0.0D, be.headOffsetPixels(partialTicks) / 16.0D, 0.0D);
        SuperByteBuffer head = CachedBuffers.partial(ArcaneHydraulicPressModels.HEAD, be.getBlockState());
        head.light(light).overlay(overlay).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
        ms.popPose();
    }
}
