package com.mysterydynamics.block;

import com.mysterydynamics.ModBlockEntities;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.player.Player;

/**
 * 神秘冲压机：模型与行为套用机械动力动力冲压机（耗应力、不产应力）。
 * 一次最多处理 16 个物品；应力冲击为动力冲压机的两倍（原版 8.0 SU/RPM → 16.0 SU/RPM）。
 */
public class MysticPressBlock extends HorizontalKineticBlock implements IBE<MysticPressBlockEntity>, IWrenchable {

    public MysticPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof Player
                ? com.simibubi.create.AllShapes.CASING_14PX.get(Direction.DOWN)
                : com.simibubi.create.AllShapes.MECHANICAL_PROCESSOR_SHAPE;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = getPreferredHorizontalFacing(context);
        return preferred != null ? defaultBlockState().setValue(HORIZONTAL_FACING, preferred)
                : super.getStateForPlacement(context);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public Class<MysticPressBlockEntity> getBlockEntityClass() {
        return MysticPressBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MysticPressBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MYSTIC_PRESS_BE.get();
    }
}
