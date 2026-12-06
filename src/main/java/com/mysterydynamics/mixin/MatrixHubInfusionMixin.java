package com.mysterydynamics.mixin;

import com.mysterydynamics.ModBlocks;
import java.lang.reflect.Constructor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;

/**
 * 矩阵枢纽的注魔数值机制（只对矩阵枢纽生效，原版符文矩阵不受影响）。
 *
 * <p>按「矩阵枢纽机制.txt」：</p>
 * <ol>
 *   <li><b>自带 10 稳定度</b>——直接扣在注魔开始时的最终风险值上，
 *       不去动 {@code symmetry} 字段。该字段实际是<b>不平衡度</b>
 *       （成对稳定物给负数、单根给正数，见 {@code stabilizerImbalance}），
 *       同时驱动 Jade 显示的「对称度」，篡改它会让人看到莫名的负数。
 *       枢纽的 +10 稳定度在 Jade 里单独一行展示。</li>
 *   <li><b>注魔风险数值 ÷2</b>——在 {@code craftingStart()} 返回值处把
 *       {@code instability} 减半。</li>
 *   <li><b>风险增长速度 ÷2</b>——原版两处增长是
 *       {@code instability = Math.min(25, instability + 1)}，靠随机过关。
 *       枢纽改为每两次原版成长事件才真正 +1，恒为原版的一半，且不含任何
 *       tick/概率常数，原版调参时自动跟随。</li>
 * </ol>
 */
@Mixin(InfusionMatrixBlockEntity.class)
public abstract class MatrixHubInfusionMixin {

    @Shadow
    private int symmetry;

    @Shadow
    private int recipeInstability;

    @Shadow
    private int instability;

    /** 矩阵枢纽自带的稳定度。mixin 内的静态字段必须是 private，否则注入阶段直接失败。 */
    private static final int STABILITY_BONUS = 10;

    /**
     * 自带 10 稳定度：在 {@code computeSymmetry()} 末尾把不平衡度减 10。
     *
     * <p>该字段是<b>不平衡度</b>（配对稳定物给负值、单根给正值），减 10 等于
     * 多算了 10 点稳定性，风险计算（{@code instability = symmetry + recipeInstability}）
     * 与 Jade 显示都会同步。显示侧由 {@code MatrixHubJadePlugin} 取反，正数代表稳定。</p>
     */
    @Inject(method = "computeSymmetry", at = @At("TAIL"))
    private void mysterydynamics$stabilityBonus(CallbackInfo ci) {
        if (mysterydynamics$isHub()) {
            this.symmetry -= STABILITY_BONUS;
        }
    }

    /**
     * 修正注魔开始事件里的不稳定度参数。
     *
     * <p>原版把 {@code symmetry + instabilityOfRecipe} 塞进 {@code InfusionEvent.Start}，
     * 第三方（如神秘能源的蕴魔观测器）会读这个值显示风险。枢纽的实际风险是
     * {@code symmetry + recipeInstability / 2}，所以这里重新投递一个修正后的相同事件。</p>
     *
     * <p>{@code InfusionEvent.Start} 只存在于运行版本的 TC 里（编译依赖 265 没有），
     * 因此全程用反射处理；{@code require = 0} 保证即使该类结构变化也不会让启动崩溃。</p>
     */
    @Redirect(
            method = "craftingStart",
            at = @At(value = "INVOKE",
                    target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"),
            require = 0)
    private Event mysterydynamics$correctStartEvent(IEventBus bus, Event event) {
        if (!mysterydynamics$isHub() || event == null
                || !event.getClass().getName().equals("thaumcraft.api.events.InfusionEvent$Start")) {
            return bus.post(event);
        }
        try {
            int vanillaInstability = (Integer) event.getClass().getMethod("instability").invoke(event);
            // 事件里的值 = symmetry + recipeInstability，反推配方自身的不稳定度
            int recipeInstability = vanillaInstability - this.symmetry;
            if (recipeInstability <= 0) {
                return bus.post(event);
            }
            int corrected = this.symmetry + recipeInstability / 2;

            Object[] arguments = {
                    event.getClass().getMethod("level").invoke(event),
                    event.getClass().getMethod("matrixPos").invoke(event),
                    event.getClass().getMethod("player").invoke(event),
                    event.getClass().getMethod("recipe").invoke(event),
                    event.getClass().getMethod("recipeId").invoke(event),
                    event.getClass().getMethod("input").invoke(event),
                    event.getClass().getMethod("components").invoke(event),
                    event.getClass().getMethod("output").invoke(event),
                    event.getClass().getMethod("essentia").invoke(event),
                    event.getClass().getMethod("experience").invoke(event),
                    corrected
            };
            Class<?>[] parameterTypes = {
                    ServerLevel.class, BlockPos.class, Player.class,
                    InfusionRecipe.class, ResourceLocation.class, ItemStack.class,
                    List.class, ItemStack.class, AspectList.class, int.class, int.class
            };
            Constructor<?> constructor = event.getClass().getConstructor(parameterTypes);
            return bus.post((Event) constructor.newInstance(arguments));
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return bus.post(event);
        }
    }

    /** 注魔风险 ÷2 的结算方式：把"无稳定物时的注魔风险"除以 2 再加稳定度。 */
    @Inject(method = "craftingStart", at = @At("RETURN"))
    private void mysterydynamics$halveInstability(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue()) && mysterydynamics$isHub()) {
            this.instability = this.symmetry + this.recipeInstability / 2;
            // 每次注魔重新计数，上一次剩下的半次增长不带到这一次
            mysterydynamics$growthPending = 0;
        }
    }

    /** 注魔循环里的风险增长：一半概率不增长。 */
    @Redirect(method = "craftCycle", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I"))
    private int mysterydynamics$halveGrowthCycle(int cap, int next) {
        return mysterydynamics$scaleGrowth(cap, next);
    }

    /** 追加源质时的风险增长：同样一半概率不增长。 */
    @Redirect(method = "addInstabilityEssentia", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I"))
    private int mysterydynamics$halveGrowthEssentia(int cap, int next) {
        return mysterydynamics$scaleGrowth(cap, next);
    }

    /** 已累计的"原版成长事件"次数；每两次才真正 +1。 */
    @Unique
    private int mysterydynamics$growthPending;

    /**
     * 增长速度按原版的一半：原版随机判定过关一次算一次事件，枢纽每两次事件才真正 +1。
     *
     * <p>不写任何 tick/概率常数，因此原版调整增长节奏（判定频率或概率）时这里自动跟随，
     * 始终是原版的一半；也不会出现"运气好一直不增长"——最多只会被跳过一次。</p>
     */
    private int mysterydynamics$scaleGrowth(int cap, int next) {
        // next 是 instability + 1，所以 next - 1 就是本次不增长、保持原值
        if (!mysterydynamics$isHub()) {
            return Math.min(cap, next);
        }
        if (++mysterydynamics$growthPending < 2) {
            return next - 1;
        }
        mysterydynamics$growthPending = 0;
        return Math.min(cap, next);
    }

    private boolean mysterydynamics$isHub() {
        return ((BlockEntity) (Object) this).getBlockState().is(ModBlocks.MATRIX_HUB.get());
    }
}
