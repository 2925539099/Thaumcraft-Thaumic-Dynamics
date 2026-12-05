package com.mysterydynamics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntityType;

import thaumcraft.common.registry.TCBlockEntityTypes;

import java.lang.reflect.Field;
import java.util.Map;

/** 在客户端初始化完成后强制替换原版符文矩阵渲染器。 */
final class MatrixHubRendererHooks {

    private MatrixHubRendererHooks() {
    }

    @SuppressWarnings("unchecked")
    static void replaceRenderer() {
        try {
            var minecraft = Minecraft.getInstance();
            var dispatcher = minecraft.getBlockEntityRenderDispatcher();
            Field field = dispatcher.getClass().getDeclaredField("renderers");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<BlockEntityType<?>, BlockEntityRenderer<?>> current =
                    (Map<BlockEntityType<?>, BlockEntityRenderer<?>>) field.get(dispatcher);
            Map<BlockEntityType<?>, BlockEntityRenderer<?>> renderers =
                    new java.util.HashMap<>(current);
            var context = new BlockEntityRendererProvider.Context(
                    dispatcher,
                    minecraft.getBlockRenderer(),
                    minecraft.getItemRenderer(),
                    minecraft.getEntityRenderDispatcher(),
                    minecraft.getEntityModels(),
                    minecraft.font);
            renderers.put(TCBlockEntityTypes.INFUSION_MATRIX.get(), new MatrixHubRenderer(context));
            field.set(dispatcher, renderers);
        } catch (Throwable throwable) {
            throw new RuntimeException("Unable to install matrix hub renderer", throwable);
        }
    }
}
