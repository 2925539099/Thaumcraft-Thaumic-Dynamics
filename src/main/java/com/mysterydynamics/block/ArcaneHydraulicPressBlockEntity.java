package com.mysterydynamics.block;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import com.mysterydynamics.ModBlockEntities;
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
 * <p>应力源：固定 32 RPM，容量 256 SU（每 RPM 8 SU）。工作对象是机器正下方的掉落物品：
 * 按机械动力冲压配方（PressingRecipe）整组结算，一次最多处理一整组（物品实体的整摞，上限 64），
 * 产物按整组数量产出。冲压节奏随自身转速变化，32 RPM 时 10 tick 一次。</p>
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

    private AABB belowArea() {
        return new AABB(worldPosition.getX() + 0.02, worldPosition.getY() - 1.05, worldPosition.getZ() + 0.02,
                worldPosition.getX() + 0.98, worldPosition.getY() - 0.1, worldPosition.getZ() + 0.98);
    }

    private List<ItemEntity> itemsBelow() {
        return level.getEntitiesOfClass(ItemEntity.class, belowArea(), e -> e.isAlive() && !e.getItem().isEmpty());
    }

    private Optional<RecipeHolder<PressingRecipe>> recipeFor(ItemStack stack) {
        @SuppressWarnings("unchecked")
        RecipeType<PressingRecipe> type = (RecipeType<PressingRecipe>) (RecipeType<?>) AllRecipeTypes.PRESSING.getType();
        return level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(stack), level);
    }

    private boolean hasWork() {
        for (ItemEntity entity : itemsBelow()) {
            if (recipeFor(entity.getItem()).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private void doPress() {
        for (ItemEntity entity : itemsBelow()) {
            ItemStack stack = entity.getItem();
            Optional<RecipeHolder<PressingRecipe>> recipe = recipeFor(stack);
            if (recipe.isEmpty()) {
                continue;
            }
            // 整组结算：整摞（≤64）一起换成产出，数量按配方倍率相乘
            RecipeApplier.applyRecipeOn(entity, recipe.get().value(), true);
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
