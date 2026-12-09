package com.mysterydynamics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mysterydynamics.compat.create.RevealGogglesClient;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flywheel 后端下的货物蛙港头部模型替换。
 *
 * <p>{@code updateGoggles()} 每帧被 {@code beginFrame} 调用，这里顺带检测“护目镜种类变了”并重建头部实例，
 * 与本体用 {@code lastGoggles} 判断的做法一致：只有变化时才重建。</p>
 *
 * <p>方块实体与渲染上下文声明在父类上，Mixin 的 {@code @Shadow} 只在目标类内查找，
 * 所以在构造器里各存一份自己的引用。</p>
 */
@Mixin(FrogportVisual.class)
public abstract class CreateFrogportVisualMixin {

    @Unique
    private FrogportBlockEntity mysterydynamics$be;

    @Unique
    private VisualizationContext mysterydynamics$ctx;

    @Unique
    private String mysterydynamics$lastSuffix;

    @Shadow
    private TransformedInstance head;

    @Shadow
    private float lastHeadPitch;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void mysterydynamics$capture(VisualizationContext ctx, FrogportBlockEntity be, float partialTick, CallbackInfo ci) {
        this.mysterydynamics$be = be;
        this.mysterydynamics$ctx = ctx;
    }


    @ModifyExpressionValue(method = "updateGoggles", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;FROGPORT_HEAD_GOGGLES:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$gogglesHead(PartialModel original) {
        return mysterydynamics$pick(original);
    }

    @ModifyExpressionValue(method = "updateGoggles", require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllPartialModels;FROGPORT_HEAD:Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel mysterydynamics$plainHead(PartialModel original) {
        return mysterydynamics$pick(original);
    }

    /** 护目镜种类变了就重建头部实例。 */
    @Inject(method = "updateGoggles", at = @At("HEAD"), require = 0)
    private void mysterydynamics$refreshHead(CallbackInfo ci) {
        if (!(this.mysterydynamics$be instanceof RevealGogglesHolder holder)) {
            return;
        }
        String suffix = holder.md$revealSuffix();
        // 快路径：绝大多数帧后缀引用不变，一次引用比较即可返回
        if (suffix == this.mysterydynamics$lastSuffix
                || (suffix != null && suffix.equals(this.mysterydynamics$lastSuffix))) {
            return;
        }
        this.mysterydynamics$lastSuffix = suffix;

        PartialModel model = RevealGogglesClient.frogport(suffix);
        if (model == null) {
            model = this.mysterydynamics$be.goggles
                    ? AllPartialModels.FROGPORT_HEAD_GOGGLES
                    : AllPartialModels.FROGPORT_HEAD;
        }
        this.head.delete();
        this.head = (TransformedInstance) this.mysterydynamics$ctx.instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED, Models.partial(model))
                .createInstance();
        this.lastHeadPitch = -1.0F;
        ((FrogportVisual) (Object) this).updateLight(0.0F);
    }

    @Unique
    private PartialModel mysterydynamics$pick(PartialModel original) {
        if (this.mysterydynamics$be instanceof RevealGogglesHolder holder) {
            PartialModel ours = RevealGogglesClient.frogport(holder.md$revealSuffix());
            if (ours != null) {
                return ours;
            }
        }
        return original;
    }
}
