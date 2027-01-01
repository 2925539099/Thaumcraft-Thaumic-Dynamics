package com.mysterydynamics.item;

import com.mysterydynamics.ModItems;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 动力外骨骼机制（服务端）。
 *
 * <p>激活条件：穿着对应外骨骼部件 + 装备动力背包。动力背包的检测同时看两处：
 * Curios 饰品栏的背部槽位（back）与胸甲栏（chest）。</p>
 * <ul>
 *   <li>胸甲激活：+20% 挖掘速度（BreakSpeed ×1.20）、+10% 攻击速度（ATTACK_SPEED 乘算 +0.10）、免疫挖掘疲劳。</li>
 *   <li>护腿激活：+20% 移动速度（MOVEMENT_SPEED 乘算 +0.20）、免疫缓慢。</li>
 * </ul>
 *
 * <p>驱动方式：监听 Curios 的 {@link CurioChangeEvent}（背部槽位）、原版装备变化
 * {@link LivingEquipmentChangeEvent}（胸甲/护腿/胸甲栏背包），以及登录/重生/换维度，并每 20 刻核对一次。</p>
 */
@EventBusSubscriber(modid = MysteryDynamics.MODID)
public final class ExoskeletonMechanics {

    private static final ResourceLocation CHEST_ATTACK_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "power_exoskeleton_chest_attack_speed");
    private static final ResourceLocation LEGS_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "power_exoskeleton_legs_movement_speed");

    private static final int CHEST_ACTIVE = 1;
    private static final int LEGS_ACTIVE = 2;

    /** 每个玩家上一次生效的状态位（用来判断「刚激活」时需要移除已有负面效果）。 */
    private static final Map<UUID, Integer> ACTIVE = new ConcurrentHashMap<>();

    private ExoskeletonMechanics() {
    }

    /** 是否装备了动力背包：胸甲栏 或 Curios 背部槽位。 */
    public static boolean hasPowerBackpack(Player player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.POWER_BACKPACK.get())) {
            return true;
        }
        return CuriosApi.getCuriosInventory(player)
                .map(inv -> inv.isEquipped(ModItems.POWER_BACKPACK.get()))
                .orElse(false);
    }

    /** 该装备是否是外骨骼本体，或通过工作台附加了外骨骼的其它护甲。 */
    public static boolean hasExoskeleton(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(ModItems.POWER_EXOSKELETON_CHESTPLATE.get())
                || stack.is(ModItems.POWER_EXOSKELETON_LEGGINGS.get())
                || Boolean.TRUE.equals(stack.get(MysteryDynamics.EXOSKELETON_ATTACHED.get()));
    }

    public static boolean isChestActive(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return hasExoskeleton(chest) && hasPowerBackpack(player);
    }

    public static boolean isLegsActive(Player player) {
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        return hasExoskeleton(legs) && hasPowerBackpack(player);
    }

    /** 重新计算机体状态并同步属性修饰符与负面效果。 */
    public static void refresh(Player player) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        int desired = 0;
        if (isChestActive(player)) {
            desired |= CHEST_ACTIVE;
        }
        if (isLegsActive(player)) {
            desired |= LEGS_ACTIVE;
        }
        UUID id = player.getUUID();
        int prev = ACTIVE.getOrDefault(id, 0);

        if ((desired & CHEST_ACTIVE) != 0) {
            ensureModifier(player, Attributes.ATTACK_SPEED, CHEST_ATTACK_SPEED_ID, 0.10D);
            if ((prev & CHEST_ACTIVE) == 0) {
                player.removeEffect(MobEffects.DIG_SLOWDOWN);
            }
        } else {
            removeModifier(player, Attributes.ATTACK_SPEED, CHEST_ATTACK_SPEED_ID);
        }

        if ((desired & LEGS_ACTIVE) != 0) {
            ensureModifier(player, Attributes.MOVEMENT_SPEED, LEGS_SPEED_ID, 0.20D);
            if ((prev & LEGS_ACTIVE) == 0) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        } else {
            removeModifier(player, Attributes.MOVEMENT_SPEED, LEGS_SPEED_ID);
        }

        if (desired == 0) {
            ACTIVE.remove(id);
        } else {
            ACTIVE.put(id, desired);
        }
    }

    private static void ensureModifier(Player player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       ResourceLocation id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (instance.getModifier(id) == null) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static void removeModifier(Player player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    // ------------------------------------------------------------------ 事件监听

    /** 饰品栏变化：动力背包装进/取出背部槽位时立即刷新。 */
    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        if (event.getEntity() instanceof Player player && "back".equals(event.getIdentifier())) {
            refresh(player);
        }
    }

    /** 装备变化：胸甲 / 护腿，以及胸甲栏里放的就是动力背包时（护腿也检测胸甲部位的背包）。 */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        EquipmentSlot slot = event.getSlot();
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            refresh(player);
        }
    }

    /** 胸甲激活的挖掘速度加成：在最终挖掘速度上乘 1.20。 */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (isChestActive(player)) {
            event.setNewSpeed(event.getNewSpeed() * 1.20F);
        }
    }

    /** 免疫判定：拦截施加到玩家身上的挖掘疲劳 / 缓慢。 */
    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        MobEffect effect = event.getEffectInstance().getEffect().value();
        if (effect == MobEffects.DIG_SLOWDOWN.value() && isChestActive(player)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        } else if (effect == MobEffects.MOVEMENT_SLOWDOWN.value() && isLegsActive(player)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    /** 兜底：每 20 刻核对一次，防止其它模组直接改装备/NBT 导致状态残留。 */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.tickCount % 20 == 0) {
            refresh(player);
        }
    }
}
