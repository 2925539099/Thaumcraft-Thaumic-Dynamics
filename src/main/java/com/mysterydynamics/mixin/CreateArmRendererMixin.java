package com.mysterydynamics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mysterydynamics.compat.create.RevealGogglesClient;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.MultiBufferSource;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 动力臂渲染：挂了揭示护目镜就换成对应外观的爪部模型（有无护目镜的基线都替换）。 */
@Mixin(ArmRenderer.class)
public abstract class CreateArmRendererMixin {

    @Unique
    private static final ThreadLocal<ArmBlockEntity> MYSTERYDYNAMICS_ARM = new ThreadLocal<>();

    @Inject(method = "renderSafe", at = @At("HEAD"), require = 0)
    private void mysterydynamics$captureArm(ArmBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer,
                                            int light, int overlay, CallbackInfo ci) {
        MYSTERYDYNAMICS_ARM.set(be);
    }

    @Inject(method = "renderSafe", at = @At("RETURN"), require = 0)
    private void mysterydynamics$releaseArm(ArmBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer,
                                            int light, int overlay, CallbackInfo ci) {
        MYSTERYDYNAMICS_ARM.remove();
    }

    @ModifyExpressionValue(method = "renderArm", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;ARM_CLAW_BASE_GOGGLES:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$swapClawWithGoggles(PartialModel original) {
        PartialModel ours = mysterydynamics$claw();
        return ours != null ? ours : original;
    }

    @ModifyExpressionValue(method = "renderArm", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;ARM_CLAW_BASE:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$swapClawPlain(PartialModel original) {
        PartialModel ours = mysterydynamics$claw();
        return ours != null ? ours : original;
    }

    @Unique
    private static PartialModel mysterydynamics$claw() {
        ArmBlockEntity be = MYSTERYDYNAMICS_ARM.get();
        if (be instanceof RevealGogglesHolder holder && holder.md$revealSuffix() != null) {
            return RevealGogglesClient.arm(holder.md$revealSuffix());
        }
        return null;
    }
}
