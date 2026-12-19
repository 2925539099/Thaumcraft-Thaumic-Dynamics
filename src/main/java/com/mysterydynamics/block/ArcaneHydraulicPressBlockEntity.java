package com.mysterydynamics.block;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

/**
 * 奥法液压机方块实体。
 *
 * <p>应力源：固定 32 RPM，容量 256 SU（每 RPM 8 SU）。冲压节奏随自身转速变化，32 RPM 时 10 tick 一次。</p>
 *
 * <p>工作对象（与机械动力动力冲压机一致的四类，按优先级依次尝试）：</p>
 * <ol>
 *   <li>工作盆（正下方是 {@link BasinBlockEntity}）：压块配方（{@code create:compacting}），经
 *       {@link BasinRecipe#match} / {@link BasinRecipe#apply} 结算，含流体；</li>
 *   <li>置物台（正下方是 {@link DepotBlockEntity}）：台上物品的冲压配方，整摞一次结算；</li>
 *   <li>传送带（正下方是 {@link BeltBlockEntity}）：带上物品的冲压配方，整摞一次结算；</li>
 *   <li>掉落物：机器正下方地上的 {@link ItemEntity}，冲压配方整摞结算。</li>
 * </ol>
 */
public class ArcaneHydraulicPressBlockEntity extends GeneratingKineticBlockEntity {

    public static final float RPM = 32.0F;
    public static final float STRESS = 256.0F;

    /** 正在冲压（客户端据此播放冲头动画）。 */
    public boolean running;
    /** 冲压周期进度 0~1，0 与 1 为收回位置，0.5 为压到底。 */
    public float pressPhase;

    public ArcaneHydraulicPressBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public float getGeneratedSpeed() {
        return convertToDirection(RPM, getBlockState().getValue(com.simibubi.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING));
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
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) {
            updateGeneratedRotation();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        float speed = Math.abs(getSpeed());
        int period = Mth_clamp(Math.round(320.0F / Math.max(speed, 1.0F)), 4, 80);
        if (level.isClientSide) {
            if (running) {
                pressPhase += 1.0F / period;
                if (pressPhase >= 1.0F) {
                    pressPhase -= 1.0F;
                }
            } else if (pressPhase != 0.0F) {
                pressPhase = 0.0F;
            }
            return;
        }
        if (speed <= 0.01F) {
            if (running) {
                running = false;
                pressPhase = 0.0F;
                sync();
            }
            return;
        }
        boolean work = hasWork();
        if (!running && work) {
            running = true;
            pressPhase = 0.0F;
            sync();
        }
        if (!running) {
            return;
        }
        pressPhase += 1.0F / period;
        if (pressPhase >= 1.0F) {
            pressPhase -= 1.0F;
            doPress();
            if (!hasWork()) {
                running = false;
                pressPhase = 0.0F;
                sync();
            }
        }
    }

    private static int Mth_clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private void sync() {
        if (level != null) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** 冲头竖直偏移（像素）：收回 3px，压到底 0px。 */
    public float headOffsetPixels(float partialTicks) {
        float phase = pressPhase;
        if (running) {
            phase += partialTicks / 10.0F;
        }
        return 3.0F * Math.abs((float) Math.cos(Math.PI * phase));
    }

    // ------------------------------------------------------------------ 工作探测

    private AABB belowArea() {
        return new AABB(worldPosition.getX() + 0.02, worldPosition.getY() - 1.05, worldPosition.getZ() + 0.02,
                worldPosition.getX() + 0.98, worldPosition.getY() - 0.1, worldPosition.getZ() + 0.98);
    }

    private List<ItemEntity> itemsBelow() {
        return level.getEntitiesOfClass(ItemEntity.class, belowArea(), e -> e.isAlive() && !e.getItem().isEmpty());
    }

    @SuppressWarnings("unchecked")
    private Optional<RecipeHolder<PressingRecipe>> recipeFor(ItemStack stack) {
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

    private boolean hasWork() {
        if (level.getBlockEntity(worldPosition.below()) instanceof BasinBlockEntity basin) {
            return compactingFor(basin).isPresent();
        }
        if (level.getBlockEntity(worldPosition.below()) instanceof DepotBlockEntity depot) {
            ItemStack held = depot.getHeldItem();
            if (!held.isEmpty() && recipeFor(held).isPresent()) {
                return true;
            }
        }
        if (level.getBlockEntity(worldPosition.below()) instanceof BeltBlockEntity belt) {
            for (TransportedItemStack tis : belt.getInventory().getTransportedItems()) {
                if (!tis.stack.isEmpty() && recipeFor(tis.stack).isPresent()) {
                    return true;
                }
            }
        }
        for (ItemEntity entity : itemsBelow()) {
            if (recipeFor(entity.getItem()).isPresent()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ 执行

    private void doPress() {
        BlockPos below = worldPosition.below();

        // 1) 工作盆压块
        if (level.getBlockEntity(below) instanceof BasinBlockEntity basin) {
            Optional<CompactingRecipe> recipe = compactingFor(basin);
            if (recipe.isPresent()) {
                if (BasinRecipe.apply(basin, recipe.get())) {
                    basin.inputTank.sendDataImmediately();
                    basin.notifyChangeOfContents();
                }
            }
        }

        // 2) 置物台
        if (level.getBlockEntity(below) instanceof DepotBlockEntity depot) {
            ItemStack held = depot.getHeldItem();
            if (!held.isEmpty()) {
                Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(held);
                if (recipe.isPresent()) {
                    List<ItemStack> outputs = RecipeApplier.applyRecipeOn(level, held, recipe.get().value(), true);
                    depot.setHeldItem(outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0));
                    spawnExtra(outputs, 1, below);
                }
            }
        }

        // 3) 传送带
        if (level.getBlockEntity(below) instanceof BeltBlockEntity belt) {
            boolean changed = false;
            for (TransportedItemStack tis : belt.getInventory().getTransportedItems()) {
                if (tis.stack.isEmpty()) {
                    continue;
                }
                Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(tis.stack);
                if (recipe.isEmpty()) {
                    continue;
                }
                List<ItemStack> outputs = RecipeApplier.applyRecipeOn(level, tis.stack, recipe.get().value(), true);
                tis.stack = outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0);
                spawnExtra(outputs, 1, below);
                changed = true;
            }
            if (changed) {
                belt.setChanged();
                belt.sendData();
            }
        }

        // 4) 地上的掉落物
        for (ItemEntity entity : itemsBelow()) {
            ItemStack stack = entity.getItem();
            Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(stack);
            if (recipe.isEmpty()) {
                continue;
            }
            RecipeApplier.applyRecipeOn(entity, recipe.get().value(), true);
        }
    }

    private void spawnExtra(List<ItemStack> outputs, int from, BlockPos pos) {
        for (int i = from; i < outputs.size(); i++) {
            ItemStack extra = outputs.get(i);
            if (extra.isEmpty()) {
                continue;
            }
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, extra.copy());
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("PressRunning", running);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        running = tag.getBoolean("PressRunning");
    }
}
