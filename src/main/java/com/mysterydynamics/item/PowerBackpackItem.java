package com.mysterydynamics.item;

import com.mysterydynamics.ModItems;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * 动力背包：胸甲类装备（胸甲栏），同时可作为 Curios 饰品装备在背部槽位（back）。
 *
 * <p>同时被视作 Create 的背罐：物品加入 {@code create:pressurized_air_sources} 标签后，
 * Create 的 {@link BacktankUtil} 会在胸甲栏与 Curios 槽位里把它识别为压缩空气源，
 * 压缩空气存放在 Create 的 {@code create:backtank_air} 数据组件中。</p>
 *
 * <p>供气规则：首次获得时自动充至 Create 配置的背罐容量（随容量附魔提高上限）；穿戴时每秒回充 1 点，
 * 脱下后只保留当前气量不再回充。</p>
 */
public class PowerBackpackItem extends ArmorItem implements ICurioItem {

    /** 与 Create 铜背罐相同的耐久条颜色。 */
    private static final int BAR_COLOR = 15724527;
    /** 穿戴时每隔多少刻回充 1 点空气。 */
    private static final int RECHARGE_INTERVAL = 20;

    public PowerBackpackItem(Item.Properties properties) {
        super(ModItems.POWER_BACKPACK_MATERIAL, Type.CHESTPLATE, properties);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "back".equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return canEquip(slotContext, stack);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    // ------------------------------------------------------------------ 压缩空气（Create 背罐兼容）

    /** 没有空气组件的新背包自动充满到背罐容量。 */
    private static void ensureCharged(ItemStack stack) {
        if (!stack.has(AllDataComponents.BACKTANK_AIR)) {
            stack.set(AllDataComponents.BACKTANK_AIR, BacktankUtil.maxAir(stack));
        }
    }

    /** 穿戴状态下每秒回充 1 点，直到当前上限（含容量附魔）。 */
    private static void recharge(ItemStack stack, LivingEntity wearer) {
        ensureCharged(stack);
        if (wearer.tickCount % RECHARGE_INTERVAL != 0) {
            return;
        }
        int max = BacktankUtil.maxAir(stack);
        int air = BacktankUtil.getAir(stack);
        if (air < max) {
            stack.set(AllDataComponents.BACKTANK_AIR, Math.min(max, air + 1));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotIndex, boolean isSelected) {
        if (level.isClientSide) {
            return;
        }
        ensureCharged(stack);
        // 只有穿在胸甲栏的那一份才回充（放在背包/物品栏里的不回充）
        if (entity instanceof LivingEntity living
                && living.getItemBySlot(EquipmentSlot.CHEST) == stack) {
            recharge(stack, living);
        }
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity().level().isClientSide) {
            return;
        }
        ensureCharged(stack);
        recharge(stack, slotContext.entity());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = BacktankUtil.maxAir(stack);
        if (max <= 0) {
            return 0;
        }
        return Math.round(13.0F * Math.min(1.0F, (float) BacktankUtil.getAir(stack) / (float) max));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }
}
