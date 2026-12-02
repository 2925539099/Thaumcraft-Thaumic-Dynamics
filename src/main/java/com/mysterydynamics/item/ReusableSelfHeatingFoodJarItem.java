package com.mysterydynamics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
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
    private static final String FLUID_KEY = "Chocolate";
    private static final ResourceLocation CHOCOLATE_ID =
            ResourceLocation.fromNamespaceAndPath("create", "chocolate");
    public static final TagKey<Fluid> CHOCOLATE_TAG =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "chocolate"));

    public ReusableSelfHeatingFoodJarItem(Properties properties) {
        super(properties);
    }

    /**
     * 每 10 tick 做一次低开销检查；只有饥饿或饱和度不足时才扫描物品栏。
     * 原版没有“饥饿值变化”事件，PlayerTickEvent 是引擎提供的最低成本挂点。
     */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0) {
            return;
        }

        FoodData food = player.getFoodData();
        if (food.getFoodLevel() >= 20 && food.getSaturationLevel() >= 1.0F) {
            return;
        }

        ItemStack jar = findJar(player);
        if (!jar.isEmpty()) {
            tryFeed(jar, player);
        }
    }

    private static ItemStack findJar(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof ReusableSelfHeatingFoodJarItem
                    && getStoredAmount(stack) >= MB_PER_FOOD) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof ReusableSelfHeatingFoodJarItem
                    && getStoredAmount(stack) >= MB_PER_FOOD) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void tryFeed(ItemStack stack, Player player) {
        int stored = getStoredAmount(stack);
        if (stored < MB_PER_FOOD) {
            return;
        }

        FoodData food = player.getFoodData();
        int hungerMissing = Math.max(0, 20 - food.getFoodLevel());
        int saturationMissing = (int) Math.ceil(Math.max(0.0F, 1.0F - food.getSaturationLevel()));
        int units = Math.max(hungerMissing, saturationMissing);
        if (units <= 0) {
            return;
        }

        units = Math.min(units, stored / MB_PER_FOOD);
        if (units <= 0) {
            return;
        }

        setStoredAmount(stack, stored - units * MB_PER_FOOD);
        // eat(units, 0.5) 增加 units 点饱和度和 units 点饥饿值。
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
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : Math.max(0, Math.min(CAPACITY, data.copyTag().getInt(FLUID_KEY)));
    }

    public static void setStoredAmount(ItemStack stack, int amount) {
        int clamped = Math.max(0, Math.min(CAPACITY, amount));
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        if (clamped <= 0) {
            tag.remove(FLUID_KEY);
        } else {
            tag.putInt(FLUID_KEY, clamped);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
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
