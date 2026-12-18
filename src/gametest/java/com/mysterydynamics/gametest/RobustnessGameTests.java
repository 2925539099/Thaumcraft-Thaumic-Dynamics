package com.mysterydynamics.gametest;

import com.mysterydynamics.ModBlockEntities;
import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.ArcaneTurbineBlock;
import com.mysterydynamics.block.EssentiaIntegrationBlockEntity;
import com.mysterydynamics.block.EssentiaIntegrationStructure;
import com.mysterydynamics.block.InfernalBoilerBlockEntity;
import com.mysterydynamics.block.LargeCentrifugeControllerBlockEntity;
import com.mysterydynamics.block.MechanicalPillarBlockEntity;
import com.mysterydynamics.compat.BlockScan;
import com.mysterydynamics.compat.InfernalBoilerStructure;
import com.mysterydynamics.compat.LargeCentrifugeStructure;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blockentities.ArcaneAlembicBlockEntity;
import thaumcraft.common.registry.TCBlocks;

/** 2026-12 全家审计里修掉的问题。 */
@GameTestHolder("mystery_dynamics")
@PrefixGameTestTemplate(false)
public final class RobustnessGameTests {
    private static final String EMPTY = "empty";

    private RobustnessGameTests() {
    }

    /** 朝向 0 的站：端口在东西两侧的底层。 */
    private static EssentiaIntegrationBlockEntity station(GameTestHelper h, BlockPos origin) {
        Level level = h.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 2, 1))) {
            int y = pos.getY() - origin.getY();
            Block block = y == 0 || y == 1 && pos.getX() == origin.getX() ? ModBlocks.ENGINEERING_CONSTRUCT.get()
                    : pos.getX() == origin.getX() ? Blocks.AIR : ModBlocks.REINFORCED_ESSENTIA_TANK.get();
            level.setBlock(pos, block.defaultBlockState(), 3);
        }
        h.assertTrue(EssentiaIntegrationStructure.form(level, origin), "The station did not form");
        return part(level, origin);
    }

    private static EssentiaIntegrationBlockEntity part(Level level, BlockPos pos) {
        return (EssentiaIntegrationBlockEntity) level.getBlockEntity(pos);
    }

    private static int stationBlocks(Level level, BlockPos origin) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 2, 1))) {
            if (level.getBlockState(pos).is(ModBlocks.ESSENTIA_INTEGRATION_STATION.get())) {
                count++;
            }
        }
        return count;
    }

    @GameTest(template = EMPTY)
    public static void containersReturnWhatTheyDidNotTake(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(6, 2, 6));
        EssentiaIntegrationBlockEntity station = station(h, origin);
        h.assertTrue(station.addToContainer(Aspect.FIRE, 5) == 0 && station.containerContains(Aspect.FIRE) == 5,
                "The station took 5 but did not answer 0 left");
        h.assertTrue(part(level, origin.above()).addToContainer(Aspect.FIRE, 5) == 5
                && station.containerContains(Aspect.FIRE) == 5, "An inner block has to give everything back");
        var boiler = new InfernalBoilerBlockEntity(ModBlockEntities.INFERNAL_BOILER_BE.get(),
                origin, ModBlocks.INFERNAL_BOILER.get().defaultBlockState());
        h.assertTrue(boiler.addToContainer(Aspect.WATER, 5) == 5, "The boiler has to give water back");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aPillarGivesAllOrNothing(GameTestHelper h) {
        var pillar = new MechanicalPillarBlockEntity(h.absolutePos(new BlockPos(1, 2, 1)),
                ModBlockEntities.MECHANICAL_PILLAR_BE.get().getValidBlocks().iterator().next().defaultBlockState());
        pillar.setAspects(new AspectList().add(Aspect.FIRE, 5).add(Aspect.WATER, 1));
        h.assertTrue(!pillar.takeFromContainer(new AspectList().add(Aspect.FIRE, 3).add(Aspect.WATER, 2))
                && pillar.containerContains(Aspect.FIRE) == 5, "A refused request still cost "
                + (5 - pillar.containerContains(Aspect.FIRE)) + " fire");
        h.assertTrue(pillar.takeFromContainer(new AspectList().add(Aspect.FIRE, 3).add(Aspect.WATER, 1))
                && pillar.containerContains(Aspect.FIRE) == 2, "A possible request was refused");
        h.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void portsPullOnlyThroughTheirOuterFace(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(8, 3, 8));
        EssentiaIntegrationBlockEntity station = station(h, origin);
        // 一台贴着端口朝外的面，一台贴着角上端口的北面
        ArcaneAlembicBlockEntity outside = alembic(level, origin.offset(2, 0, 0));
        ArcaneAlembicBlockEntity beside = alembic(level, origin.offset(1, 0, -2));
        h.runAfterDelay(40, () -> {
            h.assertTrue(outside.containerContains(Aspect.FIRE) == 0
                    && station.containerContains(Aspect.FIRE) == 10, "The port did not empty the alembic outside it: "
                    + outside.containerContains(Aspect.FIRE) + " left, " + station.containerContains(Aspect.FIRE));
            h.assertTrue(beside.containerContains(Aspect.FIRE) == 10, "A port pulled through a closed face");
            level.removeBlock(origin.offset(2, 0, 0), false);
        });
        ArcaneAlembicBlockEntity[] later = new ArcaneAlembicBlockEntity[1];
        h.runAfterDelay(45, () -> later[0] = alembic(level, origin.offset(2, 0, 0)));
        h.runAfterDelay(60, () -> {
            h.assertTrue(later[0].containerContains(Aspect.FIRE) == 0 && station.containerContains(Aspect.FIRE) == 20,
                    "The port did not notice a new alembic");
            h.succeed();
        });
    }

    private static ArcaneAlembicBlockEntity alembic(Level level, BlockPos pos) {
        level.setBlock(pos, TCBlocks.ARCANE_ALEMBIC.get().defaultBlockState()
                .setValue(thaumcraft.common.blocks.ArcaneAlembicBlock.FACING, Direction.EAST), 3);
        var alembic = (ArcaneAlembicBlockEntity) level.getBlockEntity(pos);
        alembic.addToContainer(Aspect.FIRE, 10);
        return alembic;
    }

    @GameTest(template = EMPTY)
    public static void removingAnyBlockWithoutAPlayerTakesTheStationApart(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(6, 2, 6));
        for (BlockPos removed : new BlockPos[]{origin, origin.offset(1, 2, 1)}) {
            station(h, origin);
            level.setBlock(removed, Blocks.STONE.defaultBlockState(), 3);
            h.assertTrue(stationBlocks(level, origin) == 0 && level.getBlockState(removed).is(Blocks.STONE)
                    && level.getBlockState(origin.offset(-1, 1, 0)).is(ModBlocks.REINFORCED_ESSENTIA_TANK.get()),
                    stationBlocks(level, origin) + " station blocks stayed after one was replaced");
        }
        // 整体搬动时带这个标志，不能把还没搬的部分拆掉
        station(h, origin);
        level.setBlock(origin, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_MOVE_BY_PISTON);
        h.assertTrue(stationBlocks(level, origin) == 26, "Moving one block took the rest apart");
        h.succeed();
    }

    /** 存档里是绝对坐标：原地读回要正常，复制到别处的由主控认领。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void stationsWorkAfterLoadingAndAfterBeingCopied(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(6, 3, 6));
        station(h, origin).addToContainer(Aspect.FIRE, 3);
        CompoundTag old = part(level, origin.offset(1, 0, 0)).saveWithFullMetadata(level.registryAccess());
        h.assertTrue(old.getLong("Owner") == origin.asLong(), "The owner is no longer saved");
        var loaded = (EssentiaIntegrationBlockEntity) BlockEntity.loadStatic(origin.offset(1, 0, 0),
                level.getBlockState(origin), old, level.registryAccess());
        h.assertTrue(origin.equals(loaded.ownerPos()) && loaded.isConnectable(Direction.EAST),
                "An old part does not know its station");

        for (int copy = 0; copy < 2; copy++) {
            BlockPos shift = new BlockPos(0, 0, 8 + 8 * copy);
            for (BlockPos from : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 2, 1))) {
                CompoundTag tag = part(level, from).saveWithoutMetadata(level.registryAccess());
                BlockPos to = from.offset(shift);
                level.setBlock(to, level.getBlockState(from), 2);
                part(level, to).loadWithComponents(tag, level.registryAccess());
            }
        }
        h.runAfterDelay(5, () -> {
            for (int copy = 0; copy < 2; copy++) {
                BlockPos moved = origin.offset(0, 0, 8 + 8 * copy);
                EssentiaIntegrationBlockEntity port = part(level, moved.offset(1, 0, 0));
                h.assertTrue(moved.equals(port.ownerPos()) && port.addEssentia(Aspect.FIRE, 2, Direction.EAST) == 2
                                && part(level, moved).containerContains(Aspect.FIRE) == 5,
                        "The port of copy " + copy + " belongs to " + port.ownerPos() + ", not " + moved);
            }
            h.assertTrue(part(level, origin).containerContains(Aspect.FIRE) == 3, "A copy filled the original");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void scansSeeEverySectionOnce(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos center = h.absolutePos(new BlockPos(20, 20, 20));
        // 区块和分段边界的两侧各放一个
        BlockPos corner = new BlockPos(center.getX() >> 4 << 4, center.getY() >> 4 << 4, center.getZ() >> 4 << 4);
        java.util.Set<BlockPos> wanted = new java.util.HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-1, -1, -1), corner)) {
            level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            wanted.add(pos.immutable());
        }
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        BlockScan.find(level, corner.offset(-3, -3, -3), corner.offset(3, 3, 3), state -> state.is(Blocks.GOLD_BLOCK),
                (pos, state) -> {
                    found.add(pos.immutable());
                    return false;
                });
        h.assertTrue(found.size() == 8 && wanted.equals(new java.util.HashSet<>(found)), "Found " + found);

        BlockPos min = h.absolutePos(new BlockPos(30, 4, 30));
        var lower = ModBlocks.ARCANE_TURBINE.get().defaultBlockState()
                .setValue(ArcaneTurbineBlock.HALF, DoubleBlockHalf.LOWER);
        // 范围里的空洞也能放涡轮机；夹在两格之间的只算一次，上半格和斜角不算
        level.setBlock(min.offset(1, 0, 1), lower, 2);
        level.setBlock(min.offset(-1, 0, 0), lower, 2);
        level.setBlock(min.offset(-1, 0, -1), lower, 2);
        level.setBlock(min.offset(3, 0, 1), lower.setValue(ArcaneTurbineBlock.HALF, DoubleBlockHalf.UPPER), 2);
        BlockPos hole = min.offset(1, 0, 1);
        int turbines = BlockScan.turbines(level, min, min.offset(2, 0, 2), pos -> !pos.equals(hole));
        h.assertTrue(turbines == 2, turbines + " turbines, not 2");
        h.succeed();
    }

    private static void centrifuge(Level level, BlockPos center, int speed) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Block block = x == 0 && z == 0 ? AllBlocks.MECHANICAL_BEARING.get()
                        : x == 0 && z == -1 ? TCBlocks.ALCHEMICAL_CONSTRUCT.get() : TCBlocks.ARCANE_STONE_BRICKS.get();
                level.setBlock(center.offset(x, -1, z), block.defaultBlockState(), 3);
            }
        }
        level.setBlock(center, TCBlocks.ALCHEMICAL_CONSTRUCT.get().defaultBlockState(), 3);
        level.setBlock(center.above(), AllBlocks.CLUTCH.get().defaultBlockState(), 3);
        LargeCentrifugeStructure.form(level, LargeCentrifugeStructure.find(level, center));
        BlockPos motor = center.above(2);
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.DOWN), 3);
        ((SmartBlockEntity) level.getBlockEntity(motor)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(speed);
    }

    /** 离心机工作时每 10 刻存一次进度，不必每刻标脏。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void aRunningCentrifugeDoesNotMarkItsChunkEveryTick(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos center = h.absolutePos(new BlockPos(8, 4, 8));
        centrifuge(level, center, 32);
        var controller = (LargeCentrifugeControllerBlockEntity) level.getBlockEntity(center);
        controller.addEssentia(Aspect.ENERGY, 24);
        level.setBlock(LargeCentrifugeStructure.world(center, 1, -2, -1, 0),
                Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        int[] dirty = new int[1];
        for (int tick = 20; tick < 60; tick++) {
            h.runAfterDelay(tick, () -> {
                if (level.getChunkAt(center).isUnsaved()) {
                    dirty[0]++;
                    level.getChunkAt(center).setUnsaved(false);
                }
            });
        }
        h.runAfterDelay(61, () -> {
            h.assertTrue(controller.speed() == 32.0F && controller.storedInput() == 0 && controller.storedOutput() > 0
                    && controller.storedOutput() < 24, "The centrifuge is not working: " + controller.storedOutput());
            h.assertTrue(dirty[0] > 0 && dirty[0] <= 12, "The chunk was marked in " + dirty[0] + " of 40 ticks");
            h.succeed();
        });
    }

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

    /** 锅炉主体上的蒸汽引擎每台算一次，背对主体的、挂在底座上的不算。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void everySteamEngineOnTheBoilerCountsOnce(GameTestHelper h) {
        Level level = h.getLevel();
        InfernalBoilerBlockEntity[] boilers = new InfernalBoilerBlockEntity[4];
        for (int rotation = 0; rotation < 4; rotation++) {
            BlockPos origin = h.absolutePos(new BlockPos(6 + rotation * 11, 2, 8));
            buildBoiler(level, origin, rotation, TCBlocks.ALCHEMICAL_CONSTRUCT.get());
            h.assertTrue(InfernalBoilerStructure.form(level, InfernalBoilerStructure.findGlass(level, origin)),
                    "The boiler did not form");
            boilers[rotation] = InfernalBoilerStructure.findController(level, origin);
            BlockPos a = InfernalBoilerStructure.world(origin, 0, 2, 0, rotation);
            BlockPos b = InfernalBoilerStructure.world(origin, 2, 4, 2, rotation);
            BlockPos min = BlockPos.min(a, b);
            BlockPos max = BlockPos.max(a, b);
            engine(level, new BlockPos(min.getX() - 1, max.getY(), min.getZ()), Direction.WEST);
            engine(level, new BlockPos(max.getX() + 1, max.getY(), max.getZ()), Direction.EAST);
            engine(level, new BlockPos(min.getX(), max.getY() - 1, max.getZ() + 1), Direction.SOUTH);
            // 背对主体
            engine(level, new BlockPos(max.getX(), max.getY(), min.getZ() - 1), Direction.SOUTH);
            level.setBlock(new BlockPos(min.getX() + 1, max.getY() + 1, min.getZ() + 1),
                    AllBlocks.STEAM_ENGINE.getDefaultState().setValue(SteamEngineBlock.FACE, AttachFace.FLOOR), 2);
        }
        h.runAfterDelay(45, () -> {
            for (int rotation = 0; rotation < 4; rotation++) {
                h.assertTrue(boilers[rotation].linkedSteamEngines() == 4 && boilers[rotation].linkedEngineCount() == 4,
                        "Rotation " + rotation + " counts " + boilers[rotation].linkedSteamEngines() + " engines, not 4");
            }
            h.succeed();
        });
    }

    private static void engine(Level level, BlockPos pos, Direction facing) {
        level.setBlock(pos, AllBlocks.STEAM_ENGINE.getDefaultState().setValue(SteamEngineBlock.FACE, AttachFace.WALL)
                .setValue(SteamEngineBlock.FACING, facing), 2);
    }
}
