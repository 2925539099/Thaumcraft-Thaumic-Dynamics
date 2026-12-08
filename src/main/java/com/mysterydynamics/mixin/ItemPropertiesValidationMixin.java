package com.mysterydynamics.mixin;

import com.mysterydynamics.item.PencilItem;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 放行「可损耗 + 可堆叠」的物品属性。
 *
 * <p>1.21 的 {@code Item$Properties#validateComponents} 只看组件表：
 * 同时存在 {@code DAMAGE} 和 {@code MAX_STACK_SIZE > 1} 就抛
 * {@code Item cannot have both durability and be stackable}。</p>
 *
 * <p>铅笔需要 32 点耐久（墨水）又能堆叠 16 个，因此只在<b>构建铅笔本身</b>的瞬间放行这条校验
 * （靠 {@link PencilItem#allowsStackableDurability()} 判断），其它任何物品的校验行为完全不变。</p>
 */
@Mixin(Item.Properties.class)
public abstract class ItemPropertiesValidationMixin {

    @Inject(method = "validateComponents", at = @At("HEAD"), cancellable = true)
    private static void mysterydynamics$allowPencil(DataComponentMap components,
                                                    CallbackInfoReturnable<DataComponentMap> cir) {
        if (PencilItem.allowsStackableDurability()
                && components.has(DataComponents.DAMAGE)
                && components.getOrDefault(DataComponents.MAX_STACK_SIZE, 1) > 1) {
            cir.setReturnValue(components);
        }
    }
}
