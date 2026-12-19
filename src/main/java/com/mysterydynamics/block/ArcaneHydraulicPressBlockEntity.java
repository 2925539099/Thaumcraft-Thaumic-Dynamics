package com.mysterydynamics.block;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.Mode;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.createmod.catnip.math.VecHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 奥法液压机方块实体。
 *
 * <p>应力源：固定 32 RPM，容量 256 SU。冲压状态机移植自机械动力 {@code PressingBehaviour}：
 * CYCLE=240、每 tick 进度 {@code lerp(clamp(|speed|/512,0,1), 1, 60)}，到 120 tick 时加工一次，
 * 240 之后结束；地面掉落物每 10 tick 扫一次 {@code below(1)}、要求存活且在落地；
 * 传送带 / 置物台经 {@link BeltProcessingBehaviour} 回调驱动（{@code below(2)}）；
 * 工作盆压块（{@code below(2)}）。</p>
 *
 * <p>与原版唯一区别：{@link #canProcessInBulk()} 返回 true，整摞（≤64）一次结算。</p>
 */
public class ArcaneHydraulicPressBlockEntity extends GeneratingKineticBlockEntity {

    public static final float RPM = 32.0F;
    public static final float STRESS = 256.0F;

    public int prevRunningTicks;
    public int runningTicks;
    public boolean running;
    public boolean finished;
    public Mode mode = Mode.WORLD;
    private int entityScanCooldown = 10;
    /** 扳手翻转后的转向（与红石发动机同一套约定）。 */
    private boolean reversed;
    /** 由 Block#setPlacedBy 标记：下一次 initialize 时按相邻传动对齐转向。 */
    private boolean pendingPlacementAlign;
    /** 待播放粒子用的物品快照（随客户端包下发后清空）。 */
    public final List<ItemStack> particleItems = new ArrayList<>();

    public ArcaneHydraulicPressBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ------------------------------------------------------------------ 动力学：应力源

    @Override
    public float getGeneratedSpeed() {
        float rpm = reversed ? -RPM : RPM;
        return convertToDirection(rpm, getBlockState().getValue(com.simibubi.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING));
    }

    public boolean isReversed() {
        return reversed;
    }

    /** 网络里是否还有其它正在输出的动力源（有则拒绝翻转，避免互相打架）。 */
    private boolean hasOtherGenerator() {
        if (!hasNetwork()) {
            return false;
        }
        for (com.simibubi.create.content.kinetics.base.KineticBlockEntity member : getOrCreateNetwork().members.keySet()) {
            if (member instanceof GeneratingKineticBlockEntity generator
                    && !(member instanceof ArcaneHydraulicPressBlockEntity)
                    && generator.getGeneratedSpeed() != 0) {
                return true;
            }
        }
        return false;
    }

    /** 扳手翻转转向：反转自身输出并让整张传动网重算（客户端只翻本地字段）。 */
    public boolean toggleDirection() {
        if (level == null || level.isClientSide) {
            reversed = !reversed;
            return true;
        }
        if (hasOtherGenerator()) {
            return false;
        }
        reversed = !reversed;
        setChanged();
        sendData();
        updateGeneratedRotation();
        return true;
    }

    @Override
    public float calculateAddedStressCapacity() {
        float capacity = STRESS / RPM;
        lastCapacityProvided = capacity;
        return capacity;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level == null || level.isClientSide) {
            return;
        }
        // 只有刚放下（需要对齐）或还没接入网络时才重算转速；区块重载由 Create 从 NBT 恢复
        if (pendingPlacementAlign) {
            pendingPlacementAlign = false;
            alignToConnection();
            updateGeneratedRotation();
        } else if (!hasNetwork()) {
            updateGeneratedRotation();
        }
    }

    /** 由方块 setPlacedBy 调用。 */
    public void markPlaced() {
        pendingPlacementAlign = true;
    }

    /**
     * 放置对齐（与傀儡动力系统 GolemPowerBlockEntity#alignToConnection 相同）：
     * 顺着本机旋转轴找两侧真正接上轴的传动方块，邻居正在反转（速度为负）则跟随反转，为正则保持正向。
     */
    public void alignToConnection() {
        if (level == null || level.isClientSide) {
            return;
        }
        Direction.Axis axis = ((IRotate) getBlockState().getBlock()).getRotationAxis(getBlockState());
        for (Direction dir : Direction.values()) {
            if (dir.getAxis() != axis) {
                continue;
            }
            BlockEntity neighbour = level.getBlockEntity(worldPosition.relative(dir));
            if (!(neighbour instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic)) {
                continue;
            }
            BlockState own = getBlockState();
            BlockState other = neighbour.getBlockState();
            if (!((IRotate) own.getBlock()).hasShaftTowards(level, worldPosition, own, dir)
                    || !(other.getBlock() instanceof IRotate otherRotate)
                    || !otherRotate.hasShaftTowards(level, neighbour.getBlockPos(), other, dir.getOpposite())) {
                continue;
            }
            float speed = kinetic.getTheoreticalSpeed();
            if (speed < 0) {
                reversed = true;
                setChanged();
                sendData();
                return;
            }
            if (speed > 0) {
                return;
            }
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new BeltProcessingBehaviour(this)
                .whenItemEnters(this::onBeltReceived)
                .whileItemHeld(this::onBeltHeld));
    }

    // ------------------------------------------------------------------ 状态机（移植自 PressingBehaviour）

    public float getKineticSpeed() {
        return getSpeed();
    }

    public boolean canProcessInBulk() {
        return true;
    }

    public void onPressingCompleted() {
    }

    public int getParticleAmount() {
        return 5;
    }

    private void startPress(Mode mode) {
        this.mode = mode;
        this.running = true;
        this.prevRunningTicks = 0;
        this.runningTicks = 0;
        this.particleItems.clear();
        sendSync();
    }

    private boolean inWorld() {
        return mode == Mode.WORLD;
    }

    private boolean onBasin() {
        return mode == Mode.BASIN;
    }

    public int getRunningTickSpeed() {
        float speed = getKineticSpeed();
        return speed == 0.0F ? 0 : (int) Mth.lerp(Mth.clamp(Math.abs(speed) / 512.0F, 0.0F, 1.0F), 1.0F, 60.0F);
    }

    /** 原版冲头下压曲线：上升段立方曲线，回程段线性，范围 0（收回）~1（压到底）。 */
    public float getRenderedHeadOffset(float partialTicks) {
        if (!running) {
            return 0.0F;
        }
        int absTicks = Math.abs(runningTicks);
        float ticks = Mth.lerp(partialTicks, (float) prevRunningTicks, (float) absTicks);
        return absTicks < 160
                ? (float) Mth.clamp(Math.pow(ticks / 240.0F * 2.0F, 3.0), 0.0, 1.0)
                : Mth.clamp((240.0F - ticks) / 240.0F * 3.0F, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        float speed = Math.abs(getSpeed());
        if (running) {
            if (level.isClientSide && runningTicks == -120) {
                prevRunningTicks = 120;
            } else {
                if (runningTicks == 120 && speed != 0.0F) {
                    if (inWorld()) {
                        applyInWorld();
                    }
                    if (onBasin()) {
                        applyOnBasin();
                    }
                    if (level.getBlockState(worldPosition.below(2)).getSoundType() == SoundType.WOOL) {
                        AllSoundEvents.MECHANICAL_PRESS_ACTIVATION_ON_BELT.playOnServer(level, worldPosition);
                    } else {
                        AllSoundEvents.MECHANICAL_PRESS_ACTIVATION.playOnServer(level, worldPosition, 0.5F,
                                0.75F + Math.abs(getKineticSpeed()) / 1024.0F);
                    }
                    if (!level.isClientSide) {
                        sendSync();
                    }
                }
                if (!level.isClientSide && runningTicks > 240) {
                    finished = true;
                    running = false;
                    particleItems.clear();
                    onPressingCompleted();
                    sendSync();
                } else {
                    prevRunningTicks = runningTicks;
                    runningTicks += getRunningTickSpeed();
                    if (prevRunningTicks < 120 && runningTicks >= 120) {
                        runningTicks = 120;
                        if (level.isClientSide) {
                            runningTicks = -120;
                        }
                    }
                }
            }
        } else if (!level.isClientSide) {
            if (speed == 0.0F) {
                return;
            }
            if (entityScanCooldown > 0) {
                entityScanCooldown--;
            }
            if (entityScanCooldown <= 0) {
                entityScanCooldown = 10;
                if (BlockEntityBehaviour.get(level, worldPosition.below(2), TransportedItemStackHandlerBehaviour.TYPE) != null) {
                    return;
                }
                if (BasinBlock.isBasin(level, worldPosition.below(2))) {
                    return;
                }
                for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition.below()).deflate(0.125))) {
                    if (itemEntity.isAlive() && itemEntity.onGround() && tryProcessInWorld(itemEntity, true)) {
                        startPress(Mode.WORLD);
                        return;
                    }
                }
            }
        }
    }

    /** 地面掉落物：整摞一次结算（bulk）。 */
    public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate) {
        ItemStack item = itemEntity.getItem();
        Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(item);
        if (recipe.isEmpty()) {
            return false;
        }
        if (simulate) {
            return true;
        }
        particleItems.add(item.copy());
        RecipeApplier.applyRecipeOn(itemEntity, recipe.get().value(), true);
        return true;
    }

    private void applyInWorld() {
        AABB bb = new AABB(worldPosition.below(1));
        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, bb)) {
            if (itemEntity.isAlive() && itemEntity.onGround()) {
                entityScanCooldown = 0;
                tryProcessInWorld(itemEntity, false);
            }
        }
    }

    /** 传送带/置物台：返回整组产物列表。 */
    public boolean tryProcessOnBelt(TransportedItemStack transported, List<ItemStack> outputList, boolean simulate) {
        ItemStack stack = transported.stack;
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(stack);
        if (recipe.isEmpty()) {
            return false;
        }
        if (simulate) {
            return true;
        }
        particleItems.add(stack.copy());
        List<ItemStack> results = RecipeApplier.applyRecipeOn(level, stack.copy(), recipe.get().value(), true);
        if (outputList != null) {
            outputList.addAll(results);
        }
        return true;
    }

    private ProcessingResult onBeltReceived(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
        if (getKineticSpeed() == 0.0F) {
            return ProcessingResult.PASS;
        }
        if (running) {
            return ProcessingResult.HOLD;
        }
        if (!tryProcessOnBelt(transported, null, true)) {
            return ProcessingResult.PASS;
        }
        startPress(Mode.BELT);
        return ProcessingResult.HOLD;
    }

    private ProcessingResult onBeltHeld(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
        if (getKineticSpeed() == 0.0F) {
            return ProcessingResult.PASS;
        }
        if (!running) {
            return ProcessingResult.PASS;
        }
        if (runningTicks != 120) {
            return ProcessingResult.HOLD;
        }
        ArrayList<ItemStack> results = new ArrayList<>();
        if (!tryProcessOnBelt(transported, results, false)) {
            return ProcessingResult.PASS;
        }
        List<TransportedItemStack> collect = new ArrayList<>();
        for (ItemStack stack : results) {
            TransportedItemStack copy = transported.copy();
            copy.stack = stack;
            copy.locked = true;
            copy.angle = 180;
            collect.add(copy);
        }
        handler.handleProcessingOnItem(transported, collect.isEmpty()
                ? TransportedResult.removeItem()
                : TransportedResult.convertTo(collect));
        if (!level.isClientSide) {
            sendSync();
        }
        return ProcessingResult.HOLD;
    }

    /** 工作盆压块：位置在原版一致的 below(2)。 */
    public boolean tryProcessInBasin(boolean simulate) {
        if (!(level.getBlockEntity(worldPosition.below(2)) instanceof BasinBlockEntity basin)) {
            return false;
        }
        Optional<CompactingRecipe> recipe = compactingFor(basin);
        if (recipe.isEmpty()) {
            return false;
        }
        if (simulate) {
            return true;
        }
        particleItems.clear();
        for (int slot = 0; slot < basin.inputInventory.getSlots(); slot++) {
            ItemStack in = basin.inputInventory.getItem(slot);
            if (!in.isEmpty()) {
                particleItems.add(in.copy());
            }
        }
        // 批量：在工作盆输入够用的前提下连续结算，最多 64 份
        int crafted = 0;
        while (crafted < 64 && BasinRecipe.match(basin, recipe.get()) && BasinRecipe.apply(basin, recipe.get())) {
            crafted++;
        }
        if (crafted > 0) {
            basin.inputTank.sendDataImmediately();
            basin.notifyChangeOfContents();
        }
        return true;
    }

    private void applyOnBasin() {
        if (!level.isClientSide) {
            if (tryProcessInBasin(false)) {
                sendSync();
            }
        }
    }

    private void spawnParticles() {
        if (particleItems.isEmpty() || level == null || !level.isClientSide) {
            return;
        }
        Vec3 pos;
        if (mode == Mode.BASIN) {
            pos = VecHelper.getCenterOf(worldPosition.below(2));
            for (ItemStack stack : particleItems) {
                makeCompactingParticleEffect(pos, stack);
            }
        } else if (mode == Mode.BELT) {
            pos = VecHelper.getCenterOf(worldPosition.below(2)).add(0.0, 0.5, 0.0);
            for (ItemStack stack : particleItems) {
                makePressingParticleEffect(pos, stack);
            }
        } else {
            pos = VecHelper.getCenterOf(worldPosition.below(1)).add(0.0, -0.25, 0.0);
            for (ItemStack stack : particleItems) {
                makePressingParticleEffect(pos, stack);
            }
        }
        particleItems.clear();
    }

    public void makePressingParticleEffect(Vec3 pos, ItemStack stack) {
        int amount = getParticleAmount();
        for (int i = 0; i < amount; i++) {
            Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, level.random, 0.125F).multiply(1.0, 0.0, 1.0);
            motion = motion.add(0.0, amount != 1 ? 0.125 : 0.0625, 0.0);
            level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, stack), pos.x, pos.y - 0.25, pos.z, motion.x, motion.y, motion.z);
        }
    }

    public void makeCompactingParticleEffect(Vec3 pos, ItemStack stack) {
        for (int i = 0; i < 20; i++) {
            Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, level.random, 0.175F).multiply(1.0, 0.0, 1.0);
            level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, stack), pos.x, pos.y, pos.z, motion.x, motion.y + 0.25, motion.z);
        }
    }

    private void sendSync() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ------------------------------------------------------------------ 配方

    @SuppressWarnings("unchecked")
    private Optional<RecipeHolder<PressingRecipe>> recipeFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        RecipeType<PressingRecipe> type = (RecipeType<PressingRecipe>) (RecipeType<?>) AllRecipeTypes.PRESSING.getType();
        return level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(stack), level);
    }

    @SuppressWarnings("unchecked")
    private Optional<CompactingRecipe> compactingFor(BasinBlockEntity basin) {
        if (basin.isEmpty()) {
            return Optional.empty();
        }
        RecipeType<CompactingRecipe> type = (RecipeType<CompactingRecipe>) (RecipeType<?>) AllRecipeTypes.COMPACTING.getType();
        for (RecipeHolder<CompactingRecipe> holder : level.getRecipeManager().getAllRecipesFor(type)) {
            if (BasinRecipe.match(basin, holder.value())) {
                return Optional.of(holder.value());
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ NBT

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Running", running);
        tag.putInt("Mode", mode.ordinal());
        tag.putBoolean("Finished", finished);
        tag.putInt("Ticks", runningTicks);
        tag.putBoolean("Reversed", reversed);
        if (clientPacket) {
            ListTag list = new ListTag();
            for (ItemStack stack : particleItems) {
                list.add(stack.saveOptional(registries));
            }
            tag.put("ParticleItems", list);
            particleItems.clear();
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        running = tag.getBoolean("Running");
        int m = tag.getInt("Mode");
        mode = Mode.values()[Math.floorMod(m, Mode.values().length)];
        finished = tag.getBoolean("Finished");
        prevRunningTicks = runningTicks = tag.getInt("Ticks");
        reversed = tag.getBoolean("Reversed");
        if (clientPacket) {
            for (Tag element : tag.getList("ParticleItems", Tag.TAG_COMPOUND)) {
                particleItems.add(ItemStack.parseOptional(registries, (CompoundTag) element));
            }
            spawnParticles();
        }
    }
}
