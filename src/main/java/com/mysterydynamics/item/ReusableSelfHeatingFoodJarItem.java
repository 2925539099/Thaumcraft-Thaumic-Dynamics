package com.mysterydynamics.item;

import com.mysterydynamics.MysteryDynamics;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.List;

/**
 * 复用型自加热流食壶：8000 mB 巧克力储罐，放在玩家物品栏中自动补充饥饿与饱和度。
 *
 * <p>每 40 mB 巧克力恢复 1 点饥饿值和 1 点饱和度；没有饰品栏装备位。</p>
 */
public class ReusableSelfHeatingFoodJarItem extends Item {

    public static final int CAPACITY = 8000;
    public static final int MB_PER_FOOD = 40;
    public static final int MB_PER_SATURATION = 20;
    public static final float SATURATION_TARGET = 5.0F;
    private static final ResourceLocation CHOCOLATE_ID =
            ResourceLocation.fromNamespaceAndPath("create", "chocolate");
    public static final TagKey<Fluid> CHOCOLATE_TAG =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "chocolate"));

    public ReusableSelfHeatingFoodJarItem(Properties properties) {
        super(properties);
    }

    /**
     * 只有物品真正被玩家携带并参与物品栏 tick 时才执行。
     * 每 10 tick 检查一次，并且先判断饥饿/饱和度，不足时才读取 NBT。
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof Player player) || player.tickCount % 10 != 0) {
            return;
        }

        int stored = getStoredAmount(stack);
        if (stored < MB_PER_SATURATION) {
            // 储量为空时直接终止后续检查，不再读取饥饿值、不再尝试喂食。
            return;
        }

        FoodData food = player.getFoodData();
        if (food.getFoodLevel() >= 20 && food.getSaturationLevel() >= SATURATION_TARGET) {
            return;
        }

        tryFeed(stack, player, stored);
    }

    private static void tryFeed(ItemStack stack, Player player, int stored) {
        FoodData food = player.getFoodData();
        int hungerMissing = Math.max(0, 20 - food.getFoodLevel());
        int saturationMissing = (int) Math.ceil(Math.max(0.0F, SATURATION_TARGET - food.getSaturationLevel()));
        if (hungerMissing <= 0 && saturationMissing <= 0) {
            return;
        }

        int units;
        int costPerUnit;
        if (hungerMissing <= 0) {
            // 饥饿值已满，只补饱和度：每 20 mB 补 1 点。
            units = saturationMissing;
            costPerUnit = MB_PER_SATURATION;
        } else {
            // 补饥饿时同时补 1 点饱和度：每 40 mB 一组。
            units = Math.max(hungerMissing, saturationMissing);
            costPerUnit = MB_PER_FOOD;
        }
        if (units <= 0) {
            return;
        }

        units = Math.min(units, stored / costPerUnit);
        if (units <= 0) {
            return;
        }

        setStoredAmount(stack, stored - units * costPerUnit);
        // eat(n, 0.5) 增加 n 点饱和度和 n 点饥饿值，饥饿值上限由原版 FoodData 处理。
        food.eat(units, 0.5F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mystery_dynamics.reusable_food_jar",
                        getStoredAmount(stack), CAPACITY)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mystery_dynamics.reusable_food_jar.rate")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.mystery_dynamics.reusable_food_jar.saturation")
                .withStyle(ChatFormatting.GRAY));
    }

    public static boolean isChocolate(FluidStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(CHOCOLATE_TAG)) {
            return true;
        }
        Fluid chocolate = chocolateFluid();
        return chocolate != Fluids.EMPTY && stack.getFluid() == chocolate;
    }

    public static Fluid chocolateFluid() {
        return BuiltInRegistries.FLUID.getOptional(CHOCOLATE_ID).orElse(Fluids.EMPTY);
    }

    public static int getStoredAmount(ItemStack stack) {
        int amount = stack.getOrDefault(MysteryDynamics.CHOCOLATE_AMOUNT.get(), 0);
        return Math.max(0, Math.min(CAPACITY, amount));
    }

    public static void setStoredAmount(ItemStack stack, int amount) {
        int clamped = Math.max(0, Math.min(CAPACITY, amount));
        if (clamped <= 0) {
            stack.remove(MysteryDynamics.CHOCOLATE_AMOUNT.get());
        } else {
            stack.set(MysteryDynamics.CHOCOLATE_AMOUNT.get(), clamped);
        }
    }

    public static final class FluidHandler implements IFluidHandlerItem {

        private final ItemStack container;

        public FluidHandler(ItemStack container) {
            this.container = container;
        }

        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            int amount = getStoredAmount(container);
            if (amount <= 0) {
                return FluidStack.EMPTY;
            }
            Fluid chocolate = chocolateFluid();
            return chocolate == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(chocolate, amount);
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return isChocolate(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isChocolate(resource)) {
                return 0;
            }
            int stored = getStoredAmount(container);
            int accepted = Math.min(resource.getAmount(), CAPACITY - stored);
            if (accepted <= 0) {
                return 0;
            }
            if (action.execute()) {
                setStoredAmount(container, stored + accepted);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!isChocolate(resource)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            int stored = getStoredAmount(container);
            int drained = Math.min(maxDrain, stored);
            if (drained <= 0) {
                return FluidStack.EMPTY;
            }
            Fluid chocolate = chocolateFluid();
            if (chocolate == Fluids.EMPTY) {
                return FluidStack.EMPTY;
            }
            if (action.execute()) {
                setStoredAmount(container, stored - drained);
            }
            return new FluidStack(chocolate, drained);
        }
    }
}
