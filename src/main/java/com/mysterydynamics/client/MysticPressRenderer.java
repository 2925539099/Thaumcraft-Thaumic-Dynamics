package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mysterydynamics.block.MysticPressBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** 神秘冲压机渲染：基座 + 按真实转速转向旋转的传动轴 + 原版下压曲线的冲头。 */
public class MysticPressRenderer implements BlockEntityRenderer<MysticPressBlockEntity> {

    public MysticPressRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MysticPressBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                       int light, int overlay) {
        Direction facing = be.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        ms.pushPose();
        ms.translate(0.5D, 0.0D, 0.5D);
        ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        ms.translate(-0.5D, 0.0D, -0.5D);

        var vc = buffer.getBuffer(RenderType.cutoutMipped());
        CachedBuffers.partial(MysticPressModels.BASE, be.getBlockState())
                .light(light).overlay(overlay).renderInto(ms, vc);

        SuperByteBuffer shaft = CachedBuffers.partial(MysticPressModels.SHAFT, be.getBlockState());
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), Direction.Axis.Z);
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, be, Direction.Axis.Z, angle, light);
        shaft.renderInto(ms, vc);

        float offset = be.getRenderedHeadOffset(partialTicks) * be.mode.headOffset;
        ms.translate(0.0D, -offset, 0.0D);
        CachedBuffers.partial(MysticPressModels.HEAD, be.getBlockState())
                .light(light).overlay(overlay).renderInto(ms, vc);
        ms.popPose();
    }
}
