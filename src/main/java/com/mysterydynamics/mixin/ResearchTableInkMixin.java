package com.mysterydynamics.mixin;

import com.mysterydynamics.item.PencilItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让研究台的墨水消耗支持可堆叠的书写工具（铅笔）。
 *
 * <p>本体 {@code consumeInk()} 只有一句：
 * {@code tools.setDamageValue(Math.min(maxDamage, damage + 1))}——
 * 对单支笔没问题，但一叠物品共享同一个 damage 值，加到上限后整叠会一起变成"没墨"。
 * 这里对实现了本模组堆叠语义的物品改用 {@link PencilItem#consumeInk(ItemStack)}：
 * 用完一支就减一个并把剩下的恢复满耐久。</p>
 *
 * <p>本体自己的笔与墨（不可堆叠）仍然走原逻辑，行为不变。</p>
 */
@Mixin(targets = "thaumcraft.common.blockentities.ResearchTableBlockEntity")
public abstract class ResearchTableInkMixin {

    @Shadow
    @Final
    private NonNullList<ItemStack> items;

    @Inject(method = "consumeInk", at = @At("HEAD"), cancellable = true)
    private void mysterydynamics$consumeStackableInk(CallbackInfo ci) {
        ItemStack tools = this.items.get(0);
        if (tools.getItem() instanceof PencilItem) {
            PencilItem.consumeInk(tools);
            // 堆叠数量可能变化，确保存档与客户端同步
            ((net.minecraft.world.level.block.entity.BlockEntity) (Object) this).setChanged();
            ci.cancel();
        }
    }
}
