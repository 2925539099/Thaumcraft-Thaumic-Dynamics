package com.mysterydynamics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import thaumcraft.api.crafting.InfusionMatrixBehavior;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.registry.TCBlockEntityTypes;

/**
 * 矩阵枢纽 / 符文矩阵2（反转）。
 *
 * <p>方块实体直接复用神秘时代的 {@link InfusionMatrixBlockEntity}，因此注魔、祭坛结构、
 * 要素/基座扫描、稳定器计算和成型动画都与原版符文矩阵一致，差别都在
 * {@link MatrixHubBehavior}。渲染由自定义 BER 负责，
 * 以使用矩阵枢纽自己的贴图和反向旋转。</p>
 */
public class MatrixHubBlock extends Block implements EntityBlock, InfusionMatrixBehavior.Provider {

    private static final VoxelShape SHAPE = Block.box(3.0, 3.0, 3.0, 13.0, 13.0, 13.0);

    public MatrixHubBlock(Properties properties) {
        super(properties);
    }

    /** 枢纽在祭坛、稳定度、风险、供料和节奏上的差别。 */
    @Override
    public InfusionMatrixBehavior createInfusionBehavior(BlockEntity matrix) {
        return new MatrixHubBehavior(matrix);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InfusionMatrixBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != TCBlockEntityTypes.INFUSION_MATRIX.get()) {
            return null;
        }
        return (l, p, s, be) -> InfusionMatrixBlockEntity.tick(l, p, s, (InfusionMatrixBlockEntity) be);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        BlockEntity be = level.getBlockEntity(pos);
        boolean explode = !state.is(next.getBlock()) && !level.isClientSide
                && be instanceof InfusionMatrixBlockEntity matrix && matrix.crafting();
        super.onRemove(state, level, pos, next, moved);
        if (explode) {
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    2.0F, Level.ExplosionInteraction.BLOCK);
        }
    }
}
