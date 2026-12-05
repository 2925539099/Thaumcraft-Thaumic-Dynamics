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
import net.minecraft.world.phys.AABB;

import thaumcraft.client.renderers.blockentity.InfusionMatrixBlockEntityRenderer;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.lib.render.InfusionMatrixHaloAnimation;

import java.util.Random;

/**
 * 矩阵枢纽渲染器。
 *
 * <p>一个方块内部绘制两层矩阵：外层是正常方向的矩阵，内层是反转的小矩阵。
 * 外层有 BASE + GLOW + HALO；内层只有 BASE + GLOW，不绘制 HALO。</p>
 */
public final class MatrixHubRenderer implements BlockEntityRenderer<InfusionMatrixBlockEntity> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "textures/models/matrix_hub.png");
    private static final RenderType BASE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final ResourceLocation GLOW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "textures/models/matrix_hub_glow.png");
    private static final RenderType GLOW = RenderType.create(
            "mystery_dynamics_matrix_hub_glow",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536, true, true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(GLOW_TEXTURE, false, false))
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
        if (!renderHub(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay)) {
            vanilla.render(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay);
        }
    }

    private static boolean LOGGED;

    public static boolean renderHub(InfusionMatrixBlockEntity matrix, float partialTick, PoseStack poseStack,
                                    MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!matrix.getBlockState().is(MysteryDynamics.MATRIX_HUB.get())) {
            if (!LOGGED) { LOGGED = true; System.out.println("[MATRIXHUB] not hub state=" + matrix.getBlockState()); }
            return false;
        }
        if (!LOGGED) { LOGGED = true; System.out.println("[MATRIXHUB] rendering custom"); }
        Entity camera = Minecraft.getInstance().getCameraEntity();
        float ticks = (camera == null ? 0.0F : (float) camera.tickCount) + partialTick;
        renderMatrix(poseStack, buffer, packedLight, ticks, matrix.startUp(), matrix.active(),
                matrix.instability(), matrix.craftCount(), matrix.crafting(),
                matrix.clientCraftingTicks());
        return true;
    }

    /** 物品渲染入口。 */
    public static void renderItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                  boolean ignoredReversed) {
        renderMatrix(poseStack, buffer, packedLight, 0.0F, 0.0F,
                false, 0, 0, false, 0);
    }

    private static void renderMatrix(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     float ticks, float startup, boolean active, int instability,
                                     int craftCount, boolean crafting, int clientCraftingTicks) {
        // 外层：符文矩阵2（反转），大的反向矩阵，无 HALO
        drawRing(poseStack, buffer.getBuffer(BASE), packedLight, ticks, startup, active, instability, craftCount, 0.25F, 0.45F, true, 255, 255, 255, 255, 0);
        // 内层：正常符文矩阵，小的正向矩阵，提供 HALO
        drawRing(poseStack, buffer.getBuffer(BASE), packedLight, ticks, startup, active,
                instability, craftCount, 0.094F, 0.1375F, false, 255, 255, 255, 255, 0);

        if (active) {
            VertexConsumer glow = buffer.getBuffer(GLOW);
            int alpha = Mth.clamp((int) (180.0F + 60.0F
                    * Mth.sin((ticks + craftCount * 4.0F) * 0.18F)), 100, 255);
            drawRing(poseStack, glow, 0xF000F0, ticks, startup, true, instability, craftCount, 0.25F, 0.45F, true, alpha, 0, 204, 26, 255);
            drawRing(poseStack, glow, 0xF000F0, ticks, startup, true,
                    instability, craftCount, 0.094F, 0.1375F, false, alpha, 0, 204, 26, 255);
            if (buffer instanceof MultiBufferSource.BufferSource batching) {
                batching.endBatch(GLOW);
            }
        }

        if (crafting && clientCraftingTicks > 0) {
            renderHalo(poseStack, buffer, clientCraftingTicks);
            if (buffer instanceof MultiBufferSource.BufferSource batching) {
                batching.endBatch(HALO);
            }
        }
    }

    private static void drawOuterMesh(PoseStack poseStack, VertexConsumer consumer, int packedLight,
                                      float ticks, float startup, boolean active, int instability,
                                      int craftCount, int red, int green, int blue, int alpha,
                                      boolean glow) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-(ticks % 360.0F) * startup));
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F * startup));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F * startup));
        if (active) {
            float bob = InfusionMatrixHaloAnimation.cubeOffset(
                    ticks, startup, instability, craftCount, 1, 0) * 0.5F;
            poseStack.translate(0.0F, bob, 0.0F);
        }
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < MatrixHubMesh.FACE_COUNT; i++) {
            float[] p = MatrixHubMesh.POSITIONS[i];
            float[] uv = MatrixHubMesh.UVS[i];
            int element = MatrixHubMesh.FACE_ELEMENT[i];
            float cx = MatrixHubMesh.CENTERS[element][0];
            float cy = MatrixHubMesh.CENTERS[element][1];
            float cz = MatrixHubMesh.CENTERS[element][2];
            int[] rot = MatrixHubMesh.ROTATIONS[element];
            for (int v = 0; v < 4; v++) {
                float x = p[v * 3] - cx;
                float y = p[v * 3 + 1] - cy;
                float z = p[v * 3 + 2] - cz;
                float rx = (float) Math.toRadians(-rot[0]);
                float ry = (float) Math.toRadians(-rot[1]);
                float rz = (float) Math.toRadians(-rot[2]);
                float y1 = y * (float) Math.cos(rx) - z * (float) Math.sin(rx);
                float z1 = y * (float) Math.sin(rx) + z * (float) Math.cos(rx);
                float x2 = x * (float) Math.cos(ry) + z1 * (float) Math.sin(ry);
                float z2 = -x * (float) Math.sin(ry) + z1 * (float) Math.cos(ry);
                float x3 = x2 * (float) Math.cos(rz) - y1 * (float) Math.sin(rz);
                float y3 = x2 * (float) Math.sin(rz) + y1 * (float) Math.cos(rz);
                consumer.addVertex(pose, x3 + cx, y3 + cy, z2 + cz)
                        .setColor(red, green, blue, alpha)
                        .setUv(uv[v * 2], uv[v * 2 + 1])
                        .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                        .setLight(packedLight)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F);
            }
        }
        poseStack.popPose();
    }

    private static void drawRing(PoseStack poseStack, VertexConsumer consumer, int packedLight,
                                 float ticks, float startup, boolean active, int instability,
                                 int craftCount, float offset, float scale, boolean reversed,
                                 int alpha, int texV, int red, int green, int blue) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float direction = reversed ? -1.0F : 1.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(direction * (ticks % 360.0F) * startup));
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F * startup));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F * startup));

        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 2; z++) {
                    poseStack.pushPose();
                    float ox = x == 0 ? -offset : offset;
                    float oy = y == 0 ? -offset : offset;
                    float oz = z == 0 ? -offset : offset;
                    if (active) {
                        ox += InfusionMatrixHaloAnimation.cubeOffset(
                                ticks, startup, instability, craftCount, 0, x);
                        oy += InfusionMatrixHaloAnimation.cubeOffset(
                                ticks, startup, instability, craftCount, 1, y);
                        oz += InfusionMatrixHaloAnimation.cubeOffset(
                                ticks, startup, instability, craftCount, 2, z);
                    }
                    poseStack.translate(ox, oy, oz);
                    if (x > 0) {
                        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                    }
                    if (y > 0) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                    }
                    if (z > 0) {
                        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
                    }
                    poseStack.scale(scale, scale, scale);
                    MatrixHubRenderHelper.renderBox(consumer, poseStack.last(),
                            -0.5F, -0.5F, -0.5F, 0.5F, 0.5F, 0.5F,
                            0, texV, 16, 16, 16, 64.0F, 64.0F,
                            packedLight, red, green, blue, alpha);
                    poseStack.popPose();
                }
            }
        }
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
