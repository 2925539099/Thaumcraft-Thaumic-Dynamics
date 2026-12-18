package com.mysterydynamics.compat;

import com.mysterydynamics.ModBlocks;
import com.mysterydynamics.block.ArcaneTurbineBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * 在一个小范围里找某种方块。
 *
 * <p>先问区块分段的调色板有没有这种方块，没有就整段跳过；所以附近没有时几乎不花时间。
 * 不加载区块，未加载的部分当作没有。</p>
 */
public final class BlockScan {

    private BlockScan() {
    }

    /** 依次把找到的方块交给 visitor，它返回 true 时停止。传入的坐标会被复用，要保存请自己复制。 */
    public static void find(Level level, BlockPos min, BlockPos max, Predicate<BlockState> wanted,
                            BiPredicate<BlockPos, BlockState> visitor) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bottom = Math.max(min.getY(), level.getMinBuildHeight());
        int top = Math.min(max.getY(), level.getMaxBuildHeight() - 1);
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                // 思索场景、投影等虚拟世界的区块是空壳，只能逐格问世界本身
                LevelChunk chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk real
                        && real.getLevel() == level && !real.isEmpty() ? real : null;
                if (chunk == null && !level.hasChunk(cx, cz)) {
                    continue;
                }
                int x1 = Math.max(min.getX(), cx << 4);
                int x2 = Math.min(max.getX(), (cx << 4) + 15);
                int z1 = Math.max(min.getZ(), cz << 4);
                int z2 = Math.min(max.getZ(), (cz << 4) + 15);
                for (int cy = SectionPos.blockToSectionCoord(bottom); cy <= SectionPos.blockToSectionCoord(top); cy++) {
                    LevelChunkSection section = chunk == null ? null
                            : chunk.getSection(chunk.getSectionIndexFromSectionY(cy));
                    if (section != null && !section.maybeHas(wanted)) {
                        continue;
                    }
                    int y1 = Math.max(bottom, cy << 4);
                    int y2 = Math.min(top, (cy << 4) + 15);
                    for (int y = y1; y <= y2; y++) {
                        for (int z = z1; z <= z2; z++) {
                            for (int x = x1; x <= x2; x++) {
                                BlockState state = section == null ? level.getBlockState(pos.set(x, y, z))
                                        : section.getBlockState(x & 15, y & 15, z & 15);
                                if (wanted.test(state) && visitor.test(pos.set(x, y, z), state)) {
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** 水平贴着 [min, max] 里某个部件的奥法涡轮机（下半格）台数，每台只算一次。 */
    public static int turbines(Level level, BlockPos min, BlockPos max, Predicate<BlockPos> part) {
        int[] count = new int[1];
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
        find(level, min.offset(-1, 0, -1), max.offset(1, 0, 1), state -> state.is(ModBlocks.ARCANE_TURBINE.get()), (pos, state) -> {
            if (state.getValue(ArcaneTurbineBlock.HALF) == DoubleBlockHalf.LOWER) {
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    neighbor.setWithOffset(pos, direction);
                    if (neighbor.getX() >= min.getX() && neighbor.getX() <= max.getX()
                            && neighbor.getZ() >= min.getZ() && neighbor.getZ() <= max.getZ()
                            && part.test(neighbor)) {
                        count[0]++;
                        break;
                    }
                }
            }
            return false;
        });
        return count[0];
    }

    /** 贴着一座 Create 流体储罐的奥法涡轮机台数；tank 是储罐的主控。 */
    public static int turbinesOn(FluidTankBlockEntity tank) {
        Level level = tank.getLevel();
        if (level == null) {
            return 0;
        }
        BlockPos origin = tank.getBlockPos();
        return turbines(level, origin,
                origin.offset(tank.getWidth() - 1, tank.getHeight() - 1, tank.getWidth() - 1),
                pos -> level.getBlockEntity(pos) instanceof FluidTankBlockEntity);
    }
}
