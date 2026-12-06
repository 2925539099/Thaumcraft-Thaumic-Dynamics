package com.mysterydynamics.mixin;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.InfusionPillarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.blockentities.PedestalBlockEntity;
import thaumcraft.common.registry.TCBlocks;

/**
 * 注魔祭坛「成型后的持续有效性」扩展。
 *
 * <p>原版 {@code validLocation()} 只认 {@code thaumcraft:infusion_pillar}。混合搭建的祭坛
 * 四角会同时存在原版柱与本模组柱，因此这里在<b>任一角出现本模组柱</b>时接管，逐角接受：</p>
 *
 * <ul>
 *   <li>原版注魔柱对（下格 upper=false + 上格 upper=true，下格带方块实体）</li>
 *   <li>本模组注魔柱对（下格 upper=false + 上格 upper=true）</li>
 * </ul>
 *
 * <p>四角全是原版柱时不接管，原版逻辑原样执行。</p>
 */
@Mixin(InfusionMatrixBlockEntity.class)
public abstract class InfusionMatrixAltarMixin {

    private static final int[][] CORNERS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    @Inject(method = "validLocation", at = @At("HEAD"), cancellable = true)
    private void mysterydynamics$validLocation(CallbackInfoReturnable<Boolean> cir) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null) {
            return;
        }
        // 原版符文矩阵：一律走原版逻辑，不认本模组注魔柱
        if (!self.getBlockState().is(ModBlocks.MATRIX_HUB.get())) {
            return;
        }
        BlockPos pos = self.getBlockPos();
        if (!mysterydynamics$usesCustomPillar(level, pos)) {
            return;
        }
        if (!(level.getBlockEntity(pos.below(2)) instanceof PedestalBlockEntity)) {
            cir.setReturnValue(false);
            return;
        }
        for (int[] corner : CORNERS) {
            BlockPos lower = pos.offset(corner[0], -2, corner[1]);
            BlockPos upper = lower.above();
            if (!mysterydynamics$isPillarPair(level, lower, upper)) {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(true);
    }

    /** 四角里只要有一根本模组柱，就由本 mixin 接管。 */
    private static boolean mysterydynamics$usesCustomPillar(Level level, BlockPos pos) {
        for (int[] corner : CORNERS) {
            BlockPos lower = pos.offset(corner[0], -2, corner[1]);
            if (level.getBlockState(lower).is(ModBlocks.INFUSION_PILLAR.get())
                    || level.getBlockState(lower.above()).is(ModBlocks.INFUSION_PILLAR.get())) {
                return true;
            }
        }
        return false;
    }

    /** 原版柱对或本模组柱对都算有效。 */
    private static boolean mysterydynamics$isPillarPair(Level level, BlockPos lower, BlockPos upper) {
        BlockState lowerState = level.getBlockState(lower);
        BlockState upperState = level.getBlockState(upper);

        if (lowerState.is(TCBlocks.INFUSION_PILLAR.get()) && upperState.is(TCBlocks.INFUSION_PILLAR.get())
                && !lowerState.getValue(thaumcraft.common.blocks.InfusionPillarBlock.UPPER)
                && upperState.getValue(thaumcraft.common.blocks.InfusionPillarBlock.UPPER)
                && level.getBlockEntity(lower) instanceof thaumcraft.common.blockentities.InfusionPillarBlockEntity) {
            return true;
        }

        return lowerState.is(ModBlocks.INFUSION_PILLAR.get())
                && upperState.is(ModBlocks.INFUSION_PILLAR.get())
                && !lowerState.getValue(InfusionPillarBlock.UPPER)
                && upperState.getValue(InfusionPillarBlock.UPPER);
    }
}
