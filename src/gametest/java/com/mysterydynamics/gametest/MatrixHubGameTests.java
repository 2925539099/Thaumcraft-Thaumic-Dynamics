package com.mysterydynamics.gametest;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.InfusionPillarBlock;
import com.mysterydynamics.block.MechanicalPillarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.events.InfusionEvent;
import thaumcraft.api.wands.WandApi;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.blockentities.PedestalBlockEntity;
import thaumcraft.common.blocks.InfusionAltarStructure;
import thaumcraft.common.registry.TCBlocks;
import thaumcraft.common.research.TCResearchManager;

/** 矩阵枢纽接进本体注魔的现有行为：祭坛材料、稳定度、风险、供料、节奏。 */
@GameTestHolder("mystery_dynamics")
@PrefixGameTestTemplate(false)
public final class MatrixHubGameTests {
    private static final String EMPTY = "empty";
    private static final int[][] CORNERS = {{0, 0}, {0, 2}, {2, 0}, {2, 2}};

    private MatrixHubGameTests() {
    }

    /** 祭坛蓝图，最低角在 min；前 custom 个角用本模组的建材。 */
    private static void build(Level level, BlockPos min, Block matrix, int custom) {
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(2, 2, 2))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        for (int i = 0; i < 4; i++) {
            BlockPos lower = min.offset(CORNERS[i][0], 0, CORNERS[i][1]);
            level.setBlock(lower, (i < custom ? ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get()
                    : TCBlocks.ARCANE_STONE_BRICKS.get()).defaultBlockState(), 3);
            level.setBlock(lower.above(), (i < custom ? ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get()
                    : TCBlocks.ARCANE_STONE.get()).defaultBlockState(), 3);
        }
        level.setBlock(min.offset(1, 0, 1), TCBlocks.INFUSION_PEDESTAL.get().defaultBlockState(), 3);
        level.setBlock(min.offset(1, 2, 1), matrix.defaultBlockState(), 3);
    }

    private static ItemStack wand() {
        ItemStack wand = WandApi.createWand("silverwood", "thaumium", false, false);
        for (Aspect aspect : Aspect.primals()) {
            WandApi.addVis(wand, aspect, WandApi.getMaxVis(wand), true);
        }
        return wand;
    }

    private static Player player(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        h.getLevel().addFreshEntity(player);
        TCResearchManager.complete(player, "INFUSION", false);
        return player;
    }

    private static boolean form(Level level, BlockPos min, Player player) {
        return InfusionAltarStructure.tryForm(level, min.offset(1, 2, 1), player, wand());
    }

    private static InfusionMatrixBlockEntity matrix(Level level, BlockPos min) {
        return (InfusionMatrixBlockEntity) level.getBlockEntity(min.offset(1, 2, 1));
    }

    /** 成型祭坛，加上海洋之心和两侧基座（羽毛、鹦鹉螺壳）。 */
    private static InfusionMatrixBlockEntity altar(GameTestHelper h, BlockPos min, Block matrix, int custom,
                                                   Player player) {
        Level level = h.getLevel();
        build(level, min, matrix, custom);
        h.assertTrue(form(level, min, player), "The altar did not form with " + custom + " custom corners");
        pedestal(level, min.offset(1, 0, 1), new ItemStack(Items.HEART_OF_THE_SEA));
        pedestal(level, min.offset(-2, 0, 1), new ItemStack(Items.FEATHER));
        pedestal(level, min.offset(4, 0, 1), new ItemStack(Items.NAUTILUS_SHELL));
        return matrix(level, min);
    }

    private static void pedestal(Level level, BlockPos pos, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof PedestalBlockEntity)) {
            level.setBlock(pos, TCBlocks.INFUSION_PEDESTAL.get().defaultBlockState(), 3);
        }
        ((PedestalBlockEntity) level.getBlockEntity(pos)).setItem(0, stack);
    }

    private static boolean start(InfusionMatrixBlockEntity matrix, Player player, int instability, AspectList essentia) {
        InfusionRecipe recipe = ThaumcraftApi.addInfusionCraftingRecipe("", new ItemStack(Items.DIAMOND), instability,
                essentia, new ItemStack(Items.HEART_OF_THE_SEA), new ItemStack(Items.FEATHER),
                new ItemStack(Items.NAUTILUS_SHELL));
        try {
            return matrix.craftingStart(player);
        } finally {
            ThaumcraftApi.removeCraftingRecipe(recipe);
        }
    }

    private static void setInstability(InfusionMatrixBlockEntity matrix, int value) {
        try {
            Field field = InfusionMatrixBlockEntity.class.getDeclaredField("instability");
            field.setAccessible(true);
            field.setInt(matrix, value);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    // ---------------------------------------------------------------- 祭坛

    @GameTest(template = EMPTY)
    public static void onlyTheHubTakesMechanicalCornersAndMixingNeedsResearch(GameTestHelper h) {
        Level level = h.getLevel();
        Player player = player(h);
        BlockPos plain = h.absolutePos(new BlockPos(6, 2, 6));
        build(level, plain, TCBlocks.INFUSION_MATRIX.get(), 4);
        h.assertTrue(!form(level, plain, player), "The plain matrix accepted mechanical corners");

        BlockPos stone = h.absolutePos(new BlockPos(14, 2, 6));
        build(level, stone, ModBlocks.MATRIX_HUB.get(), 0);
        h.assertTrue(form(level, stone, player) && matrix(level, stone).active(), "The hub refused the plain altar");

        BlockPos full = h.absolutePos(new BlockPos(22, 2, 6));
        build(level, full, ModBlocks.MATRIX_HUB.get(), 4);
        h.assertTrue(form(level, full, player) && matrix(level, full).active(), "The hub refused mechanical corners");
        for (int[] corner : CORNERS) {
            BlockPos lower = full.offset(corner[0], 0, corner[1]);
            h.assertTrue(level.getBlockState(lower).is(ModBlocks.INFUSION_PILLAR.get())
                            && !level.getBlockState(lower).getValue(InfusionPillarBlock.UPPER)
                            && level.getBlockState(lower.above()).getValue(InfusionPillarBlock.UPPER)
                            && level.getBlockEntity(lower) instanceof MechanicalPillarBlockEntity,
                    "A mechanical corner did not become a mechanical pillar");
        }

        BlockPos mixed = h.absolutePos(new BlockPos(30, 2, 6));
        build(level, mixed, ModBlocks.MATRIX_HUB.get(), 2);
        h.assertTrue(!form(level, mixed, player), "A mixed altar formed without research");
        TCResearchManager.complete(player, "MECHANICAL_PILLAR", false);
        h.assertTrue(form(level, mixed, player) && matrix(level, mixed).active(), "The mixed altar did not form");
        h.assertTrue(level.getBlockState(mixed).is(ModBlocks.INFUSION_PILLAR.get())
                        && level.getBlockState(mixed.offset(2, 0, 2)).is(TCBlocks.INFUSION_PILLAR.get()),
                "The mixed altar did not keep its materials apart");

        // 拆一根柱子还原两种建材，祭坛随之失效。
        level.destroyBlock(full, false);
        h.assertTrue(level.getBlockState(full).is(ModBlocks.ARCANE_MECHANICAL_CONSTRUCT.get())
                        && level.getBlockState(full.above()).is(ModBlocks.UNTUNED_ESSENTIA_SPLITTER.get())
                        && !matrix(level, full).validLocation(),
                "A broken mechanical pillar did not give back its blocks or the altar stayed valid");
        h.succeed();
    }

    // ---------------------------------------------------------------- 稳定度和风险

    @GameTest(template = EMPTY)
    public static void theHubAddsTenStabilityAndHalvesTheRecipeRisk(GameTestHelper h) {
        Player player = player(h);
        InfusionMatrixBlockEntity plain = altar(h, h.absolutePos(new BlockPos(8, 2, 8)),
                TCBlocks.INFUSION_MATRIX.get(), 0, player);
        InfusionMatrixBlockEntity hub = altar(h, h.absolutePos(new BlockPos(34, 2, 34)),
                ModBlocks.MATRIX_HUB.get(), 0, player);
        AtomicInteger announced = new AtomicInteger(Integer.MIN_VALUE);
        Consumer<InfusionEvent.Start> listener = event -> {
            if (event.matrixPos().equals(hub.getBlockPos())) {
                announced.set(event.instability());
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            h.assertTrue(start(plain, player, 9, new AspectList().add(Aspect.FIRE, 4))
                    && start(hub, player, 9, new AspectList().add(Aspect.FIRE, 4)), "The infusions did not start");
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        h.assertTrue(hub.symmetry() == plain.symmetry() - 10,
                "Symmetry " + hub.symmetry() + " next to " + plain.symmetry());
        h.assertTrue(plain.instability() == plain.symmetry() + 9, "The plain matrix changed: " + plain.instability());
        h.assertTrue(hub.instability() == hub.symmetry() + 4 && announced.get() == hub.instability(),
                "The hub starts at " + hub.instability() + ", announced " + announced.get() + ", symmetry "
                        + hub.symmetry());
        h.succeed();
    }

    /** 配方不稳定度 33 时每个缺源质的周期必定增长一次；枢纽两次才算一次。 */
    @GameTest(template = EMPTY, timeoutTicks = 160)
    public static void theHubGrowsInstabilityAtHalfTheRate(GameTestHelper h) {
        Player player = player(h);
        InfusionMatrixBlockEntity plain = altar(h, h.absolutePos(new BlockPos(8, 2, 8)),
                TCBlocks.INFUSION_MATRIX.get(), 0, player);
        InfusionMatrixBlockEntity hub = altar(h, h.absolutePos(new BlockPos(34, 2, 34)),
                ModBlocks.MATRIX_HUB.get(), 0, player);
        h.assertTrue(start(plain, player, 33, new AspectList().add(Aspect.FIRE, 4))
                && start(hub, player, 33, new AspectList().add(Aspect.FIRE, 4)), "The infusions did not start");
        // 负数不会触发注魔事故，结果因此是确定的。
        setInstability(plain, -50);
        setInstability(hub, -50);
        h.runAfterDelay(120, () -> {
            int plainGrowth = plain.instability() + 50;
            int hubGrowth = hub.instability() + 50;
            h.assertTrue(plainGrowth >= 11 && plainGrowth <= 13, "The plain matrix grew by " + plainGrowth);
            h.assertTrue(Math.abs(hubGrowth * 2 - plainGrowth) <= 2, "The hub grew by " + hubGrowth + ", plain "
                    + plainGrowth);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- 供料和节奏

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void mechanicalPillarsFeedTheHubAndSpeedItUp(GameTestHelper h) {
        Player player = player(h);
        Level level = h.getLevel();
        BlockPos min = h.absolutePos(new BlockPos(20, 2, 20));
        InfusionMatrixBlockEntity hub = altar(h, min, ModBlocks.MATRIX_HUB.get(), 4, player);
        h.assertTrue(start(hub, player, 0, new AspectList().add(Aspect.FIRE, 8)), "The infusion did not start");
        setInstability(hub, -50);
        int filled = 0;
        for (int[] corner : CORNERS) {
            var pillar = (MechanicalPillarBlockEntity) level.getBlockEntity(min.offset(corner[0], 0, corner[1]));
            h.assertTrue(pillar.addToContainer(Aspect.WATER, 1) == 1, "A pillar took essentia that is not needed");
            filled += 3 - pillar.addToContainer(Aspect.FIRE, 3);
        }
        h.assertTrue(filled == 8, "The four pillars hold " + filled + " for a need of 8");
        h.runAfterDelay(34, () -> h.assertTrue(hub.remainingEssentia().visSize() == 0,
                "34 ticks with four pillars left " + hub.remainingEssentia().visSize() + " essentia"));
        h.runAfterDelay(180, () -> {
            h.assertTrue(!hub.crafting() && ((PedestalBlockEntity) level.getBlockEntity(min.offset(1, 0, 1)))
                    .heldStack().is(Items.DIAMOND), "The fed infusion did not finish");
            h.succeed();
        });
    }
}
