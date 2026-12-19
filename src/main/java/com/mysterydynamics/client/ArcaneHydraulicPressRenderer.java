package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mysterydynamics.block.ArcaneHydraulicPressBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** 奥法液压机渲染：固定基座（两格高）+ 按真实转速转向旋转的传动轴 + 上下运动的冲头。 */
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

        var vc = buffer.getBuffer(RenderType.cutoutMipped());
        CachedBuffers.partial(ArcaneHydraulicPressModels.BASE, be.getBlockState())
                .light(light).overlay(overlay).renderInto(ms, vc);

        // 传动轴：直接套用 Create 动能方块的标准旋转（动画时钟取渲染时间，符号取网络同步的转速，含位置偏移）
        SuperByteBuffer shaft = CachedBuffers.partial(ArcaneHydraulicPressModels.SHAFT, be.getBlockState());
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), Direction.Axis.Z);
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, be, Direction.Axis.Z, angle, light);
        shaft.renderInto(ms, vc);

        // 冲头：原版 PressRenderer 的下压曲线
        float offset = be.getRenderedHeadOffset(partialTicks) * be.mode.headOffset;
        ms.translate(0.0D, -offset, 0.0D);
        CachedBuffers.partial(ArcaneHydraulicPressModels.HEAD, be.getBlockState())
                .light(light).overlay(overlay).renderInto(ms, vc);
        ms.popPose();
    }
}
