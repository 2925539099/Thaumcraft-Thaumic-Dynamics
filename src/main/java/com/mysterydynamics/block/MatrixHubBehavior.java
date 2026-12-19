package com.mysterydynamics.block;

import com.mysterydynamics.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.crafting.InfusionMatrixBehavior;
import thaumcraft.api.research.ResearchApi;
import thaumcraft.common.network.Tc4NetworkEffects;

/**
 * 矩阵枢纽和普通符文矩阵的全部差别（本体 0.7.1 的 {@link InfusionMatrixBehavior}；以前是四个 mixin）。
 *
 * <ul>
 *   <li><b>祭坛</b>：四角可以用奥法机械构材 + 未调配源质分流端，成型后变成机械注魔桩。和原版建材混搭要先解锁
 *       「机械注魔桩」研究。</li>
 *   <li><b>稳定度和风险</b>：自带 10 稳定度；配方风险减半；风险每两次成长事件才真正 +1。</li>
 *   <li><b>供料</b>：优先从机械注魔桩取源质；桩在最近 2 秒内供过货时不从周围汲取。</li>
 *   <li><b>节奏</b>：每根桩 +50%，或者跟随管道的实际供料速度，取快的那个；抽经验的阶段不加速。</li>
 * </ul>
 */
final class MatrixHubBehavior implements InfusionMatrixBehavior {
    /** 解锁「机械注魔桩」研究后才能用混搭建材成型。 */
    private static final String PILLAR_RESEARCH = "MECHANICAL_PILLAR";
    private static final int STABILITY_BONUS = 10;
    /** 断供多久后恢复原版汲取（tick）。 */
    private static final int INPUT_GRACE_TICKS = 40;
    /** 注魔汲取速度封顶：每秒最多处理这么多个源质。 */
    private static final int MAX_ESSENTIA_PER_SECOND = 10;
    private static final int[][] CORNERS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    private final BlockEntity matrix;
    /** 已累计的成长事件次数；每两次才真正 +1，恒为原版的一半，且不会运气好一直不增长。 */
    private int growthPending;
    /** 最近一次从桩里成功取到源质的游戏刻。 */
    private long lastPillarSupplyTick = Long.MIN_VALUE;

    MatrixHubBehavior(BlockEntity matrix) {
        this.matrix = matrix;
    }

    // ---------------------------------------------------------------- 祭坛

    /** 一个角必须成对：构材上面是分流端。别的组合会在拆柱时换成另一种建材。 */
    @Nullable
    @Override
    public BlockState pillarFor(BlockState lowerMaterial, BlockState upperMaterial, boolean upper, int orientation) {
        if (!lowerMaterial.is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())
                || !upperMaterial.is(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get())) {
            return null;
        }
        return ModBlocks.INFUSION_PILLAR.get().defaultBlockState()
                .setValue(InfusionPillarBlock.UPPER, upper)
                .setValue(InfusionPillarBlock.ORIENTATION, orientation);
    }

    @Override
    public boolean mayForm(Level level, BlockPos min, Player player) {
        int custom = 0;
        for (int[] corner : CORNERS) {
            if (level.getBlockState(min.offset(1 + corner[0], 0, 1 + corner[1]))
                    .is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())) {
                custom++;
            }
        }
        return custom == 0 || custom == CORNERS.length || ResearchApi.isComplete(player, PILLAR_RESEARCH);
    }

    @Override
    public boolean isPillar(Level level, BlockPos lower) {
        BlockState lowerState = level.getBlockState(lower);
        BlockState upperState = level.getBlockState(lower.above());
        return lowerState.is(ModBlocks.INFUSION_PILLAR.get()) && !lowerState.getValue(InfusionPillarBlock.UPPER)
                && upperState.is(ModBlocks.INFUSION_PILLAR.get()) && upperState.getValue(InfusionPillarBlock.UPPER);
    }

    // ---------------------------------------------------------------- 稳定度和风险

    /** 数值是<b>不平衡度</b>，越低越稳，所以 +10 稳定度是减 10。Jade 那边会取反显示。 */
    @Override
    public int symmetry(int symmetry) {
        return symmetry - STABILITY_BONUS;
    }

    @Override
    public int startInstability(int symmetry, int recipeInstability) {
        return symmetry + recipeInstability / 2;
    }

    @Override
    public void started() {
        growthPending = 0;
    }

    @Override
    public int growInstability(int current, int next) {
        if (++growthPending < 2) {
            return current;
        }
        growthPending = 0;
        return next;
    }

    // ---------------------------------------------------------------- 供料和节奏

    @Override
    public Supply supplyEssentia(ServerLevel level, Aspect aspect) {
        BlockPos matrixPos = matrix.getBlockPos();
        for (int[] corner : CORNERS) {
            MechanicalPillarBlockEntity pillar = pillar(level, corner);
            if (pillar != null && pillar.takeFromContainer(aspect, 1)) {
                lastPillarSupplyTick = level.getGameTime();
                // 动画：源质从矩阵枢纽底部析出、灌注到底座上的物品
                Tc4NetworkEffects.essentiaSource(level, matrixPos.below(2), matrixPos.below(1), aspect.color());
                return Supply.SUPPLIED;
            }
        }
        return lastPillarSupplyTick != Long.MIN_VALUE
                && level.getGameTime() - lastPillarSupplyTick <= INPUT_GRACE_TICKS ? Supply.NONE : Supply.DEFAULT;
    }

    @Override
    public int cyclePeriod(int period, boolean drainingExperience) {
        Level level = matrix.getLevel();
        // 经验阶段不加速：每周期扣 1 级经验，加速会让经验和魔法伤害成倍来得更快。
        if (drainingExperience || level == null) {
            return period;
        }
        int pillars = 0;
        int throughput = 0;
        for (int[] corner : CORNERS) {
            MechanicalPillarBlockEntity pillar = pillar(level, corner);
            if (pillar != null) {
                pillars++;
                throughput += pillar.recentPullPerSecond();
            }
        }
        if (pillars > 0) {
            period = Math.max(1, (int) Math.round(period / (1.0D + pillars * 0.5D)));
        }
        if (throughput > 0) {
            int supplied = Math.min(MAX_ESSENTIA_PER_SECOND, throughput);
            period = Math.min(period, Math.max(1, (int) Math.round(20.0D / supplied)));
        }
        return period;
    }

    @Nullable
    private MechanicalPillarBlockEntity pillar(Level level, int[] corner) {
        return level.getBlockEntity(matrix.getBlockPos().offset(corner[0], -2, corner[1]))
                instanceof MechanicalPillarBlockEntity pillar ? pillar : null;
    }
}
