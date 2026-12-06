package com.mysterydynamics.client;
import com.mysterydynamics.ModBlocks;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.mysterydynamics.MysteryDynamics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import thaumcraft.client.particles.BlockRuneParticle;
import thaumcraft.client.renderers.blockentity.InfusionMatrixBlockEntityRenderer;
import thaumcraft.common.blockentities.InfusionMatrixBlockEntity;
import thaumcraft.common.lib.render.InfusionMatrixHaloAnimation;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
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
    /** 发光层与原版一致：同一张贴图，取 y=32..63 的发光符文区。 */
    private static final int GLOW_TEX_V = 32;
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
        if (!renderHub(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay)) {
            vanilla.render(matrix, partialTick, poseStack, buffer, packedLight, packedOverlay);
        }
    }

    public static boolean renderHub(InfusionMatrixBlockEntity matrix, float partialTick, PoseStack poseStack,
                                    MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!matrix.getBlockState().is(ModBlocks.MATRIX_HUB.get())) {
            return false;
        }
        // 激活时的漂浮符文。原版来自 port.281 的 VfxEmitters.emitMatrices（matrix.active 分支），
        // 那套 VfxSources/VfxProfile 在编译用的 port.265 里不存在，所以这里用同一个
        // BlockRuneParticle + 同样的颜色/寿命/重力自行复现。
        if (matrix.active()) {
            Level level = matrix.getLevel();
            if (level != null) {
                emitActivationRunes(matrix, level);
            }
        }
        Entity camera = Minecraft.getInstance().getCameraEntity();
        float ticks = (camera == null ? 0.0F : (float) camera.tickCount) + partialTick;
        renderMatrix(poseStack, buffer, packedLight, ticks, matrix.startUp(), matrix.active(),
                matrix.instability(), matrix.craftCount(), matrix.crafting(),
                matrix.clientCraftingTicks());
        return true;
    }

    /** 每 tick 的符文发射状态（对应原版 VfxRate 的 carry 累积）。 */
    private static final class RuneEmitter {
        private float carry;
        private long lastTick = Long.MIN_VALUE;
        private float rate = -1.0F;
        private long rateTick = Long.MIN_VALUE;
    }

    /**
     * 反射读取 port.281 的 VfxSettings/VfxProfile。
     *
     * <p>编译用的 port.265 里没有 {@code thaumcraft.client.vfx} 这套类，直接引用会编译失败，
     * 所以运行时按需反射；取不到就退回原版 HIGH 档的 6 个/秒、密度 1.0。</p>
     */
    private static final class VanillaVfx {
        private static final float DEFAULT_RUNES_PER_SECOND = 6.0F;
        private static final double DEFAULT_DENSITY = 1.0;
        private static Method profileMethod;
        private static Method runesMethod;
        private static Method densityMethod;
        private static boolean resolved;

        private VanillaVfx() {
        }

        private static void resolve() {
            if (resolved) {
                return;
            }
            resolved = true;
            try {
                Class<?> settings = Class.forName("thaumcraft.client.vfx.VfxSettings");
                profileMethod = settings.getMethod("profile");
                densityMethod = settings.getMethod("density");
                Object profile = profileMethod.invoke(null);
                if (profile != null) {
                    runesMethod = profile.getClass().getMethod("infusionRunesPerSecond");
                }
            } catch (Throwable unavailable) {
                profileMethod = null;
                runesMethod = null;
                densityMethod = null;
            }
        }

        /** 原版 VfxProfile.infusionRunesPerSecond：LOW 0 / MEDIUM 4 / HIGH 6 / ULTRA 10。 */
        static float runesPerSecond() {
            resolve();
            if (profileMethod == null || runesMethod == null) {
                return DEFAULT_RUNES_PER_SECOND;
            }
            try {
                Object value = runesMethod.invoke(profileMethod.invoke(null));
                return value instanceof Number number ? number.floatValue() : DEFAULT_RUNES_PER_SECOND;
            } catch (Throwable throwable) {
                return DEFAULT_RUNES_PER_SECOND;
            }
        }

        static double density() {
            resolve();
            if (densityMethod == null) {
                return DEFAULT_DENSITY;
            }
            try {
                Object value = densityMethod.invoke(null);
                return value instanceof Number number ? number.doubleValue() : DEFAULT_DENSITY;
            } catch (Throwable throwable) {
                return DEFAULT_DENSITY;
            }
        }
    }

    private static final Map<BlockPos, RuneEmitter> RUNE_EMITTERS = new HashMap<>();
    private static final int RUNE_DURATION = 15;
    private static final float RUNE_GRAVITY = -0.012F;

    private static void emitActivationRunes(InfusionMatrixBlockEntity matrix, Level level) {
        if (!(level instanceof ClientLevel clientLevel)) {
            return;
        }
        BlockPos pos = matrix.getBlockPos();
        long now = level.getGameTime();
        RuneEmitter emitter = RUNE_EMITTERS.computeIfAbsent(pos, p -> new RuneEmitter());
        if (emitter.lastTick == now) {
            return;
        }
        emitter.lastTick = now;
        if (RUNE_EMITTERS.size() > 256) {
            RUNE_EMITTERS.clear();
        }
        // 画质设置每秒读一次就够，避免每 tick 反射
        if (emitter.rateTick == Long.MIN_VALUE || now - emitter.rateTick >= 20) {
            emitter.rate = VanillaVfx.runesPerSecond();
            emitter.rateTick = now;
        }
        // VfxRate.next 的等价累积：perSecond * min(1, density) / 20
        double density = VanillaVfx.density();
        if (emitter.rate <= 0.0F || density <= 0.0) {
            emitter.carry = 0.0F;
            return;
        }
        emitter.carry += (float) (emitter.rate * Math.min(1.0, density) / 20.0);
        int count = (int) emitter.carry;
        emitter.carry -= count;
        if (count <= 0) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(pos);
        var random = level.random;
        var engine = Minecraft.getInstance().particleEngine;
        for (int i = 0; i < count; i++) {
            // 颜色/寿命/重力与原版 VfxEmitters.emitMatrices 的 infusion runes 分支一致
            Particle particle = BlockRuneParticle.create(clientLevel, center,
                    0.65F + random.nextFloat() * 0.2F,
                    0.25F,
                    0.95F + random.nextFloat() * 0.05F,
                    RUNE_DURATION, RUNE_GRAVITY);
            if (particle != null) {
                engine.add(particle);
            }
        }
    }

    /** 物品渲染入口。 */
    public static void renderItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        renderMatrix(poseStack, buffer, packedLight, 0.0F, 0.0F,
                false, 0, 0, false, 0);
    }

    private static void renderMatrix(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     float ticks, float startup, boolean active, int instability,
                                     int craftCount, boolean crafting, int clientCraftingTicks) {
        // 外层：符文矩阵2（反转）。几何用 bbmodel 的倒角网格，
        // 材质面按符文矩阵（renderBox）的逻辑预先算好写进 MatrixHubMesh.UVS。
        drawOuterMesh(poseStack, buffer.getBuffer(BASE), packedLight, ticks, startup, active,
                instability, craftCount, 255, 255, 255, 255, 0);
        // 内层：正常符文矩阵，小的正向矩阵，提供 HALO
        drawRing(poseStack, buffer.getBuffer(BASE), packedLight, ticks, startup, active,
                instability, craftCount, 0.094F, 0.1375F, false, 255, 0, 255, 255, 255);

        if (active) {
            VertexConsumer glow = buffer.getBuffer(GLOW);
            int alpha = Mth.clamp((int) (180.0F + 60.0F
                    * Mth.sin((ticks + craftCount * 4.0F) * 0.18F)), 100, 255);
            drawOuterMesh(poseStack, glow, 0xF000F0, ticks, startup, true,
                    instability, craftCount, 204, 26, 255, alpha, GLOW_TEX_V);
            drawRing(poseStack, glow, 0xF000F0, ticks, startup, true,
                    instability, craftCount, 0.094F, 0.1375F, false, alpha, GLOW_TEX_V, 204, 26, 255);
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

    /**
     * 画外层倒角网格。
     *
     * <p>顶点已是方块空间（0..1，中心 0.5）：先把原点搬到方块中心、绕中心旋转，再搬回方块空间。
     * UV 用的是按符文矩阵 renderBox 逻辑预先算好的表；{@code texV} 为 0 取 base 区（y 0..31），
     * 为 32 取 glow 区（y 32..63），与原版 {@code infuser.png} 的分区一致。</p>
     */
    private static void drawOuterMesh(PoseStack poseStack, VertexConsumer consumer, int packedLight,
                                      float ticks, float startup, boolean active, int instability,
                                      int craftCount, int red, int green, int blue, int alpha, int texV) {
        float vOffset = texV / 64.0F;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-(ticks % 360.0F) * startup));
        // 与内层一样走符文矩阵的激活倾斜，只有绕 Y 自转方向相反。
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F * startup));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F * startup));
        if (active) {
            float bob = InfusionMatrixHaloAnimation.cubeOffset(
                    ticks, startup, instability, craftCount, 1, 0) * 0.5F;
            poseStack.translate(0.0F, bob, 0.0F);
        }
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < MatrixHubMesh.FACE_COUNT; i++) {
            float[] p = MatrixHubMesh.POSITIONS[i];
            float[] uv = MatrixHubMesh.UVS[i];
            // 统一法线：实体着色器按法线做方向光，逐面真实法线会让相邻面明暗跳变。
            for (int v = 0; v < 4; v++) {
                consumer.addVertex(pose, p[v * 3], p[v * 3 + 1], p[v * 3 + 2])
                        .setColor(red, green, blue, alpha)
                        .setUv(uv[v * 2], uv[v * 2 + 1] + vOffset)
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
