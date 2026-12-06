package com.mysterydynamics.compat;

import com.mysterydynamics.ModBlocks;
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
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.items.FortressArmorItem;
import thaumcraft.common.research.TCResearchManager;

/**
 * 矩阵枢纽的 Jade（玉）方块信息。
 *
 * <p>原版符文矩阵的信息由 {@code thaumcraft.integration.jade.ThaumcraftJadePlugin} 提供，但它的
 * 客户端组件是按<b>方块类</b> {@code InfusionMatrixBlock} 注册的——矩阵枢纽是另一个方块类，
 * 所以拿不到那几行。这里按同样的字段与同样的翻译键补一份，只作用于矩阵枢纽。</p>
 *
 * <p>信息内容与原版一致：未成型时提示"未激活"，成型后显示对称度，注魔中再显示不稳定度与剩余源质。
 * 未完成 INFUSION 研究时与原版一样显示锁定提示（戴揭示之护目镜可无视）。</p>
 */
@WailaPlugin
public final class MatrixHubJadePlugin implements IWailaPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "matrix_hub");
    private static final String RESEARCH = "INFUSION";
    private static final String KEY = "MysteryDynamicsHub";
    private static final MatrixHubProvider PROVIDER = new MatrixHubProvider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROVIDER, InfusionMatrixBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, MatrixHubBlock.class);
    }

    private static final class MatrixHubProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            // 只给矩阵枢纽发数据；原版符文矩阵走它自己的 provider
            if (!accessor.getBlockState().is(ModBlocks.MATRIX_HUB.get())) {
                return;
            }
            if (!(accessor.getBlockEntity() instanceof InfusionMatrixBlockEntity matrix)) {
                return;
            }
            // 本体的 provider 也会给枢纽写 Locked/Active/Symmetry，键名相同会互相覆盖，所以放进自己的子标签
            CompoundTag hub = new CompoundTag();
            data.put(KEY, hub);
            boolean revealed = accessor.getPlayer() != null
                    && (FortressArmorItem.revealsNodes(accessor.getPlayer())
                            || TCResearchManager.has(accessor.getPlayer(), RESEARCH));
            if (!revealed) {
                hub.putString("Locked", RESEARCH);
                return;
            }
            hub.putBoolean("Active", matrix.active());
            hub.putBoolean("Crafting", matrix.crafting());
            hub.putInt("Instability", matrix.instability());
            // 原版 symmetry() 是"不平衡度"（负数=更稳定），显示侧取反，
            // 让稳定度以正数呈现：加装稳定物时数值上升，与原版祭坛的观感一致。
            hub.putInt("Symmetry", -matrix.symmetry());
            matrix.remainingEssentia().save(hub, "Remaining");
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!accessor.getServerData().contains(KEY)) {
                return;
            }
            CompoundTag data = accessor.getServerData().getCompound(KEY);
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
            tooltip.add(Component.translatable("jade.thaumcraft.symmetry", data.getInt("Symmetry")));
            if (data.getBoolean("Crafting")) {
                tooltip.add(Component.translatable("jade.thaumcraft.instability", data.getInt("Instability")));
                AspectList remaining = AspectList.load(data, "Remaining");
                for (Aspect aspect : remaining.aspects()) {
                    int amount = remaining.amount(aspect);
                    if (amount > 0) {
                        tooltip.add(Component.translatable("jade.thaumcraft.aspect", aspect.displayName(), amount));
                    }
                }
            }
        }
    }
}
