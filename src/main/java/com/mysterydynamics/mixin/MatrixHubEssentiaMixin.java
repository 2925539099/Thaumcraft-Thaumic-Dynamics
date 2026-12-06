package com.mysterydynamics.mixin;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.MechanicalPillarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.essentia.EssentiaHandler;
import thaumcraft.common.network.LegacyNetworkEffects;

/**
 * 矩阵枢纽的注魔源质汲取逻辑（只对矩阵枢纽生效）。
 *
 * <p>按「机械注魔桩机制.txt」：</p>
 * <ol>
 *   <li>祭坛里每有一根机械注魔桩，注魔源质汲取速度 +50%（4 根即 3 倍）。</li>
 *   <li>优先从机械注魔桩取源质（桩底部由管道灌入）；取到就带出彩色源质流动画。</li>
 *   <li>桩在最近 2 秒（40 tick）内供过货时，<b>不</b>进行原版的空间汲取；
 *       断供 2 秒后才回落到原版 {@code EssentiaHandler} 汲取。</li>
 * </ol>
 */
@Mixin(InfusionMatrixBlockEntity.class)
public abstract class MatrixHubEssentiaMixin {

    /** 原版汲取半径，与 {@code InfusionMatrixBlockEntity#drainEssentia} 一致。 */
    private static final int ESSENTIA_RANGE = 12;
    /** 断供多久后恢复原版汲取（tick）。 */
    private static final int INPUT_GRACE_TICKS = 40;
    /** 注魔汲取速度封顶：每秒最多处理这么多个源质。 */
    private static final int MAX_ESSENTIA_PER_SECOND = 10;
    private static final int[][] CORNERS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    @Shadow
    private int recipeExperience;

    @Shadow
    private AspectList recipeEssentia;

    /** 最近一次从桩里成功取到源质的游戏刻。 */
    @Unique
    private long mysterydynamics$lastPillarSupplyTick = Long.MIN_VALUE;

    @Inject(method = "drainEssentia", at = @At("HEAD"), cancellable = true)
    private void mysterydynamics$drainEssentia(ServerLevel level, Aspect aspect,
                                               CallbackInfoReturnable<Boolean> cir) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (aspect == null || !self.getBlockState().is(ModBlocks.MATRIX_HUB.get())) {
            return;
        }
        BlockPos matrixPos = self.getBlockPos();

        // 1) 优先从机械注魔桩取；一次只取 1 个——craftCycle 每周期也只扣 1 个，
        //    多取的部分会被直接吞掉（之前正是这个原因导致加速无效且白白消耗源质）。
        BlockPos supplier = mysterydynamics$takeFromPillars(level, matrixPos, aspect);
        if (supplier != null) {
            mysterydynamics$lastPillarSupplyTick = level.getGameTime();
            // 动画：源质从矩阵枢纽底部析出、灌注到底座上的物品
            // （essentiaSource(level, 终点=消费者, 起点=源, 颜色)，与 EssentiaHandler 内的调用顺序一致）
            LegacyNetworkEffects.essentiaSource(level, matrixPos.below(2), matrixPos.below(1), aspect.color());
            cir.setReturnValue(true);
            return;
        }

        // 2) 桩刚供过货（2 秒内）：按机制不做原版汲取
        if (mysterydynamics$lastPillarSupplyTick != Long.MIN_VALUE
                && level.getGameTime() - mysterydynamics$lastPillarSupplyTick <= INPUT_GRACE_TICKS) {
            cir.setReturnValue(false);
            return;
        }

        // 3) 回落到原版汲取（同样只取 1 个，周期加速由 tickServer 的周期重定向负责）
        cir.setReturnValue(EssentiaHandler.drainEssentia(self, aspect, null, ESSENTIA_RANGE));
    }

    /**
     * 注魔节奏跟随"管道实际供料速度"。
     *
     * <p>原版 {@code tickServer} 用 {@code count % Math.max(1, countDelay)} 决定多久跑一次
     * {@code craftCycle}，而每个周期固定只汲取 1 个源质。这里按两条约束取更快的那个周期：</p>
     * <ul>
     *   <li><b>桩数加成</b>：周期 = {@code 10 / (1 + 桩数/2)}（每根 +50%）。</li>
     *   <li><b>管输速度</b>：桩每秒实际拉进多少源质，就允许每秒跑多少个周期
     *       （周期 = {@code 20 / 每秒吞吐}），但不超过 {@link #MAX_ESSENTIA_PER_SECOND} 的封顶。</li>
     * </ul>
     */
    @Redirect(method = "tickServer",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I"),
            require = 0)
    private int mysterydynamics$speedUpCycle(int base, int countDelay) {
        int period = Math.max(base, countDelay);
        BlockEntity self = (BlockEntity) (Object) this;
        if (!self.getBlockState().is(ModBlocks.MATRIX_HUB.get())) {
            return period;
        }
        // 只加速源质阶段：经验阶段每周期扣 1 级经验，加速会让经验和魔法伤害成倍来得更快。
        if (this.recipeExperience > 0 || this.recipeEssentia == null || this.recipeEssentia.visSize() <= 0) {
            return period;
        }
        Level level = self.getLevel();
        if (level == null) {
            return period;
        }
        BlockPos matrixPos = self.getBlockPos();

        // ① 桩数加成
        int pillars = mysterydynamics$countPillars(level, matrixPos);
        if (pillars > 0) {
            period = Math.max(1, (int) Math.round(period / (1.0D + pillars * 0.5D)));
        }

        // ② 管道吞吐：每秒能供多少，就允许每秒跑多少周期（有封顶）
        int throughput = mysterydynamics$pillarThroughput(level, matrixPos);
        if (throughput > 0) {
            int capped = Math.min(MAX_ESSENTIA_PER_SECOND, throughput);
            int supplyPeriod = Math.max(1, (int) Math.round(20.0D / capped));
            period = Math.min(period, supplyPeriod);
        }
        return Math.max(1, period);
    }

    private int mysterydynamics$pillarThroughput(Level level, BlockPos matrixPos) {
        int total = 0;
        for (int[] corner : CORNERS) {
            if (level.getBlockEntity(matrixPos.offset(corner[0], -2, corner[1]))
                    instanceof com.mysterydynamics.block.MechanicalPillarBlockEntity pillar) {
                total += pillar.recentPullPerSecond();
            }
        }
        return total;
    }

    private int mysterydynamics$countPillars(Level level, BlockPos matrixPos) {
        int count = 0;
        for (int[] corner : CORNERS) {
            if (level.getBlockEntity(matrixPos.offset(corner[0], -2, corner[1]))
                    instanceof com.mysterydynamics.block.MechanicalPillarBlockEntity) {
                count++;
            }
        }
        return count;
    }

    /** 从四角机械注魔桩里取 1 个源质（桩内只有"当前缺口"的量，见 addToContainer 上限）。 */
    private BlockPos mysterydynamics$takeFromPillars(Level level, BlockPos matrixPos, Aspect aspect) {
        for (int[] corner : CORNERS) {
            BlockPos lower = matrixPos.offset(corner[0], -2, corner[1]);
            if (level.getBlockEntity(lower) instanceof MechanicalPillarBlockEntity pillar
                    && pillar.takeFromContainer(aspect, 1)) {
                return lower;
            }
        }
        return null;
    }
}
