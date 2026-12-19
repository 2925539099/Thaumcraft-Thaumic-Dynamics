package com.mysterydynamics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.EssentiaCapabilities;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaTransport;

/**
 * 源质集成存储站控制器/端口。
 * 底层两侧（局部 x=±1, y=0）为端口，所有端口共享控制器 3500 点容量。
 */
public class EssentiaIntegrationBlockEntity extends com.simibubi.create.foundation.blockEntity.CachedRenderBBBlockEntity
        implements IAspectContainer, IAspectSource, IEssentiaTransport {

    public static final int CAPACITY = 3500;

    /** 整座站的格数；模型按“朝向 × 格”取片。 */
    public static final int PARTS = 27;
    /** 这一格画模型的哪一片（{@link #partIndex}）。 */
    public static final ModelProperty<Integer> PART = new ModelProperty<>();

    private final AspectList aspects = new AspectList();
    private boolean formed;
    private int rotation;
    /** 这一格在站里的位置（{@link #partIndex} 在朝向 0 时的值）；不属于任何站时为 -1。 */
    private int place = -1;
    /** 底层中心的位置，由 place 和自己的坐标算出；不属于任何站时为 null。 */
    private BlockPos owner;
    private boolean controller;
    /** 端口朝外的方向；不是端口时为 null。由 owner 和 rotation 算出。 */
    private Direction port;
    /** 端口外面那一格的源质接口；外面的方块变了会自动重查。 */
    private BlockCapabilityCache<IEssentiaTransport, Direction> outside;
    private boolean partsChecked;

    public EssentiaIntegrationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean isFormed() {
        return formed;
    }

    public int getRotation() {
        return rotation & 3;
    }

    public void setRotation(int rotation) {
        this.rotation = rotation & 3;
        locate();
        setChanged();
    }

    public void setFormed(boolean formed) {
        this.formed = formed;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** 所有 27 个存储站方块都记录同一个 origin。 */
    public void setOwner(BlockPos origin) {
        place = placeFrom(origin);
        locate();
        setChanged();
    }

    /** 成型时记录的主控（底层中心）位置；未成型的方块返回 null。 */
    public BlockPos ownerPos() {
        return owner;
    }

    private EssentiaIntegrationBlockEntity controllerBE() {
        if (controller) return this;
        if (level == null || owner == null) return null;
        return level.getBlockEntity(owner) instanceof EssentiaIntegrationBlockEntity be ? be : null;
    }

    /** 模型片的编号；(x, y, z) 是相对底层中心的世界偏移，不在站内时返回 -1。 */
    public static int partIndex(int rotation, int x, int y, int z) {
        return x < -1 || x > 1 || z < -1 || z > 1 || y < 0 || y > 2 ? -1
                : (rotation & 3) * PARTS + y * 9 + (z + 1) * 3 + x + 1;
    }

    private int placeFrom(BlockPos origin) {
        return partIndex(0, worldPosition.getX() - origin.getX(), worldPosition.getY() - origin.getY(),
                worldPosition.getZ() - origin.getZ());
    }

    private int part() {
        return place < 0 ? -1 : rotation * PARTS + place;
    }

    @Override
    public ModelData getModelData() {
        int part = part();
        return part < 0 ? ModelData.EMPTY : ModelData.builder().with(PART, part).build();
    }

    /** place 或 rotation 变了以后重算。端口在底层两侧：局部 x=±1、y=0，朝外。 */
    private void locate() {
        owner = place < 0 ? null : worldPosition.offset(1 - place % 3, -(place / 9), 1 - place / 3 % 3);
        controller = worldPosition.equals(owner);
        port = null;
        outside = null;
        if (owner == null || worldPosition.getY() != owner.getY()) return;
        boolean alongZ = (rotation & 1) == 1;
        int dx = worldPosition.getX() - owner.getX();
        int dz = worldPosition.getZ() - owner.getZ();
        int out = alongZ ? dz : dx;
        if (Math.abs(out) == 1) {
            port = Direction.fromAxisAndDirection(alongZ ? Direction.Axis.Z : Direction.Axis.X,
                    out > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        }
    }

    /** 端口朝外的方向；非端口返回 null。 */
    private Direction portFace() {
        return port;
    }

    @Override
    public boolean isConnectable(Direction side) {
        return side == portFace();
    }

    @Override
    public boolean canInputFrom(Direction side) {
        return side == portFace();
    }

    @Override
    public boolean canOutputTo(Direction side) {
        return side == portFace();
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {
    }

    @Override
    public Aspect getSuctionType(Direction side) {
        return null;
    }

    @Override
    public int getSuctionAmount(Direction side) {
        EssentiaIntegrationBlockEntity be = controllerBE();
        return side == portFace() && be != null && be.aspects.totalAmount() < CAPACITY ? 64 : 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction side) {
        if (side != portFace()) return 0;
        EssentiaIntegrationBlockEntity be = controllerBE();
        if (be == null || aspect == null || amount <= 0) return 0;
        int taken = Math.min(amount, be.aspects.amount(aspect));
        if (taken <= 0) return 0;
        be.aspects.remove(aspect, taken);
        // 以前取出只标脏不同步，客户端显示的存量一直停在旧值
        be.syncAspects();
        return taken;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction side) {
        return side == portFace() ? accept(aspect, amount) : 0;
    }

    @Override
    public Aspect getEssentiaType(Direction side) {
        // 多源质存储不对外声明单一类型；管道会使用自身的 suctionType 请求具体源质。
        return null;
    }

    @Override
    public int simulateAddEssentia(Aspect aspect, int amount, Direction side) {
        if (side != portFace() || aspect == null || amount <= 0) return 0;
        EssentiaIntegrationBlockEntity be = controllerBE();
        if (be == null) return 0;
        return Math.min(amount, CAPACITY - be.aspects.totalAmount());
    }

    @Override
    public int simulateTakeEssentia(Aspect aspect, int amount, Direction side) {
        if (side != portFace() || aspect == null || amount <= 0) return 0;
        EssentiaIntegrationBlockEntity be = controllerBE();
        return be == null ? 0 : Math.min(amount, be.aspects.amount(aspect));
    }

    @Override
    public int getEssentiaAmount(Direction side) {
        EssentiaIntegrationBlockEntity be = controllerBE();
        return side == portFace() && be != null ? be.aspects.totalAmount() : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    private boolean isPort() {
        return port != null;
    }

    /** 端口主动从外面的源质管道抽取，避免只依赖管道自身的推送时机。只认端口朝外的那一面。 */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos,
                                  net.minecraft.world.level.block.state.BlockState state,
                                  EssentiaIntegrationBlockEntity be) {
        if (level.isClientSide) return;
        if (be.controller) {
            if (!be.partsChecked) be.claimParts();
            if (level.getGameTime() % 10L == 0L) be.flushSync();
            return;
        }
        Direction out = be.port;
        if (out == null) return;
        EssentiaIntegrationBlockEntity controller = be.controllerBE();
        if (controller == null || controller.aspects.totalAmount() >= CAPACITY) return;
        IEssentiaTransport source = be.outside((ServerLevel) level);
        Direction face = out.getOpposite();
        if (source == null || source instanceof EssentiaIntegrationBlockEntity || !source.canOutputTo(face)) return;
        Aspect aspect = source.getEssentiaType(face);
        if (aspect == null) aspect = source.getEssentiaType(null);
        if (aspect == null) return;
        int moved = source.takeEssentia(aspect, 1, face);
        if (moved > 0) {
            controller.accept(aspect, moved);
        }
    }

    /** 先用能力；只实现接口、没有注册能力的方块实体也认，规则同 {@link EssentiaCapabilities#find}。 */
    private IEssentiaTransport outside(ServerLevel level) {
        if (outside == null) {
            outside = BlockCapabilityCache.create(EssentiaCapabilities.TRANSPORT, level, worldPosition.relative(port),
                    port.getOpposite());
        }
        IEssentiaTransport transport = outside.getCapability();
        if (transport != null) return transport;
        return level.isLoaded(outside.pos())
                && level.getBlockEntity(outside.pos()) instanceof IEssentiaTransport other ? other : null;
    }

    /**
     * 载入后核对一次：被结构方块等整体复制或转了方向的站，各格记的归属不对，由主控改成自己。
     */
    private void claimParts() {
        if (level == null || !formed) {
            partsChecked = true;
            return;
        }
        BlockPos from = worldPosition.offset(-1, 0, -1);
        BlockPos to = worldPosition.offset(1, 2, 1);
        if (!level.hasChunksAt(from, to)) return;
        partsChecked = true;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (level.getBlockEntity(pos) instanceof EssentiaIntegrationBlockEntity part
                    && !part.formed && (!worldPosition.equals(part.owner) || part.rotation != rotation)) {
                part.setRotation(rotation);
                part.setOwner(worldPosition);
                level.sendBlockUpdated(part.worldPosition, part.getBlockState(), part.getBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    /** 存量有变化：标脏，并在下一个 10 刻节拍统一发一次方块更新（以前每加 1 点就发一个包）。 */
    private void syncAspects() {
        setChanged();
        syncPending = true;
    }

    private boolean syncPending;

    private void flushSync() {
        if (syncPending && level != null && !level.isClientSide) {
            syncPending = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public AspectList getAspects() {
        if (controller) return aspects;
        EssentiaIntegrationBlockEntity be = controllerBE();
        // 空列表每次新建：以前共用一个静态 EMPTY，调用方改了它会影响所有站
        return be != null ? be.aspects : new AspectList();
    }

    @Override
    public void setAspects(AspectList list) {
        if (controller) {
            aspects.aspects.clear();
            if (list != null) aspects.add(list);
            syncAspects();
        } else if (isPort()) {
            EssentiaIntegrationBlockEntity be = controllerBE();
            if (be != null) be.setAspects(list);
        }
    }

    @Override
    public boolean doesContainerAccept(Aspect aspect) {
        if (!controller && !isPort()) return false;
        EssentiaIntegrationBlockEntity be = controllerBE();
        return be != null && be.aspects.totalAmount() < CAPACITY;
    }

    /** 按本体约定返回没收下的量。 */
    @Override
    public int addToContainer(Aspect aspect, int amount) {
        return amount - accept(aspect, amount);
    }

    /** 返回收下的量。 */
    private int accept(Aspect aspect, int amount) {
        if (!controller && !isPort()) return 0;
        EssentiaIntegrationBlockEntity be = controllerBE();
        if (be == null || aspect == null || amount <= 0) return 0;
        int accepted = Math.min(amount, CAPACITY - be.aspects.totalAmount());
        if (accepted <= 0) return 0;
        be.aspects.add(aspect, accepted);
        be.syncAspects();
        return accepted;
    }

    @Override
    public boolean takeFromContainer(Aspect aspect, int amount) {
        EssentiaIntegrationBlockEntity be = controllerBE();
        if (be == null || aspect == null || amount <= 0 || be.aspects.amount(aspect) < amount) {
            return false;
        }
        be.aspects.remove(aspect, amount);
        be.syncAspects();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect aspect, int amount) {
        EssentiaIntegrationBlockEntity be = controllerBE();
        return be != null && aspect != null && be.aspects.amount(aspect) >= amount;
    }

    @Override
    public int containerContains(Aspect aspect) {
        EssentiaIntegrationBlockEntity be = controllerBE();
        return be == null || aspect == null ? 0 : be.aspects.amount(aspect);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Formed", formed);
        tag.putInt("Rotation", rotation);
        if (owner != null) tag.putLong("Owner", owner.asLong());
        aspects.writeToNBT(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int shown = part();
        formed = tag.getBoolean("Formed");
        rotation = tag.getInt("Rotation") & 3;
        // 旧存档把“没有归属”写成原点，被复制到别处的站记着原来的位置：离得太远都当作没有归属，由主控认领
        place = formed ? placeFrom(worldPosition)
                : tag.contains("Owner") ? placeFrom(BlockPos.of(tag.getLong("Owner"))) : -1;
        locate();
        aspects.readFromNBT(tag);
        // 存量同步也走这里，只有换了片才重建区块网格
        if (level != null && level.isClientSide && shown != part()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }
}
