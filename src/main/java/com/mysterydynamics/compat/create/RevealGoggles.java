package com.mysterydynamics.compat.create;

import com.mojang.logging.LogUtils;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Locale;

/**
 * 机械动力「动力臂 / 货物蛙港」的揭示护目镜彩蛋。
 *
 * <p>手持任意标记进 {@code #mystery_dynamics:reveal_goggles} 的物品右击这两个方块，方块上会挂上对应外观的护目镜。
 * 外观由物品 id 推导：{@code block/reveal_goggles/arm_<path>} 与 {@code block/reveal_goggles/frogport_<path>}，
 * 因此新增一种护目镜只需要加标签 + 两张贴图 + 两个模型，不用改代码。</p>
 */
public final class RevealGoggles {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 哪些物品算“揭示护目镜”。 */
    public static final TagKey<Item> TAG =
            TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "reveal_goggles"));

    private static final String NBT_KEY = "MysteryDynamicsRevealGoggles";

    private RevealGoggles() {
    }

    /** 手里的物品对应的外观后缀；不是揭示护目镜时返回 null。 */
    @Nullable
    public static String suffixOf(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(TAG)) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getPath().toLowerCase(Locale.ROOT);
    }

    /** 拿在手里就试着挂上去，返回是否处理了这次右击。 */
    public static boolean attach(Level level, BlockPos pos, ItemStack stack) {
        String suffix = suffixOf(stack);
        if (suffix == null) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof RevealGogglesHolder holder)) {
            return false;
        }
        if (!suffix.equals(holder.md$revealSuffix())) {
            holder.md$setRevealSuffix(suffix);
            if (level.getBlockEntity(pos) instanceof BlockEntity be) {
                be.setChanged();
                level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
            }
            if (!level.isClientSide) {
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GOLD.value(), SoundSource.BLOCKS, 0.5F, 1.0F);
                LOGGER.debug("[goggles] attached {} at {}", suffix, pos);
            }
        }
        return true;
    }

    public static String nbtKey() {
        return NBT_KEY;
    }
}
