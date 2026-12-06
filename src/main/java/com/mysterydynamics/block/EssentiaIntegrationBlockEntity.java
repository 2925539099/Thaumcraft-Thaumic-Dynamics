package com.mysterydynamics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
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

    private final AspectList aspects = new AspectList();
    private boolean formed;
    private int rotation;
    private BlockPos owner = BlockPos.ZERO;
    private boolean controller;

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
        this.owner = origin.immutable();
        this.controller = worldPosition.equals(owner);
        setChanged();
    }

    /** 成型时记录的主控（底层中心）位置；未成型的方块返回 null。 */
    public BlockPos ownerPos() {
        return owner == null || owner.equals(BlockPos.ZERO) ? null : owner;
    }

    private EssentiaIntegrationBlockEntity controllerBE() {
        if (controller) return this;
        if (level == null || owner == null || owner.equals(BlockPos.ZERO)) return null;
        return level.getBlockEntity(owner) instanceof EssentiaIntegrationBlockEntity be ? be : null;
    }

    /** 端口朝外的方向；非端口返回 null。 */
    private Direction portFace() {
        if (controller || owner == null || owner.equals(BlockPos.ZERO)) return null;
        int dx = worldPosition.getX() - owner.getX();
        int dz = worldPosition.getZ() - owner.getZ();
        if (worldPosition.getY() != owner.getY()) return null;
        int lx;
        switch (rotation & 3) {
            case 1 -> lx = -dz;
            case 2 -> lx = -dx;
            case 3 -> lx = dz;
            default -> lx = dx;
        }
        if (Math.abs(lx) != 1) return null;
        return switch (rotation & 3) {
            case 1 -> lx < 0 ? Direction.SOUTH : Direction.NORTH;
            case 2 -> lx < 0 ? Direction.EAST : Direction.WEST;
            case 3 -> lx < 0 ? Direction.NORTH : Direction.SOUTH;
            default -> lx < 0 ? Direction.WEST : Direction.EAST;
        };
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
        return side == portFace() ? addToContainer(aspect, amount) : 0;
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

    /** 端口位于底层两侧：局部 x=±1、y=0。 */
    private boolean isPort() {
        if (controller || owner == null || owner.equals(BlockPos.ZERO)) return false;
        int dx = worldPosition.getX() - owner.getX();
        int dz = worldPosition.getZ() - owner.getZ();
        if (worldPosition.getY() != owner.getY()) return false;
        int lx;
        switch (rotation & 3) {
            case 1 -> lx = -dz;
            case 2 -> lx = -dx;
            case 3 -> lx = dz;
            default -> lx = dx;
        }
        return Math.abs(lx) == 1;
    }

    /** 端口主动从相邻源质管道抽取，避免只依赖管道自身的推送时机。 */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos,
                                  net.minecraft.world.level.block.state.BlockState state,
                                  EssentiaIntegrationBlockEntity be) {
        if (level.isClientSide) return;
        if (be.controller && level.getGameTime() % 10L == 0L) {
            be.flushSync();
        }
        if (!be.isPort()) return;
        EssentiaIntegrationBlockEntity controller = be.controllerBE();
        if (controller == null || controller.aspects.totalAmount() >= CAPACITY) return;
        for (Direction direction : Direction.values()) {
            if (!(level.getBlockEntity(pos.relative(direction)) instanceof IEssentiaTransport source)
                    || source instanceof EssentiaIntegrationBlockEntity) continue;
            Direction face = direction.getOpposite();
            if (!source.canOutputTo(face)) continue;
            Aspect aspect = source.getEssentiaType(face);
            if (aspect == null) aspect = source.getEssentiaType(null);
            if (aspect == null) continue;
            int moved = source.takeEssentia(aspect, 1, face);
            if (moved > 0) {
                controller.addToContainer(aspect, moved);
                return;
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos pos = getBlockPos();
        return new AABB(pos.getX() - 1.0D, pos.getY(), pos.getZ() - 1.0D,
                pos.getX() + 2.0D, pos.getY() + 3.0D, pos.getZ() + 2.0D).inflate(0.5D);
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

    @Override
    public int addToContainer(Aspect aspect, int amount) {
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
        tag.putLong("Owner", owner.asLong());
        aspects.writeToNBT(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        formed = tag.getBoolean("Formed");
        rotation = tag.getInt("Rotation") & 3;
        owner = BlockPos.of(tag.getLong("Owner"));
        controller = worldPosition.equals(owner);
        if (controller && owner.equals(BlockPos.ZERO)) {
            owner = worldPosition.immutable();
            controller = true;
        }
        aspects.readFromNBT(tag);
    }
}
