package com.mysterydynamics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 放开研究台笔槽的堆叠上限。
 *
 * <p>本体 {@code ResearchTableMenu$ToolSlot} 的 {@code getMaxStackSize()} 固定返回 1，
 * 可堆叠的书写工具（铅笔，最多 16 个）进不了槽位。这里改成 16。</p>
 *
 * <p>本体自己的笔与墨物品本身 {@code stacksTo(1)}，不会被这个上限影响。</p>
 */
@Mixin(targets = "thaumcraft.common.menu.ResearchTableMenu$ToolSlot")
public abstract class ResearchTableToolSlotMixin {

    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true)
    private void mysterydynamics$allowStacking(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() < 16) {
            cir.setReturnValue(16);
        }
    }
}
