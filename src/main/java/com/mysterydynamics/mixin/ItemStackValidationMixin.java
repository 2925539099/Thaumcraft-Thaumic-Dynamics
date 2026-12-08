package com.mysterydynamics.mixin;

import com.mojang.serialization.DataResult;
import com.mysterydynamics.item.PencilItem;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 放行铅笔这一种「可损耗 + 可堆叠」的物品堆。
 *
 * <p>除了 {@code Item$Properties#validateComponents}，{@code ItemStack} 还有第二道同样的校验：
 * {@code ItemStack.validateComponents(DataComponentMap)}，返回
 * {@code DataResult.error("Item cannot be both damageable and stackable")}。
 * 配方结果、网络与存档的 {@code ItemStack.CODEC} 都会经过它——只放行前者的话，
 * 物品能注册，但配方 JSON 仍然解析失败。</p>
 *
 * <p>这里用铅笔自带的标记组件识别，只对铅笔返回成功；其它物品继续走原逻辑。</p>
 */
@Mixin(ItemStack.class)
public abstract class ItemStackValidationMixin {

    @Inject(method = "validateComponents", at = @At("HEAD"), cancellable = true)
    private static void mysterydynamics$allowPencil(DataComponentMap components,
                                                    CallbackInfoReturnable<DataResult<Unit>> cir) {
        if (PencilItem.isPencil(components)) {
            cir.setReturnValue(DataResult.success(Unit.INSTANCE));
        }
    }
}
