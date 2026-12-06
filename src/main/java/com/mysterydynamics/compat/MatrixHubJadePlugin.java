package com.mysterydynamics.compat;

import com.mysterydynamics.MysteryDynamics;
import com.mysterydynamics.block.MatrixHubBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * 矩阵枢纽的 Jade（玉）方块信息。
 *
 * <p>神秘时代本体的 {@code ThaumcraftJadePlugin} 服务端数据 provider 是按<b>方块实体类</b>
 * {@code InfusionMatrixBlockEntity} 注册的，矩阵枢纽用的正是这个方块实体，所以数据本来就已经发下来了；
 * 缺的只是客户端组件——本体的客户端组件按<b>方块类</b> {@code InfusionMatrixBlock} 注册，
 * 枢纽是另一个方块类，渲染不出来。</p>
 *
 * <p>因此这里<b>不再自己采集数据</b>（重复采集会覆盖本体字段，之前失衡度取反就是由此而来），
 * 只按本体完全相同的字段与翻译键渲染，保证与符文矩阵逐行一致：
 * 未激活 → 未激活提示；激活 → 失衡度；注魔中 → 不稳定度 + 剩余源质；未完成研究 → 锁定提示。</p>
 */
@WailaPlugin
public final class MatrixHubJadePlugin implements IWailaPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "matrix_hub_tooltip");
    private static final MatrixHubProvider PROVIDER = new MatrixHubProvider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        // 服务端数据由本体 provider 提供（同一个方块实体类），这里不重复注册
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, MatrixHubBlock.class);
    }

    /** 只渲染，不采集：字段与语义完全照搬本体 {@code ThaumcraftJadePlugin.MATRIX}。 */
    private static final class MatrixHubProvider implements IBlockComponentProvider {

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains("Locked")) {
                tooltip.add(Component.translatable("jade.thaumcraft.locked",
                                Component.translatable("tc.research_name." + data.getString("Locked")))
                        .withStyle(ChatFormatting.GRAY));
                return;
            }
            if (data.isEmpty()) {
                return;
            }
            if (!data.getBoolean("Active")) {
                tooltip.add(Component.translatable("jade.thaumcraft.matrix_inactive"));
                return;
            }
            // 与本体一致：直接显示 symmetry() 原值，正负号语义交给玩家按原版习惯理解
            int imbalance = data.getInt("Symmetry");
            tooltip.add(Component.translatable("jade.thaumcraft.symmetry",
                    imbalance > 0 ? "+" + imbalance : Integer.toString(imbalance)));
            if (data.getBoolean("Crafting")) {
                tooltip.add(Component.translatable("jade.thaumcraft.instability", data.getInt("Instability")));
                AspectList remaining = AspectList.load(data, "Remaining");
                for (Aspect aspect : remaining.aspects()) {
                    int amount = remaining.amount(aspect);
                    if (amount > 0) {
                        tooltip.add(Component.translatable("jade.thaumcraft.aspect",
                                aspect.displayName(), amount));
                    }
                }
            }
        }
    }
}
