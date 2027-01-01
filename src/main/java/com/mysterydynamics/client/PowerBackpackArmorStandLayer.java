package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.decoration.ArmorStand;

/** 盔甲架形态：盔甲架胸甲栏里放着动力背包时，同样把背包模型画在盔甲架背后。 */
public class PowerBackpackArmorStandLayer extends RenderLayer<ArmorStand, ArmorStandArmorModel> {

    public PowerBackpackArmorStandLayer(RenderLayerParent<ArmorStand, ArmorStandArmorModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       ArmorStand armorStand, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (armorStand.isInvisible() || !PowerBackpackRenderer.wearing(armorStand)) {
            return;
        }
        PowerBackpackRenderer.render(poseStack, bufferSource, packedLight, getParentModel());
    }
}
