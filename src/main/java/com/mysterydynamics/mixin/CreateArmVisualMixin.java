package com.mysterydynamics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mysterydynamics.compat.create.RevealGogglesClient;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flywheel 后端下的动力臂爪子模型替换。
 *
 * <p>{@code ArmVisual.update} 每帧都会按 goggles 重新 steal 爪子实例，所以只要替换模型表达式，
 * 换护目镜种类也能当帧生效。{@code blockEntity} 声明在父类 {@code AbstractBlockEntityVisual} 上，
 * 这里在构造器里存一份自己的引用，避免 @Shadow 找不到父类字段。</p>
 */
@Mixin(ArmVisual.class)
public abstract class CreateArmVisualMixin {

    @Unique
    private ArmBlockEntity mysterydynamics$be;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void mysterydynamics$capture(VisualizationContext ctx, ArmBlockEntity be, float partialTick, CallbackInfo ci) {
        this.mysterydynamics$be = be;
    }


    @ModifyExpressionValue(method = "update", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;ARM_CLAW_BASE_GOGGLES:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$updateClawWithGoggles(PartialModel original) {
        return mysterydynamics$pick(original);
    }

    @ModifyExpressionValue(method = "update", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;ARM_CLAW_BASE:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$updateClawPlain(PartialModel original) {
        return mysterydynamics$pick(original);
    }

    @Unique
    private PartialModel mysterydynamics$pick(PartialModel original) {
        if (this.mysterydynamics$be instanceof RevealGogglesHolder holder) {
            PartialModel ours = RevealGogglesClient.arm(holder.md$revealSuffix());
            if (ours != null) {
                return ours;
            }
        }
        return original;
    }
}
