package com.mysterydynamics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mysterydynamics.client.MatrixHubRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumcraft.client.renderers.blockentity.InfusionMatrixBlockEntityRenderer;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;

/** 保证矩阵枢纽使用自己的贴图和内外层渲染，不依赖渲染器注册顺序。 */
@Mixin(InfusionMatrixBlockEntityRenderer.class)
public abstract class InfusionMatrixRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void mysterydynamics$renderMatrixHub(InfusionMatrixBlockEntity matrix, float partialTick,
                                                  PoseStack poseStack, MultiBufferSource buffer,
                                                  int packedLight, int packedOverlay, CallbackInfo ci) {
        if (MatrixHubRenderer.renderHub(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay)) {
            ci.cancel();
        }
    }
}
