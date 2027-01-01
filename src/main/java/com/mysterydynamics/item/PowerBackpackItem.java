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
 * <p>供气规则：储气上限为同附魔条件下铜背罐的<strong>一半</strong>
 * （{@link BacktankUtil#maxAir(ItemStack)} 的 1/2，即未附魔为 Create 配置铜背罐容量的一半，
 * 每级容量附魔再增加半份附魔增量）；首次获得时自动充满；穿戴时每秒回充 10 点，脱下后不再回充。</p>
 */
public class PowerBackpackItem extends ArmorItem implements ICurioItem {

    /** 与 Create 铜背罐相同的耐久条颜色。 */
    private static final int BAR_COLOR = 15724527;
    /** 穿戴时每隔多少刻回充一次空气。 */
    private static final int RECHARGE_INTERVAL = 20;
    /** 每次回充的空气点数（每秒 10 点）。 */
    private static final int RECHARGE_AMOUNT = 10;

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

    /**
     * 动力背包的储气上限：同附魔条件下 Create 背罐（铜背罐）上限的一半。
     * Create 的 {@code getAir} 会用完整背罐上限去夹组件值，所以这里把写入的组件值夹到本上限即可。
     */
    public static int airCapacity(ItemStack stack) {
        return Math.max(1, BacktankUtil.maxAir(stack) / 2);
    }

    /** 没有空气组件的新背包自动充满到本背包的容量（铜背罐的一半）。 */
    private static void ensureCharged(ItemStack stack) {
        int capacity = airCapacity(stack);
        if (!stack.has(AllDataComponents.BACKTANK_AIR)) {
            stack.set(AllDataComponents.BACKTANK_AIR, capacity);
        } else {
            int air = BacktankUtil.getAir(stack);
            if (air > capacity) {
                stack.set(AllDataComponents.BACKTANK_AIR, capacity);
            }
        }
    }

    /** 穿戴状态下每秒回充 10 点，直到本背包的容量上限。 */
    private static void recharge(ItemStack stack, LivingEntity wearer) {
        ensureCharged(stack);
        if (wearer.tickCount % RECHARGE_INTERVAL != 0) {
            return;
        }
        int capacity = airCapacity(stack);
        int air = BacktankUtil.getAir(stack);
        if (air < capacity) {
            stack.set(AllDataComponents.BACKTANK_AIR, Math.min(capacity, air + RECHARGE_AMOUNT));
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
        int capacity = airCapacity(stack);
        if (capacity <= 0) {
            return 0;
        }
        return Math.round(13.0F * Math.min(1.0F, (float) BacktankUtil.getAir(stack) / (float) capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }
}
