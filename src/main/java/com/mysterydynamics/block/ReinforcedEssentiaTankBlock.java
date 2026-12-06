package com.mysterydynamics.block;
import com.mysterydynamics.ModBlockEntities;

import com.mojang.serialization.MapCodec;
import com.mysterydynamics.MysteryDynamics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchApi;
import thaumcraft.api.wands.WandApi;

/**
 * 加固源质储罐：源质集成存储站的结构部件。
 *
 * <p>本身<b>不</b>储存源质，也不接源质管道——源质统一由整座存储站的主控方块实体管理。
 * 单独放置时只是装饰方块，需要正确工具才能掉落。</p>
 */
public class ReinforcedEssentiaTankBlock extends HorizontalDirectionalBlock {

    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public ReinforcedEssentiaTankBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FORMED, false));
    }

    @Override
    public MapCodec<ReinforcedEssentiaTankBlock> codec() {
        return simpleCodec(ReinforcedEssentiaTankBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide && state.getValue(FORMED)) {
            EssentiaIntegrationStructure.dismantleAround(level, pos);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!WandApi.isWand(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos origin = EssentiaIntegrationStructure.findOrigin(level, pos);
        if (origin == null || !EssentiaIntegrationStructure.isValid(level, origin)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!ResearchApi.isComplete(player, "INTEGRATED_ESSENTIA_STORAGE")) {
            return ItemInteractionResult.FAIL;
        }
        AspectList cost = new AspectList()
                .add(Aspect.AIR, 75)
                .add(Aspect.FIRE, 75)
                .add(Aspect.WATER, 75)
                .add(Aspect.EARTH, 75)
                .add(Aspect.ENTROPY, 75)
                .add(Aspect.ORDER, 75);
        if (!WandApi.consumeVis(stack, player, cost, true)) {
            return ItemInteractionResult.FAIL;
        }
        return EssentiaIntegrationStructure.form(level, origin)
                ? ItemInteractionResult.SUCCESS
                : ItemInteractionResult.FAIL;
    }
}
