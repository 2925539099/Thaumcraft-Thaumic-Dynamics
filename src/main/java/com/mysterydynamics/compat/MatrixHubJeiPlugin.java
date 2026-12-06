package com.mysterydynamics.compat;

import com.mysterydynamics.MysteryDynamics;
import com.mysterydynamics.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

import thaumcraft.integration.jei.ThaumcraftJeiPlugin;

/**
 *  JEI 集成：把矩阵枢纽登记为「注魔合成 / 注魔附魔」的配方催化剂。
 *
 * <p>原版符文矩阵出现在那一栏并不是因为它有一条注魔配方，而是
 * {@code ThaumcraftJeiPlugin} 里这句催化剂注册：</p>
 *
 * <pre>{@code registration.addRecipeCatalyst(TCItems.INFUSION_MATRIX.get(), INFUSION, INFUSION_ENCHANTMENT);}</pre>
 *
 * <p>矩阵枢纽能替代符文矩阵使用，所以同样登记为催化剂，JEI 里就会出现与符文矩阵并列的入口。</p>
 */
@JeiPlugin
public final class MatrixHubJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "jei_catalysts");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.MATRIX_HUB_ITEM.get(),
                ThaumcraftJeiPlugin.INFUSION, ThaumcraftJeiPlugin.INFUSION_ENCHANTMENT);
    }
}
