package com.mysterydynamics.block;

import com.mysterydynamics.ModBlockEntities;
import com.mysterydynamics.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

/**
 * 注魔柱：与神秘原版 {@code thaumcraft:infusion_pillar} 完全一致的结构。
 *
 * <p>两格结构：下格（{@code upper=false}）渲染 2 格高的 obj 模型，上格（{@code upper=true}）不可见。
 * 破坏时和原版一样<b>按上下半段掉落各自的组成方块</b>——下格掉奥法机械构材、上格掉未调配源质分流端，
 * 对应原版的「下格掉奥术石砖、上格掉奥术石」。</p>
 */
public class InfusionPillarBlock extends Block implements EntityBlock {

    public static final BooleanProperty UPPER = BooleanProperty.create("upper");
    public static final IntegerProperty ORIENTATION = IntegerProperty.create("orientation", 2, 5);

    private static final Direction[] ORIENTATION_DIRECTIONS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    /** 防止移除另一半时递归处理。 */
    private static final ThreadLocal<Boolean> RESTORING = ThreadLocal.withInitial(() -> false);

    public InfusionPillarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(UPPER, Boolean.FALSE)
                .setValue(ORIENTATION, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UPPER, ORIENTATION);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(UPPER) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    /** 只有下半格挂方块实体（源质通道），上半格只用于结构判定。 */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(UPPER) ? null : new MechanicalPillarBlockEntity(pos, state);
    }

    /** 下半格按炼金塔的节拍从相邻管道拉取注魔所需的源质。 */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(UPPER)
                || type != ModBlockEntities.MECHANICAL_PILLAR_BE.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof MechanicalPillarBlockEntity pillar) {
                MechanicalPillarBlockEntity.serverTick(lvl, pos, st, pillar);
            }
        };
    }

    /** 上半格破坏时一并处理下半格（复用 onRemove 的整根逻辑）。 */
    public static int orientationFor(Direction direction) {
        for (int i = 0; i < ORIENTATION_DIRECTIONS.length; i++) {
            if (ORIENTATION_DIRECTIONS[i] == direction) {
                return 2 + i;
            }
        }
        return 2;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(UPPER, Boolean.FALSE)
                .setValue(ORIENTATION, orientationFor(context.getHorizontalDirection()));
    }

    /**
     * 破坏逻辑沿用炼狱锅炉那一套：<b>不直接掉落，而是把整根柱子恢复成原来的两种材料</b>。
     *
     * <p>下格恢复成奥法机械构材、上格恢复成未调配源质分流端（对应原版下格奥术石砖、
     * 上格奥术石）。恢复是幂等的：目标位置已被别的方块占用时不覆盖，因此重复触发无副作用。
     * 玩家再拆这两个方块就能拿到对应物品。</p>
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && !level.isClientSide && !moved && !RESTORING.get()) {
            RESTORING.set(true);
            try {
                boolean upperHalf = state.getValue(UPPER);
                BlockPos lower = upperHalf ? pos.below() : pos;
                BlockPos upper = lower.above();
                // 被破坏的这一格总是恢复；另一半只在它确实还是配对的另一半柱子时才恢复，
                // 否则一根落单的半截柱子每拆一次就会凭空多出一块建材。
                BlockPos partner = upperHalf ? lower : upper;
                BlockState partnerState = level.getBlockState(partner);
                boolean partnerIsPair = partnerState.is(ModBlocks.INFUSION_PILLAR.get())
                        && partnerState.getValue(UPPER) != upperHalf;
                if (!upperHalf || partnerIsPair) {
                    restore(level, lower, ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get().defaultBlockState());
                }
                if (upperHalf || partnerIsPair) {
                    restore(level, upper, ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get().defaultBlockState());
                }
            } finally {
                RESTORING.set(false);
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    /** 只覆盖仍是注魔柱或已经空了的位置（参考锅炉的 dismantle.restore）。 */
    private static void restore(Level level, BlockPos pos, BlockState restored) {
        BlockState current = level.getBlockState(pos);
        if (!current.isAir() && !current.is(ModBlocks.INFUSION_PILLAR.get())) {
            return;
        }
        level.setBlock(pos, restored, 3);
        // 破坏粒子用恢复出来的建材方块状态：普通立方体模型，粒子贴图一定存在
        // （注魔柱本身是 obj 模型、上半格更是不可见模型，直接用它会出现缺失贴图格）。
        level.levelEvent(2001, pos, Block.getId(restored));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction facing = ORIENTATION_DIRECTIONS[Math.max(0, Math.min(3, state.getValue(ORIENTATION) - 2))];
        return state.setValue(ORIENTATION, orientationFor(rotation.rotate(facing)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = ORIENTATION_DIRECTIONS[Math.max(0, Math.min(3, state.getValue(ORIENTATION) - 2))];
        return state.setValue(ORIENTATION, orientationFor(mirror.mirror(facing)));
    }
}
