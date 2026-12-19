package com.mysterydynamics.gametest;

import java.util.HashMap;
import java.util.Map;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.ArcaneTurbineBlock;
import com.mysterydynamics.block.ArcaneTurbineBlockEntity;
import com.mysterydynamics.block.EssentiaIntegrationBlockEntity;
import com.mysterydynamics.block.EssentiaIntegrationStructure;
import com.mysterydynamics.block.InfernalBoilerBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeControllerBlockEntity;
import com.mysterydynamics.compat.InfernalBoilerStructure;
import com.mysterydynamics.compat.LargeCentrifugeStructure;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.registry.TCBlocks;

/** 多方块结构的现有行为：成型、存取、拆解还原。重构前先锁住。 */
@GameTestHolder("mystery_dynamics")
@PrefixGameTestTemplate(false)
public final class StructureGameTests {
    private static final String EMPTY = "empty";

    private StructureGameTests() {
    }

    // ---------------------------------------------------------------- 源质集成站

    private static void buildStation(Level level, BlockPos origin, int rotation) {
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    int side = (rotation & 1) == 0 ? x : z;
                    Block block = y == 0 || y == 1 && side == 0 ? ModBlocks.ENGINEERING_CONSTRUCT.get()
                            : side == 0 ? Blocks.AIR : ModBlocks.REINFORCED_ESSENTIA_TANK.get();
                    level.setBlock(origin.offset(x, y, z), block.defaultBlockState(), 3);
                }
            }
        }
    }

    @GameTest(template = EMPTY)
    public static void stationFormsInBothAxesKeepsEssentiaAndRestoresItsBlocks(GameTestHelper h) {
        Level level = h.getLevel();
        for (int rotation = 0; rotation < 2; rotation++) {
            BlockPos origin = h.absolutePos(new BlockPos(6 + rotation * 10, 2, 6));
            buildStation(level, origin, rotation);
            Map<BlockPos, BlockState> before = snapshot(level, origin.offset(-2, 0, -2), origin.offset(2, 3, 2));
            h.assertTrue(origin.equals(EssentiaIntegrationStructure.findOrigin(level, origin.offset(1, 2, 1))),
                    "Clicking a corner tank did not find the station");
            h.assertTrue(EssentiaIntegrationStructure.form(level, origin), "The station did not form");
            int ports = 0;
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 2, 1))) {
                if (!(level.getBlockEntity(pos) instanceof EssentiaIntegrationBlockEntity part)) {
                    throw new net.minecraft.gametest.framework.GameTestAssertException("No station part at " + pos);
                }
                for (Direction side : Direction.values()) {
                    if (part.isConnectable(side)) {
                        ports++;
                        h.assertTrue(part.addEssentia(Aspect.FIRE, 2, side) == 2, "A port refused essentia");
                        h.assertTrue(part.addEssentia(Aspect.FIRE, 2, side.getOpposite()) == 0,
                                "A port took essentia from its inner side");
                    }
                }
            }
            h.assertTrue(ports == 6, "The station has " + ports + " port faces, not 6");
            var station = (EssentiaIntegrationBlockEntity) level.getBlockEntity(origin);
            h.assertTrue(station.containerContains(Aspect.FIRE) == 12, "The ports do not share one store");
            CompoundTag saved = station.saveWithFullMetadata(level.registryAccess());
            var loaded = (EssentiaIntegrationBlockEntity) net.minecraft.world.level.block.entity.BlockEntity
                    .loadStatic(origin, station.getBlockState(), saved, level.registryAccess());
            h.assertTrue(loaded.isFormed() && loaded.containerContains(Aspect.FIRE) == 12
                    && loaded.getRotation() == station.getRotation(), "The saved station lost its state");
            EssentiaIntegrationStructure.dismantleAround(level, origin.offset(1, 1, 1));
            assertSame(h, before, level, "station " + rotation);
        }
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void twoStationsSideBySideDismantleOnlyTheirOwn(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos first = h.absolutePos(new BlockPos(6, 2, 6));
        BlockPos second = first.offset(3, 0, 0);
        buildStation(level, first, 0);
        buildStation(level, second, 0);
        h.assertTrue(EssentiaIntegrationStructure.form(level, first)
                && EssentiaIntegrationStructure.form(level, second), "The stations did not form");
        EssentiaIntegrationStructure.dismantleAround(level, first.offset(1, 1, 0));
        h.assertTrue(level.getBlockState(first).is(ModBlocks.ENGINEERING_CONSTRUCT.get())
                        && level.getBlockEntity(second) instanceof EssentiaIntegrationBlockEntity other && other.isFormed()
                        && level.getBlockState(second.offset(-1, 1, 0)).is(ModBlocks.ESSENTIA_INTEGRATION_STATION.get()),
                "Breaking one station touched its neighbour");
        h.succeed();
    }

    // ---------------------------------------------------------------- 大型离心机

    private static void buildCentrifuge(Level level, BlockPos center, int rotation) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Block block = x == 0 && z == 0 ? AllBlocks.MECHANICAL_BEARING.get()
                        : x == 0 && z == -1 ? TCBlocks.ALCHEMICAL_CONSTRUCT.get() : TCBlocks.ARCANE_STONE_BRICKS.get();
                level.setBlock(LargeCentrifugeStructure.world(center, x, -1, z, rotation), block.defaultBlockState(), 3);
            }
        }
        level.setBlock(center, TCBlocks.ALCHEMICAL_CONSTRUCT.get().defaultBlockState(), 3);
        level.setBlock(center.above(), AllBlocks.CLUTCH.get().defaultBlockState(), 3);
    }

    @GameTest(template = EMPTY)
    public static void centrifugeFormsInFourDirectionsAndRestoresItsBlocks(GameTestHelper h) {
        Level level = h.getLevel();
        for (int rotation = 0; rotation < 4; rotation++) {
            BlockPos center = h.absolutePos(new BlockPos(5 + rotation * 9, 4, 5));
            buildCentrifuge(level, center, rotation);
            Map<BlockPos, BlockState> before = snapshot(level, center.offset(-2, -1, -2), center.offset(2, 1, 2));
            LargeCentrifugeStructure.Match match = LargeCentrifugeStructure.find(level, center.above());
            h.assertTrue(match != null && match.center().equals(center) && match.rotation() == rotation,
                    "The centrifuge was not found in rotation " + rotation + ": " + match);
            h.assertTrue(LargeCentrifugeStructure.form(level, match)
                            && level.getBlockEntity(center) instanceof LargeCentrifugeControllerBlockEntity controller
                            && controller.rotation() == rotation, "The centrifuge did not form");
            LargeCentrifugeStructure.dismantle(level, center, rotation);
            for (var entry : before.entrySet()) {
                h.assertTrue(level.getBlockState(entry.getKey()).is(entry.getValue().getBlock()),
                        "Rotation " + rotation + " did not restore " + entry.getValue());
            }
        }
        h.succeed();
    }

    /** 强启红石 + 128 RPM：每单位要素产出一单位它的组成要素，数量守恒。 */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void centrifugeSplitsEveryUnitIntoOneComponent(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos center = h.absolutePos(new BlockPos(8, 4, 8));
        buildCentrifuge(level, center, 0);
        LargeCentrifugeStructure.form(level, LargeCentrifugeStructure.find(level, center));
        var controller = (LargeCentrifugeControllerBlockEntity) level.getBlockEntity(center);
        BlockPos motor = center.above(2);
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.DOWN), 3);
        ((SmartBlockEntity) level.getBlockEntity(motor)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(128);
        h.assertTrue(controller.addEssentia(Aspect.ENERGY, 8) == 8, "The centrifuge refused essentia");
        BlockPos control = LargeCentrifugeStructure.world(center, 1, -1, -1, 0);
        h.runAfterDelay(20, () -> {
            h.assertTrue(controller.speed() == 128.0F, "The input turns at " + controller.speed());
            h.assertTrue(controller.storedOutput() == 0, "It started below its capacity without redstone");
            level.setBlock(control.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        });
        h.runAfterDelay(150, () -> {
            Aspect made = controller.outputAspect();
            h.assertTrue(controller.storedInput() == 0 && controller.storedOutput() == 8
                            && Aspect.ENERGY.components().contains(made),
                    "8 units became " + controller.storedOutput() + " of " + made + ", " + controller.storedInput()
                            + " left");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- 炼狱锅炉

    private static void buildBoiler(Level level, BlockPos origin, int rotation, Block construct) {
        Block n = Blocks.NETHER_BRICKS;
        Block o = Blocks.OBSIDIAN;
        Block t = TCBlocks.THAUMIUM_BLOCK.get();
        Block l = Blocks.LAVA;
        Block[][][] layers = {
                {{n, o, o, n}, {o, o, o, o}, {o, o, o, o}, {n, o, o, n}},
                {{n, o, o, n}, {o, l, construct, o}, {o, l, TCBlocks.ALCHEMICAL_FURNACE.get(), o},
                        {n, TCBlocks.WARDED_GLASS.get(), o, n}},
                {{t, t, t, n}, {t, t, t, o}, {t, t, t, o}, {n, o, o, n}}};
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 4; z++) {
                for (int x = 0; x < 4; x++) {
                    level.setBlock(InfernalBoilerStructure.world(origin, x, y, z, rotation),
                            layers[y][z][x].defaultBlockState(), 2);
                }
            }
        }
        for (int y = 3; y <= 4; y++) {
            for (int x = 0; x <= 2; x++) {
                for (int z = 0; z <= 2; z++) {
                    level.setBlock(InfernalBoilerStructure.world(origin, x, y, z, rotation), t.defaultBlockState(), 2);
                }
            }
        }
    }

    @GameTest(template = EMPTY)
    public static void boilerFormsInFourDirectionsAndGivesBackWhatWasBuiltIn(GameTestHelper h) {
        Level level = h.getLevel();
        for (int rotation = 0; rotation < 4; rotation++) {
            BlockPos origin = h.absolutePos(new BlockPos(6 + rotation * 11, 2, 8));
            // 高级构材也能用，拆的时候要原样还回来。
            buildBoiler(level, origin, rotation, TCBlocks.ADVANCED_ALCHEMICAL_CONSTRUCT.get());
            Map<BlockPos, BlockState> before = snapshot(level, origin.offset(-4, 0, -4), origin.offset(4, 5, 4));
            BlockPos glass = InfernalBoilerStructure.world(origin, 1, 1, 3, rotation);
            h.assertTrue(glass.equals(InfernalBoilerStructure.findGlass(level, origin)),
                    "The boiler was not found in rotation " + rotation);
            h.assertTrue(InfernalBoilerStructure.form(level, glass), "The boiler did not form");
            InfernalBoilerBlockEntity boiler = InfernalBoilerStructure.findController(level, origin);
            h.assertTrue(boiler != null && boiler.hasFormation() && boiler.rotation() == rotation
                    && boiler.boilerOrigin().equals(origin), "The formed boiler has no controller");
            boiler.addToContainer(Aspect.FIRE, 300);
            boiler.addToContainer(Aspect.WATER, 5);
            h.assertTrue(boiler.fireEssentia() == InfernalBoilerBlockEntity.MAX_FIRE_ESSENTIA && boiler.isOverclock()
                    && !boiler.takeFromContainer(Aspect.FIRE, -1), "The fire essentia store is wrong");
            var loaded = (InfernalBoilerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                    boiler.getBlockPos(), boiler.getBlockState(), boiler.saveWithFullMetadata(level.registryAccess()),
                    level.registryAccess());
            h.assertTrue(loaded.fireEssentia() == boiler.fireEssentia() && loaded.boilerOrigin().equals(origin)
                            && loaded.originalStates().equals(boiler.originalStates()),
                    "The saved boiler lost its state");
            InfernalBoilerStructure.dismantle(level, origin, rotation, boiler.originalStates());
            assertSame(h, before, level, "boiler " + rotation);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- 奥法涡轮机

    private static void turbine(Level level, BlockPos pos, Direction facing) {
        BlockState state = ModBlocks.ARCANE_TURBINE.get().defaultBlockState().setValue(ArcaneTurbineBlock.FACING, facing);
        level.setBlock(pos, state.setValue(ArcaneTurbineBlock.HALF, DoubleBlockHalf.LOWER), 3);
        level.setBlock(pos.above(), state.setValue(ArcaneTurbineBlock.HALF, DoubleBlockHalf.UPPER), 3);
    }

    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void everyTurbineOnATankCountsOnceAsAnEngine(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos min = h.absolutePos(new BlockPos(8, 2, 8));
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(1, 2, 1))) {
            level.setBlock(pos, AllBlocks.FLUID_TANK.getDefaultState(), 3);
        }
        h.runAfterDelay(10, () -> {
            turbine(level, min.offset(-1, 0, 0), Direction.WEST);
            turbine(level, min.offset(2, 0, 1), Direction.EAST);
            turbine(level, min.offset(0, 1, 2), Direction.SOUTH);
            // 斜角不贴着储罐，不算。
            turbine(level, min.offset(-1, 0, -1), Direction.WEST);
        });
        h.runAfterDelay(35, () -> {
            FluidTankBlockEntity tank = ((FluidTankBlockEntity) level.getBlockEntity(min)).getControllerBE();
            h.assertTrue(tank.getTotalTankSize() == 12, "The tank has " + tank.getTotalTankSize() + " blocks");
            h.assertTrue(ArcaneTurbineBlockEntity.countTurbinesForTank(tank) == 3 && tank.boiler.attachedEngines == 3,
                    "3 turbines count as " + ArcaneTurbineBlockEntity.countTurbinesForTank(tank) + ", boiler "
                            + tank.boiler.attachedEngines);
            // Create 自己重新评估锅炉时也要算上涡轮机，而且数量没变时不报变化。
            h.assertTrue(!tank.boiler.evaluate(tank) && tank.boiler.attachedEngines == 3,
                    "Create's own count gives " + tank.boiler.attachedEngines);
            level.destroyBlock(min.offset(-1, 0, 0), false);
        });
        h.runAfterDelay(60, () -> {
            FluidTankBlockEntity tank = ((FluidTankBlockEntity) level.getBlockEntity(min)).getControllerBE();
            h.assertTrue(ArcaneTurbineBlockEntity.countTurbinesForTank(tank) == 2 && tank.boiler.attachedEngines == 2,
                    "A removed turbine still counts: boiler " + tank.boiler.attachedEngines);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- 工具

    private static Map<BlockPos, BlockState> snapshot(Level level, BlockPos from, BlockPos to) {
        Map<BlockPos, BlockState> states = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            states.put(pos.immutable(), level.getBlockState(pos));
        }
        return states;
    }

    private static void assertSame(GameTestHelper h, Map<BlockPos, BlockState> before, Level level, String what) {
        before.forEach((pos, state) -> h.assertTrue(level.getBlockState(pos).equals(state),
                "The " + what + " left " + level.getBlockState(pos) + " instead of " + state));
    }
}
