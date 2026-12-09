package com.mysterydynamics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mysterydynamics.compat.create.RevealGogglesClient;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 货物蛙港渲染：挂了揭示护目镜就换成对应外观的头部模型。 */
@Mixin(FrogportRenderer.class)
public abstract class CreateFrogportRendererMixin {

    @ModifyExpressionValue(method = "renderSafe", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;FROGPORT_HEAD_GOGGLES:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$swapHeadWithGoggles(PartialModel original,
                                                             @Local(argsOnly = true) FrogportBlockEntity be) {
        PartialModel ours = mysterydynamics$head(be);
        return ours != null ? ours : original;
    }

    @ModifyExpressionValue(method = "renderSafe", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;FROGPORT_HEAD:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$swapHeadPlain(PartialModel original,
                                                       @Local(argsOnly = true) FrogportBlockEntity be) {
        PartialModel ours = mysterydynamics$head(be);
        return ours != null ? ours : original;
    }

    private static PartialModel mysterydynamics$head(FrogportBlockEntity be) {
        if (be instanceof RevealGogglesHolder holder && holder.md$revealSuffix() != null) {
            return RevealGogglesClient.frogport(holder.md$revealSuffix());
        }
        return null;
    }
}
