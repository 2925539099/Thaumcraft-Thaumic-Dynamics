package com.mysterydynamics.block;

import com.mysterydynamics.ModBlockEntities;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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
import net.createmod.catnip.math.VecHelper;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 神秘冲压机方块实体：耗应力的冲压机（套用机械动力动力冲压机的行为）。
 *
 * <p>与动力冲压机的区别：一次冲压最多处理 {@link #BATCH} = 16 个物品；应力冲击
 * {@link #STRESS_IMPACT} = 16.0（原版冲压机 8.0 的两倍）；自身不产生应力。</p>
 */
public class MysticPressBlockEntity extends KineticBlockEntity {

    /** 一次最多处理的物品数。 */
    public static final int BATCH = 16;
    /** 应力冲击（SU/RPM）：机械动力动力冲压机为 8.0，这里取其两倍。 */
    public static final float STRESS_IMPACT = 16.0F;

    public int prevRunningTicks;
    public int runningTicks;
    public boolean running;
    public boolean finished;
    public Mode mode = Mode.WORLD;
    private int entityScanCooldown = 10;
    public final List<ItemStack> particleItems = new ArrayList<>();

    public MysticPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public float calculateStressApplied() {
        this.lastStressApplied = STRESS_IMPACT;
        return STRESS_IMPACT;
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

    /** 原版冲头下压曲线。 */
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

    private void spawnOutputs(List<ItemStack> results, Vec3 at) {
        for (ItemStack out : results) {
            if (out.isEmpty()) {
                continue;
            }
            ItemEntity created = new ItemEntity(level, at.x, at.y, at.z, out.copy());
            created.setDefaultPickUpDelay();
            level.addFreshEntity(created);
        }
    }

    /** 地面掉落物：一次最多处理 16 个；多于 16 个时只扣 16 个并留下余量。 */
    public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate) {
        ItemStack item = itemEntity.getItem();
        Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(item);
        if (recipe.isEmpty()) {
            return false;
        }
        if (simulate) {
            return true;
        }
        int count = Math.min(BATCH, item.getCount());
        ItemStack portion = item.copyWithCount(count);
        particleItems.add(portion.copy());
        List<ItemStack> results = RecipeApplier.applyRecipeOn(level, portion, recipe.get().value(), true);
        if (count >= item.getCount()) {
            itemEntity.discard();
        } else {
            ItemStack left = item.copy();
            left.shrink(count);
            itemEntity.setItem(left);
        }
        spawnOutputs(results, itemEntity.position().add(0, 0.25, 0));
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

    /** 传送带/置物台：按 min(16, 摞数量) 结算。 */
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
        int count = Math.min(BATCH, stack.getCount());
        ItemStack portion = stack.copyWithCount(count);
        particleItems.add(portion.copy());
        List<ItemStack> results = RecipeApplier.applyRecipeOn(level, portion, recipe.get().value(), true);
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
        int count = Math.min(BATCH, transported.stack.getCount());
        if (count >= transported.stack.getCount()) {
            handler.handleProcessingOnItem(transported, collect.isEmpty()
                    ? TransportedResult.removeItem()
                    : TransportedResult.convertTo(collect));
        } else {
            TransportedItemStack left = transported.copy();
            left.stack = transported.stack.copy();
            left.stack.shrink(count);
            handler.handleProcessingOnItem(transported, collect.isEmpty()
                    ? TransportedResult.convertTo(left)
                    : TransportedResult.convertToAndLeaveHeld(collect, left));
        }
        if (!level.isClientSide) {
            sendSync();
        }
        return ProcessingResult.HOLD;
    }

    /** 工作盆压块：below(2)，一次最多连续结算 16 份。 */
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
        int crafted = 0;
        while (crafted < BATCH && BasinRecipe.match(basin, recipe.get()) && BasinRecipe.apply(basin, recipe.get())) {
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
        if (clientPacket) {
            for (Tag element : tag.getList("ParticleItems", Tag.TAG_COMPOUND)) {
                particleItems.add(ItemStack.parseOptional(registries, (CompoundTag) element));
            }
            spawnParticles();
        }
    }
}
