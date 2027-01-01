package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** 饰品栏（背部 back）形态：同样把模型画在玩家背后。 */
public final class PowerBackpackCurioRenderer implements ICurioRenderer {

    @Override
    public void render(ItemStack stack, SlotContext slotContext, PoseStack poseStack,
                       RenderLayerParent renderLayerParent, MultiBufferSource bufferSource,
                       int packedLight, float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (slotContext.entity().isInvisible()) {
            return;
        }
        if (renderLayerParent.getModel() instanceof HumanoidModel<?> parent) {
            PowerBackpackRenderer.render(poseStack, bufferSource, packedLight, parent);
        }
    }
}
