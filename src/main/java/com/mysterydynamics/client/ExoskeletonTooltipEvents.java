package com.mysterydynamics.client;

import com.mysterydynamics.MysteryDynamics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** 附加了动力外骨骼的护甲：物品提示最下方显示淡黄色的「已添加动力外骨骼」。 */
public final class ExoskeletonTooltipEvents {

    /** 淡黄色（RGB）。 */
    private static final int PALE_YELLOW = 0xF5E6A0;

    private ExoskeletonTooltipEvents() {
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        addIfAttached(event, event.getItemStack());
    }

    private static void addIfAttached(ItemTooltipEvent event, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (Boolean.TRUE.equals(stack.get(MysteryDynamics.EXOSKELETON_ATTACHED.get()))) {
            event.getToolTip().add(Component.translatable("tooltip.mystery_dynamics.exoskeleton_attached")
                    .withStyle(style -> style.withColor(PALE_YELLOW)));
        }
    }
}
