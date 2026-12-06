package com.mysterydynamics.mixin;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.InfusionPillarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.blockentities.PedestalBlockEntity;
import thaumcraft.common.blocks.InfusionAltarStructure;
import thaumcraft.common.network.LegacyNetworkEffects;
import thaumcraft.common.registry.TCBlocks;
import thaumcraft.common.research.TCResearchManager;

/**
 * 注魔祭坛成型：允许原版建材与本模组建材<b>混合</b>搭建。
 *
 * <p>原版 {@code matches()} 只认「底层四角奥术石砖 + 第二层四角奥术石」。
 * 本 mixin 只在一个角出现本模组建材时才接管，逐角判定：</p>
 *
 * <ul>
 *   <li>底层四角：奥术石砖 <b>或</b> 奥法机械构材</li>
 *   <li>第二层四角：奥术石 <b>或</b> 未调配源质分流端</li>
 * </ul>
 *
 * <p>{@code form()} 按该角底层的建材决定放哪种柱子：原版建材 → 原版注魔柱，
 * 本模组建材 → 本模组注魔柱。全程没有本模组建材时完全不接管，原版行为不变。</p>
 */
@Mixin(InfusionAltarStructure.class)
public abstract class InfusionAltarStructureMixin {

    /** 解锁「机械注魔桩」研究后才能用混搭建材成型。 */
    private static final String PILLAR_RESEARCH = "MECHANICAL_PILLAR";

    /** 成型时当前操作的玩家（{@code matches/form} 本身拿不到玩家，靠 tryForm 期间暂存）。 */
    private static final ThreadLocal<Player> FORMING_PLAYER = new ThreadLocal<>();

    @Inject(method = "tryForm", at = @At("HEAD"))
    private static void mysterydynamics$capturePlayer(Level level, BlockPos clicked, Player player,
                                                      ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        FORMING_PLAYER.set(player);
    }

    @Inject(method = "tryForm", at = @At("RETURN"))
    private static void mysterydynamics$releasePlayer(Level level, BlockPos clicked, Player player,
                                                      ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        FORMING_PLAYER.remove();
    }

    /** 混搭 = 四角里既有原版建材、也有本模组建材。 */
    private static boolean mysterydynamics$isMixed(Level level, BlockPos min) {
        int custom = 0;
        int vanilla = 0;
        int[][] corners = {{0, 0}, {0, 2}, {2, 0}, {2, 2}};
        for (int[] corner : corners) {
            if (level.getBlockState(min.offset(corner[0], 0, corner[1]))
                    .is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())) {
                custom++;
            } else {
                vanilla++;
            }
        }
        return custom > 0 && vanilla > 0;
    }

    private static boolean mysterydynamics$playerHasPillarResearch() {
        Player player = FORMING_PLAYER.get();
        return player != null && TCResearchManager.has(player, PILLAR_RESEARCH);
    }

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private static void mysterydynamics$matches(Level level, BlockPos min, CallbackInfoReturnable<Boolean> cir) {
        // 只有核心是矩阵枢纽、且四角出现本模组建材时才接管
        if (!mysterydynamics$isHubAt(level, min.offset(1, 2, 1)) || !mysterydynamics$usesCustomMaterials(level, min)) {
            return;
        }
        // 混搭形态需要解锁「机械注魔桩」研究；纯原版建材不会走到这里，纯本模组建材不受此限
        if (mysterydynamics$isMixed(level, min) && !mysterydynamics$playerHasPillarResearch()) {
            cir.setReturnValue(false);
            return;
        }
        for (int layer = 0; layer < 3; layer++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos pos = min.offset(x, layer, z);
                    boolean center = x == 1 && z == 1;
                    boolean corner = x != 1 && z != 1;
                    BlockState state = level.getBlockState(pos);
                    if (layer == 2 && center) {
                        if (!(level.getBlockEntity(pos) instanceof InfusionMatrixBlockEntity)) {
                            cir.setReturnValue(false);
                            return;
                        }
                    } else if (layer == 0 && center) {
                        if (!(level.getBlockEntity(pos) instanceof PedestalBlockEntity)) {
                            cir.setReturnValue(false);
                            return;
                        }
                    } else if (corner && layer == 2) {
                        if (!state.isAir()) {
                            cir.setReturnValue(false);
                            return;
                        }
                    } else if (corner) {
                        // 每个角必须成对：构材上面是分流端，奥术石砖上面是奥术石。
                        // 混搭成对以外的组合会在拆柱时换成另一种建材（奥术石变分流端、分流端被吞）。
                        BlockState lowerState = layer == 0 ? state : level.getBlockState(pos.below());
                        BlockState upperState = layer == 0 ? level.getBlockState(pos.above()) : state;
                        boolean customPair = lowerState.is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())
                                && upperState.is(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get());
                        boolean vanillaPair = lowerState.is(TCBlocks.ARCANE_STONE_BRICKS.get())
                                && upperState.is(TCBlocks.ARCANE_STONE.get());
                        boolean ok = customPair || vanillaPair;
                        if (!ok) {
                            cir.setReturnValue(false);
                            return;
                        }
                    } else if (!state.isAir()) {
                        cir.setReturnValue(false);
                        return;
                    }
                }
            }
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "form", at = @At("HEAD"), cancellable = true)
    private static void mysterydynamics$form(ServerLevel level, BlockPos min, CallbackInfo ci) {
        if (!mysterydynamics$isHubAt(level, min.offset(1, 2, 1)) || !mysterydynamics$usesCustomMaterials(level, min)) {
            return;
        }
        int[][] data = {{0, 0, 2}, {0, 2, 3}, {2, 0, 4}, {2, 2, 5}};
        for (int[] entry : data) {
            BlockPos lower = min.offset(entry[0], 0, entry[1]);
            BlockPos upper = lower.above();
            // 先记下该角两种建材的方块状态：成型粒子要用它（普通立方体模型，粒子贴图一定在），
            // 不能用注魔柱本身——obj 模型/不可见模型直接当粒子源会出现缺失贴图格。
            int lowerParticle = Block.getId(level.getBlockState(lower));
            int upperParticle = Block.getId(level.getBlockState(upper));
            // 该角是用哪种建材搭的，就放哪种柱子
            boolean custom = level.getBlockState(lower).is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get());
            if (custom) {
                level.setBlock(lower, ModBlocks.INFUSION_PILLAR.get().defaultBlockState()
                        .setValue(InfusionPillarBlock.UPPER, Boolean.FALSE)
                        .setValue(InfusionPillarBlock.ORIENTATION, entry[2]), 3);
                level.setBlock(upper, ModBlocks.INFUSION_PILLAR.get().defaultBlockState()
                        .setValue(InfusionPillarBlock.UPPER, Boolean.TRUE)
                        .setValue(InfusionPillarBlock.ORIENTATION, entry[2]), 3);
            } else {
                level.setBlock(lower, TCBlocks.INFUSION_PILLAR.get().defaultBlockState()
                        .setValue(thaumcraft.common.blocks.InfusionPillarBlock.UPPER, Boolean.FALSE)
                        .setValue(thaumcraft.common.blocks.InfusionPillarBlock.ORIENTATION, entry[2]), 3);
                level.setBlock(upper, TCBlocks.INFUSION_PILLAR.get().defaultBlockState()
                        .setValue(thaumcraft.common.blocks.InfusionPillarBlock.UPPER, Boolean.TRUE)
                        .setValue(thaumcraft.common.blocks.InfusionPillarBlock.ORIENTATION, entry[2]), 3);
            }
            mysterydynamics$formationEffect(level, lower, lowerParticle);
            mysterydynamics$formationEffect(level, upper, upperParticle);
        }
        BlockPos matrixPos = min.offset(1, 2, 1);
        if (level.getBlockEntity(matrixPos) instanceof InfusionMatrixBlockEntity matrix) {
            matrix.activate();
        }
        level.playSound(null, min, SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "wand")), SoundSource.BLOCKS, 1.0F, 1.0F);
        ci.cancel();
    }

    /** 结构核心是否是矩阵枢纽（只有它才允许本模组的自定义/混合搭法）。 */
    private static boolean mysterydynamics$isHubAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.MATRIX_HUB.get());
    }

    /** 四个角的底层或第二层只要出现本模组建材，就由本 mixin 接管。 */
    private static boolean mysterydynamics$usesCustomMaterials(Level level, BlockPos min) {
        int[][] data = {{0, 0}, {0, 2}, {2, 0}, {2, 2}};
        for (int[] corner : data) {
            BlockPos lower = min.offset(corner[0], 0, corner[1]);
            BlockPos upper = lower.above();
            if (level.getBlockState(lower).is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())
                    || level.getBlockState(upper).is(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 与原版相同的两段成型效果（闪光 + 方块破碎粒子）。
     *
     * @param stateId 被替换掉的<b>建材</b>方块状态 id —— 用它做粒子源，普通立方体模型，
     *                粒子贴图一定存在；这里不能传注魔柱本身（obj 模型 / 不可见模型）。
     */
    private static void mysterydynamics$formationEffect(ServerLevel level, BlockPos pos, int stateId) {
        LegacyNetworkEffects.blockSparkle(level, pos, 11960575, 2);
        level.levelEvent(2001, pos, stateId);
    }
}
