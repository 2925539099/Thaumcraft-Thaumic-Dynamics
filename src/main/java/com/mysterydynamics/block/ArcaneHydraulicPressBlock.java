package com.mysterydynamics.block;

import com.mysterydynamics.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 奥法液压机：两格高，外形仿机械动力动力冲压机；自带 32 RPM 运转并输出 256 SU，不消耗应力。
 */
public class ArcaneHydraulicPressBlock extends HorizontalKineticBlock implements IBE<ArcaneHydraulicPressBlockEntity>, IWrenchable {

    /** 上半格（y=16~32 的立方体部分）。 */
    private static final VoxelShape UPPER = Shapes.box(0.0D, 1.0D, 0.0D, 1.0D, 2.0D, 1.0D);
    /** 下半：与机械动力机械冲压机一致的轮廓/碰撞形状（并上上半格）。 */
    private static final VoxelShape LOWER_OUTLINE = Shapes.or(com.simibubi.create.AllShapes.MECHANICAL_PROCESSOR_SHAPE, UPPER);
    private static final VoxelShape LOWER_PLAYER = Shapes.or(com.simibubi.create.AllShapes.CASING_14PX.get(Direction.DOWN), UPPER);
    /** 两格高总轮廓（供扳手旋转等使用）。 */
    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 2.0D, 1.0D);

    public ArcaneHydraulicPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext ecc
                && ecc.getEntity() instanceof net.minecraft.world.entity.player.Player
                ? LOWER_PLAYER : LOWER_OUTLINE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        // 两侧都伸出传动轴（沿朝向轴的两个方向）
        return face.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 两格高：上方那一格必须可替换
        if (!context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced(context)) {
            return null;
        }
        // 和傀儡动力系统/红石发动机一致：旁边已有可对接的传动时，让旋转轴先对准它；潜行放置或没有邻居时按玩家朝向
        Direction preferred = getPreferredHorizontalFacing(context);
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        if (preferred != null && !sneaking) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, preferred);
        }
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                            net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockState(pos.above()).isAir()) {
            level.setBlock(pos.above(), com.mysterydynamics.ModBlocks.ARCANE_HYDRAULIC_PRESS_TOP.get().defaultBlockState(), 3);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArcaneHydraulicPressBlockEntity press) {
            press.markPlaced();
        }
    }

    @Override
    public void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos up = pos.above();
            if (level.getBlockState(up).is(com.mysterydynamics.ModBlocks.ARCANE_HYDRAULIC_PRESS_TOP.get())) {
                level.removeBlock(up, false);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public net.minecraft.world.InteractionResult onWrenched(BlockState state, net.minecraft.world.item.context.UseOnContext context) {
        Direction face = context.getClickedFace();
        net.minecraft.world.level.Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        if (face.getAxis() == Direction.Axis.Y) {
            BlockState rotated = getRotatedBlockState(state, face);
            if (!rotated.canSurvive(level, pos)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            com.simibubi.create.content.kinetics.base.KineticBlockEntity.switchToBlockState(level, pos, updateAfterWrenched(rotated, context));
            if (level.getBlockState(pos) != state) {
                IWrenchable.playRotateSound(level, pos);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArcaneHydraulicPressBlockEntity press) {
            boolean toggled = press.toggleDirection();
            if (context.getPlayer() != null) {
                String key = !toggled ? "mystery_dynamics.direction.blocked_other_generator"
                        : press.isReversed() ? "mystery_dynamics.direction.ccw"
                        : "mystery_dynamics.direction.cw";
                context.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable(key), true);
            }
            if (toggled) {
                IWrenchable.playRotateSound(level, pos);
            }
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // 模型交给 ArcaneHydraulicPressRenderer 画（基座 + 可动冲头）
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public Class<ArcaneHydraulicPressBlockEntity> getBlockEntityClass() {
        return ArcaneHydraulicPressBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArcaneHydraulicPressBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ARCANE_HYDRAULIC_PRESS_BE.get();
    }
}
