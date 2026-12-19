package com.mysterydynamics.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.IScribeTools;
import thaumcraft.common.blocks.ResearchTableBlock;
import thaumcraft.common.registry.TCBlocks;

/**
 * 铅笔：可堆叠的书写工具。
 *
 * <ul>
 *   <li>32 点耐久，每点墨水扣 1 点；耐久耗尽时堆叠数量 −1 并把剩下的恢复满耐久，最后 1 支用完直接消失</li>
 *   <li>最多堆叠 16 个</li>
 *   <li>实现 {@link IScribeTools}，因此拥有笔与墨在研究台里的功能（插进笔槽、拼装研究台）</li>
 * </ul>
 *
 * <p><b>关于「可损耗 + 可堆叠」：</b>1.21 的 {@code Item.Properties.validateComponents} 在组件表里
 * 同时看到 {@code DAMAGE} 与 {@code MAX_STACK_SIZE > 1} 时会抛异常。这里不改语义，
 * 只在校验阶段对铅笔放行（见 {@code ItemPropertiesValidationMixin}），
 * 于是耐久条、损坏音效、堆叠上限都还是原版那套。</p>
 *
 * <p>耐久消耗不能直接用 {@code ItemStack#hurtAndBreak}：它只做 {@code setDamageValue} + {@code shrink(1)}，
 * 不会重置剩余那一叠的耐久（原版工具都不可堆叠，所以无所谓）。{@link #consumeInk(ItemStack)} 显式重置。</p>
 */
public class PencilItem extends Item implements IScribeTools {

    /** 每支铅笔的耐久，也就是可点墨次数。 */
    public static final int MAX_INK = 32;
    /** 最大堆叠数。 */
    public static final int MAX_STACK = 16;

    /** 仅在本物品构建期间为 true，供校验 mixin 放行。 */
    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 与本体笔与墨一致：把两支桌子拼成研究台时的寻找顺序。 */
    private static final Direction[] LEGACY_SEARCH_ORDER = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public PencilItem(Properties properties) {
        super(properties);
    }

    /**
     * 注册用工厂：在构建 Properties 期间打开校验放行开关。
     */
    public static PencilItem create() {
        BUILDING.set(Boolean.TRUE);
        try {
            return new PencilItem(new Properties()
                    .durability(MAX_INK)
                    .stacksTo(MAX_STACK)
                    .component(DataComponents.CUSTOM_DATA, marker()));
        } finally {
            BUILDING.set(Boolean.FALSE);
        }
    }

    /** 铅笔的标记键：用于在组件表校验里精确识别本物品。 */
    private static final String MARKER_KEY = "mystery_dynamics_pencil";

    private static CustomData marker() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(MARKER_KEY, true);
        return CustomData.of(tag);
    }

    /** 校验 mixin 用：这份组件表是否属于铅笔。 */
    public static boolean isPencil(DataComponentMap components) {
        if (components == null || !components.has(DataComponents.MAX_DAMAGE)) {
            return false;
        }
        CustomData data = components.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(MARKER_KEY) && data.copyTag().getBoolean(MARKER_KEY);
    }

    /** 校验 mixin 用：当前是否在构建本物品。 */
    public static boolean allowsStackableDurability() {
        return BUILDING.get();
    }

    /**
     * 消耗 1 点墨水。
     *
     * @return {@code true} 表示这一支用完、堆叠发生了减少
     */
    public static boolean consumeInk(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return false;
        }
        int damage = stack.getDamageValue() + 1;
        if (damage >= stack.getMaxDamage()) {
            stack.shrink(1);
            if (!stack.isEmpty()) {
                // 剩余的那一支恢复满耐久
                stack.setDamageValue(0);
            }
            return true;
        }
        stack.setDamageValue(damage);
        return false;
    }

    /** 与本体笔与墨一致：两支相邻的桌子会拼成研究台，铅笔随之放进笔槽。 */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (!level.getBlockState(pos).is(TCBlocks.TABLE.get())) {
            return InteractionResult.PASS;
        }
        for (Direction direction : LEGACY_SEARCH_ORDER) {
            BlockPos partner = pos.relative(direction);
            if (!level.getBlockState(partner).is(TCBlocks.TABLE.get())) {
                continue;
            }
            // 与本体一样尊重领地/保护模组：任一半不可交互就不成型
            if (player != null && (!level.mayInteract(player, pos) || !level.mayInteract(player, partner))) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                Direction facing = direction.getCounterClockWise();
                BlockState state = TCBlocks.RESEARCH_TABLE.get().defaultBlockState()
                        .setValue(ResearchTableBlock.FACING, facing)
                        .setValue(ResearchTableBlock.RIGHT, false);
                level.setBlock(pos, state, 3);
                level.setBlock(partner, state.setValue(ResearchTableBlock.RIGHT, true), 3);
                if (level.getBlockEntity(pos)
                        instanceof thaumcraft.common.blockentities.ResearchTableBlockEntity table) {
                    table.setItem(0, context.getItemInHand().copyWithCount(1));
                }
                if (player == null || !player.getAbilities().instabuild) {
                    context.getItemInHand().shrink(1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }
}
