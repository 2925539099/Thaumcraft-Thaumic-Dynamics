package com.mysterydynamics.block;

import com.mysterydynamics.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 奥法液压机的上半格：真实方块，占住第二格（满格碰撞箱），不可见（由下方方块实体的渲染器画模型）。
 * 破坏它时连同下方主机一起拆掉并掉落主机物品。
 */
public class ArcaneHydraulicPressTopBlock extends Block {

    public ArcaneHydraulicPressTopBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos belowPos = pos.below();
            BlockState below = level.getBlockState(belowPos);
            if (below.is(ModBlocks.ARCANE_HYDRAULIC_PRESS.get())) {
                if (player == null || !player.isCreative()) {
                    Block.dropResources(below, level, belowPos);
                }
                level.removeBlock(belowPos, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
