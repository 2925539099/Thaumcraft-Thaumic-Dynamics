package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import thaumcraft.client.renderers.blockentity.InfusionMatrixBlockEntityRenderer;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.lib.render.InfusionMatrixHaloAnimation;

import java.util.Random;

/**
 * 矩阵枢纽渲染器。
 *
 * <p>普通矩阵枢纽完全复刻符文矩阵的 BASE + GLOW + HALO；
 * 符文矩阵2（反转）使用反向的 Y 轴旋转，并关闭 HALO。</p>
 */
public final class MatrixHubRenderer implements BlockEntityRenderer<InfusionMatrixBlockEntity> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "textures/models/matrix_hub.png");
    private static final RenderType BASE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final RenderType GLOW = RenderType.create(
            "mystery_dynamics_matrix_hub_glow",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536, true, true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .createCompositeState(false));
    private static final RenderType HALO = RenderType.create(
            "mystery_dynamics_matrix_hub_halo",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES,
            768, false, true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setCullState(RenderStateShard.CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    private static final Random HALO_RANDOM = new Random();

    private final InfusionMatrixBlockEntityRenderer vanilla;

    public MatrixHubRenderer(BlockEntityRendererProvider.Context context) {
        this.vanilla = new InfusionMatrixBlockEntityRenderer(context);
    }

    @Override
    public void render(InfusionMatrixBlockEntity matrix, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = matrix.getBlockState();
        boolean hub = state.is(MysteryDynamics.MATRIX_HUB.get())
                || state.is(MysteryDynamics.MATRIX_HUB_REVERSED.get());
        if (!hub) {
            vanilla.render(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay);
            return;
        }

        Entity camera = Minecraft.getInstance().getCameraEntity();
        float ticks = (camera == null ? 0.0F : (float) camera.tickCount) + partialTick;
        boolean reversed = state.is(MysteryDynamics.MATRIX_HUB_REVERSED.get());
        boolean halo = !reversed;
        renderMatrix(poseStack, buffer, packedLight, ticks, matrix.startUp(), matrix.active(),
                matrix.instability(), matrix.craftCount(), matrix.crafting(),
                matrix.clientCraftingTicks(), reversed, halo);
    }

    /** 物品渲染入口：不激活、不注魔，只画静态 BASE。 */
    public static void renderItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                  boolean reversed) {
        renderMatrix(poseStack, buffer, packedLight, 0.0F, 0.0F, false,
                0, 0, false, 0, reversed, false);
    }

    private static void renderMatrix(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     float ticks, float startup, boolean active, int instability,
                                     int craftCount, boolean crafting, int clientCraftingTicks,
                                     boolean reversed, boolean halo) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float direction = reversed ? -1.0F : 1.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(direction * (ticks % 360.0F) * startup));
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F * startup));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F * startup));

        VertexConsumer base = buffer.getBuffer(BASE);
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 2; z++) {
                    cube(poseStack, base, x, y, z, active, ticks, startup, instability, craftCount,
                            reversed, 0.45F, 0.5F, 255, 255, 255, 255, packedLight);
                }
            }
        }

        if (active) {
            VertexConsumer glow = buffer.getBuffer(GLOW);
            int alpha = (int) (180.0F + 60.0F * Mth.sin((ticks + craftCount * 4.0F) * 0.18F));
            alpha = Mth.clamp(alpha, 100, 255);
            for (int x = 0; x < 2; x++) {
                for (int y = 0; y < 2; y++) {
                    for (int z = 0; z < 2; z++) {
                        cube(poseStack, glow, x, y, z, true, ticks, startup, instability, craftCount,
                                reversed, 0.45F, 0.505F, 204, 26, 255, alpha, 0xF000F0);
                    }
                }
            }
            if (buffer instanceof MultiBufferSource.BufferSource batching) {
                batching.endBatch(GLOW);
            }
        }

        if (halo && crafting && clientCraftingTicks > 0) {
            renderHalo(poseStack, buffer, clientCraftingTicks);
            if (buffer instanceof MultiBufferSource.BufferSource batching) {
                batching.endBatch(HALO);
            }
        }
        poseStack.popPose();
    }

    private static void cube(PoseStack poseStack, VertexConsumer consumer, int x, int y, int z,
                             boolean active, float ticks, float startup, int instability, int craftCount,
                             boolean reversed, float scale, float boxSize,
                             int red, int green, int blue, int alpha, int packedLight) {
        poseStack.pushPose();
        float ox = x == 0 ? -0.25F : 0.25F;
        float oy = y == 0 ? -0.25F : 0.25F;
        float oz = z == 0 ? -0.25F : 0.25F;
        if (active) {
            ox += InfusionMatrixHaloAnimation.cubeOffset(ticks, startup, instability, craftCount, 0, x);
            oy += InfusionMatrixHaloAnimation.cubeOffset(ticks, startup, instability, craftCount, 1, y);
            oz += InfusionMatrixHaloAnimation.cubeOffset(ticks, startup, instability, craftCount, 2, z);
        }
        poseStack.translate(ox, oy, oz);
        float direction = reversed ? -1.0F : 1.0F;
        if (x > 0) {
            poseStack.mulPose(Axis.XP.rotationDegrees(direction * 90.0F));
        }
        if (y > 0) {
            poseStack.mulPose(Axis.YP.rotationDegrees(direction * 90.0F));
        }
        if (z > 0) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(direction * 90.0F));
        }
        poseStack.scale(scale, scale, scale);
        MatrixHubRenderHelper.renderBox(consumer, poseStack.last(),
                -boxSize, -boxSize, -boxSize, boxSize, boxSize, boxSize,
                0, 0, 16, 16, 16, 64.0F, 64.0F, packedLight, red, green, blue, alpha);
        poseStack.popPose();
    }

    private static void renderHalo(PoseStack poseStack, MultiBufferSource buffer, float craftCount) {
        float progress = InfusionMatrixHaloAnimation.progress(craftCount);
        if (progress <= 0.0F) {
            return;
        }
        int rayCount = Minecraft.getInstance().options.graphicsMode().get()
                == net.minecraft.client.GraphicsStatus.FAST ? 10 : 20;
        Random random = HALO_RANDOM;
        random.setSeed(245L);
        VertexConsumer consumer = buffer.getBuffer(HALO);
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        for (int ray = 0; ray < rayCount; ray++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(
                    random.nextFloat() * 360.0F + InfusionMatrixHaloAnimation.spinDegrees(craftCount)));
            float length = (random.nextFloat() * 20.0F + 5.0F) * progress / 20.0F;
            float radius = (random.nextFloat() * 2.0F + 1.0F) * progress / 20.0F;
            PoseStack.Pose pose = poseStack.last();
            triangle(consumer, pose, -0.866F * radius, length, -0.5F * radius,
                    0.866F * radius, length, -0.5F * radius);
            triangle(consumer, pose, 0.866F * radius, length, -0.5F * radius,
                    0.0F, length, radius);
            triangle(consumer, pose, 0.0F, length, radius,
                    -0.866F * radius, length, -0.5F * radius);
        }
        poseStack.popPose();
    }

    private static void triangle(VertexConsumer consumer, PoseStack.Pose pose,
                                 float x1, float y1, float z1, float x2, float y2, float z2) {
        consumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255);
        consumer.addVertex(pose, x1, y1, z1).setColor(204, 0, 255, 0);
        consumer.addVertex(pose, x2, y2, z2).setColor(204, 0, 255, 0);
    }

    @Override
    public AABB getRenderBoundingBox(InfusionMatrixBlockEntity matrix) {
        return new AABB(matrix.getBlockPos()).inflate(2.0);
    }
}
