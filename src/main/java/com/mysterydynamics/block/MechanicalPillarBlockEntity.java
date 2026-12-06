package com.mysterydynamics.block;

import com.mysterydynamics.ModBlockEntities;
import com.mysterydynamics.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.EssentiaCapabilities;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;

/**
 * 机械注魔桩的方块实体。
 *
 * <p>参照神秘炼金塔（{@code ThaumatoriumBlockEntity}）的源质输入实现：</p>
 * <ul>
 *   <li><b>无容量概念</b>：只按注魔缺口接收，缺口之外一律拒收
 *       （对应炼金塔 {@code addToContainer} 里的 {@code remainingNeed} 判断）。</li>
 *   <li><b>用抽吸吸引源质</b>：{@code getSuctionType} 给出当前缺的源质，
 *       {@code getSuctionAmount} 有需求时固定 128，没需求时为 0（炼金塔同样写法）。</li>
 *   <li><b>只在注魔进行中开放</b>：矩阵没在注魔时抽吸为 0，输入关闭。</li>
 * </ul>
 *
 * <p>注魔矩阵的位置是确定的：桩在祭坛四角，矩阵就在桩<b>斜上方 2 格</b>，
 * 因此直接查四个斜角即可，不做搜索也不做缓存。</p>
 */
public class MechanicalPillarBlockEntity extends BlockEntity implements IEssentiaTransport, IAspectSource {

    /** 炼金塔使用的抽吸强度。 */
    private static final int SUCTION = 128;
    private static final int[][] DIAGONALS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    private AspectList contents = new AspectList();

    public MechanicalPillarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MECHANICAL_PILLAR_BE.get(), pos, state);
    }

    /* ---------------- 注魔缺口 ---------------- */

    @Nullable
    private InfusionMatrixBlockEntity matrix() {
        Level level = getLevel();
        if (level == null) {
            return null;
        }
        BlockPos origin = getBlockPos();
        for (int[] d : DIAGONALS) {
            if (level.getBlockEntity(origin.offset(d[0], 2, d[1])) instanceof InfusionMatrixBlockEntity matrix) {
                return matrix;
            }
        }
        return null;
    }

    /** 当前这次注魔还缺的源质；没有注魔就是空。 */
    public AspectList demand() {
        InfusionMatrixBlockEntity matrix = matrix();
        if (matrix == null || !matrix.crafting()) {
            return new AspectList();
        }
        return matrix.remainingEssentia();
    }

    /**
     * 该源质还要再收多少：矩阵剩余需求减去祭坛里所有桩已经存着的量。
     *
     * <p>以前每根桩只和自己的存量比，四根桩会各自把整份需求抽满（最多 4 倍），多出的部分最后被清掉。</p>
     */
    private int remainingNeed(Aspect aspect) {
        if (aspect == null) {
            return 0;
        }
        InfusionMatrixBlockEntity matrix = matrix();
        if (matrix == null || !matrix.crafting()) {
            return 0;
        }
        return Math.max(0, matrix.remainingEssentia().amount(aspect) - heldInAltar(matrix, aspect));
    }

    /** 祭坛四角所有机械注魔桩里该源质的存量合计。 */
    private int heldInAltar(InfusionMatrixBlockEntity matrix, Aspect aspect) {
        Level level = getLevel();
        if (level == null) {
            return contents.amount(aspect);
        }
        BlockPos matrixPos = matrix.getBlockPos();
        int held = 0;
        for (int[] d : DIAGONALS) {
            if (level.getBlockEntity(matrixPos.offset(d[0], -2, d[1])) instanceof MechanicalPillarBlockEntity pillar) {
                held += pillar.contents.amount(aspect);
            }
        }
        return held;
    }

    /**
     * 当前真正需要向管道索取的那一种源质：还缺、且桩内还没存够。
     *
     * <p>必须用这个而不是"第一个还缺的源质"：管道网络是按 suction 类型路由的，
     * 如果 suction 停在已经存够的那种源质上，其他源质永远不会被送过来，
     * 表现为"吸完第一种之后剩下的吸不进来"。</p>
     */
    @Nullable
    private Aspect wantedAspect() {
        Level level = getLevel();
        long now = level == null ? Long.MIN_VALUE : level.getGameTime();
        if (now == wantedTick && now != Long.MIN_VALUE) {
            return wantedCache;
        }
        Aspect found = null;
        InfusionMatrixBlockEntity matrix = matrix();
        if (matrix != null && matrix.crafting()) {
            AspectList need = matrix.remainingEssentia();
            for (Aspect aspect : need.aspects()) {
                int wanted = need.amount(aspect);
                if (wanted > 0 && heldInAltar(matrix, aspect) < wanted) {
                    found = aspect;
                    break;
                }
            }
        }
        // 管道每刻都会问抽吸类型和强度，同一刻内只算一次
        wantedTick = now;
        wantedCache = found;
        return found;
    }

    private long wantedTick = Long.MIN_VALUE;
    @Nullable
    private Aspect wantedCache;

    private void invalidateWanted() {
        wantedTick = Long.MIN_VALUE;
    }

    /* ---------------- IAspectSource / IAspectContainer ---------------- */

    @Override
    public AspectList getAspects() {
        return contents.copy();
    }

    @Override
    public void setAspects(AspectList aspects) {
        this.contents = aspects == null ? new AspectList() : aspects.copy();
        setChanged();
    }

    @Override
    public boolean doesContainerAccept(Aspect aspect) {
        return remainingNeed(aspect) > 0;
    }

    @Override
    public int addToContainer(Aspect aspect, int toAdd) {
        int need = remainingNeed(aspect);
        if (need <= 0 || toAdd <= 0) {
            return toAdd;
        }
        int accepted = Math.min(need, toAdd);
        contents.add(aspect, accepted);
        invalidateWanted();
        setChanged();
        return toAdd - accepted;
    }

    @Override
    public boolean takeFromContainer(Aspect aspect, int amount) {
        if (contents.amount(aspect) < amount) {
            return false;
        }
        contents.reduce(aspect, amount);
        invalidateWanted();
        setChanged();
        return true;
    }

    @Override
    public boolean takeFromContainer(AspectList aspects) {
        if (aspects == null) {
            return false;
        }
        for (Aspect candidate : aspects.aspects()) {
            if (!takeFromContainer(candidate, aspects.amount(candidate))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect aspect, int amount) {
        return contents.amount(aspect) >= amount;
    }

    @Override
    public boolean doesContainerContain(AspectList aspects) {
        if (aspects == null) {
            return false;
        }
        for (Aspect candidate : aspects.aspects()) {
            if (!doesContainerContainAmount(candidate, aspects.amount(candidate))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int containerContains(Aspect aspect) {
        return contents.amount(aspect);
    }

    /* ---------------- IEssentiaTransport（照炼金塔写法） ---------------- */

    @Override
    public boolean isConnectable(Direction side) {
        return true;
    }

    @Override
    public boolean canInputFrom(Direction side) {
        // 机制要求：只从底面进（管道可以接到桩的底面）
        return side == Direction.DOWN && wantedAspect() != null;
    }

    @Override
    public boolean canOutputTo(Direction side) {
        // 与炼金塔一致：不作为输出端（缺口之外的残留由拆解时随方块一起处理）
        return false;
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {
        // 抽吸由注魔缺口决定，不接受外部设置
    }

    @Override
    public Aspect getSuctionType(Direction side) {
        return wantedAspect();
    }

    @Override
    public int getSuctionAmount(Direction side) {
        return wantedAspect() == null ? 0 : SUCTION;
    }

    @Override
    public Aspect getEssentiaType(Direction side) {
        return null;
    }

    @Override
    public int getEssentiaAmount(Direction side) {
        return 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction side) {
        if (!canOutputTo(side)) {
            return 0;
        }
        return takeFromContainer(aspect, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction side) {
        if (!canInputFrom(side) || amount <= 0) {
            return 0;
        }
        int remainder = addToContainer(aspect, amount);
        return amount - remainder;
    }

    /**
     * 推送型管道（含 TC 自己的 {@code EssentiaTransfer.move}）插入前会先问这里。
     *
     * <p>接口默认实现固定返回 0，不重写的话推送方会认为"一个都放不下"直接放弃，
     * 表现为管道接好了却完全供不进源质。</p>
     */
    @Override
    public int simulateAddEssentia(Aspect aspect, int amount, Direction side) {
        if (!canInputFrom(side) || aspect == null || amount <= 0) {
            return 0;
        }
        return Math.min(remainingNeed(aspect), amount);
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    /* ---------------- 主动拉取（照炼金塔 pullOneEssentia） ---------------- */

    /** 炼金塔每 5 tick 拉一次；桩按同样的节拍走，速度差由"每次拉几个"体现。 */
    private static final int PULL_INTERVAL = 5;
    /** 吞吐统计窗口：20 tick（1 秒）。 */
    private static final int RATE_WINDOW = 20;

    private int pulledInWindow;
    private int lastRatePerSecond;
    private long windowStart = Long.MIN_VALUE;

    /** 最近 1 秒实际拉进来的源质总量，供矩阵按管输速度调整注魔节奏。 */
    public int recentPullPerSecond() {
        return lastRatePerSecond;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MechanicalPillarBlockEntity pillar) {
        if (level.isClientSide || state.getValue(InfusionPillarBlock.UPPER)) {
            return;
        }
        long gameTime = level.getGameTime();
        if (gameTime % RATE_WINDOW == 0L) {
            pillar.lastRatePerSecond = pillar.pulledInWindow;
            pillar.pulledInWindow = 0;
        }
        if (gameTime % PULL_INTERVAL != 0L) {
            return;
        }
        AspectList need = pillar.demand();
        int pulled = 0;
        if (!need.aspects().isEmpty()) {
            int budget = pillar.pullBudget();
            for (int i = 0; i < budget; i++) {
                if (!pillar.pullOne(level, pos)) {
                    break;
                }
                pulled++;
            }
            pillar.pulledInWindow += pulled;
        }
        // 注魔结束或中断时不再清空存货：那些源质是玩家管道送来的，留给下一次注魔用
        // （缺口按祭坛里所有桩的存量扣减，不会越积越多）。
    }

    /**
     * 本次 5 tick 内可以拉取的个数。
     *
     * <p>矩阵每个注魔周期汲取 1 个源质，周期由桩数与管输速度决定；
     * 这里按"桩数加成"给出每次拉取的份数，保证单桩供料速度是矩阵消耗的两倍。</p>
     */
    private int pullBudget() {
        InfusionMatrixBlockEntity matrix = matrix();
        if (matrix == null || !matrix.crafting()) {
            return 0;
        }
        return 1 + countPillars() / 2;
    }

    /** 祭坛里机械注魔桩的数量（矩阵四角斜下方 2 格）。 */
    private int countPillars() {
        Level level = getLevel();
        InfusionMatrixBlockEntity matrix = matrix();
        if (level == null || matrix == null) {
            return 1;
        }
        BlockPos matrixPos = matrix.getBlockPos();
        int count = 0;
        for (int[] d : DIAGONALS) {
            if (level.getBlockEntity(matrixPos.offset(d[0], -2, d[1])) instanceof MechanicalPillarBlockEntity) {
                count++;
            }
        }
        return Math.max(1, count);
    }

    /** 从相邻的源质运输方块里拉 1 个"当前还缺"的源质，逻辑与炼金塔 pullFrom 一致。 */
    private boolean pullOne(Level level, BlockPos pos) {
        Aspect aspect = wantedAspect();
        if (aspect == null) {
            return false;
        }
        // 机制要求只从底面进（与 canInputFrom 一致），不再从侧面的罐子和管道里抽
        for (Direction direction : new Direction[]{Direction.DOWN}) {
            BlockPos targetPos = pos.relative(direction);
            Direction sourceFace = direction.getOpposite();
            IEssentiaTransport source = EssentiaCapabilities.find(level, targetPos, sourceFace);
            if (source != null
                    && source.isConnectable(sourceFace)
                    && source.canOutputTo(sourceFace)
                    && source.getEssentiaAmount(sourceFace) > 0
                    && source.getSuctionAmount(sourceFace) < SUCTION
                    && SUCTION >= source.getMinimumSuction()) {
                int taken = source.takeEssentia(aspect, 1, sourceFace);
                if (taken > 0) {
                    addToContainer(aspect, taken);
                    return true;
                }
            }
        }
        return false;
    }

    /* ---------------- 存档 ---------------- */

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        contents.save(tag, "Essentia");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = AspectList.load(tag, "Essentia");
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return state.is(ModBlocks.INFUSION_PILLAR.get());
    }
}
