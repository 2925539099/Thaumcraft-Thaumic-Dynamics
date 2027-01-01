package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * 通用人形生物背包渲染层：任何基于原版 {@link HumanoidModel} 的生物（玩家、盔甲架、僵尸/骷髅等原版人形、
 * 以及沿用原版人形模型的其它模组生物），只要胸甲栏穿着动力背包，就在背后绘制背包模型。
 * 若该生物通过 Curios 背部饰品栏佩戴，则走 {@link PowerBackpackCurioRenderer}。
 */
public class PowerBackpackHumanoidLayer<T extends LivingEntity, M extends HumanoidModel<T>>
        extends RenderLayer<T, M> {

    public PowerBackpackHumanoidLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       T entity, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !PowerBackpackRenderer.wearing(entity)) {
            return;
        }
        PowerBackpackRenderer.render(poseStack, bufferSource, packedLight, getParentModel());
    }
}
