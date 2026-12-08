package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 研究台上铅笔的渲染：直接画笔槽里那件物品的**物品模型**，不再自建三角面。
 *
 * <p>好处是完全走原版 {@code ItemRenderer} + 物品模型 JSON，
 * 贴图、UV、朝向都由模型文件决定，不存在手工拼接导致的 UV 错位。</p>
 *
 * <p>摆放：物品模型默认是立在 XY 平面、朝 +Z 的一张「卡片」，
 * 这里绕 X 轴转 90° 让它平躺在桌面，再绕 Y 轴摆成斜角。</p>
 */
public final class ResearchTablePencilRenderer {

    /** 桌面高度：桌子模型顶面约在 y = 1.0 格，笔稍微抬一点避免 z-fighting。 */
    private static final float SURFACE_Y = 1.02F;
    /** 平躺位置（方块内的相对坐标）。 */
    private static final float POS_X = 0.34F;
    private static final float POS_Z = 0.28F;
    /** 桌面内旋转角度（原 -35°，额外再转 180°）。 */
    private static final float YAW = 145.0F;
    /** 缩放：物品模型默认 1 格大小，缩到铅笔的观感。 */
    private static final float SCALE = 0.45F;

    private ResearchTablePencilRenderer() {
    }

    public static void render(ItemStack stack, PoseStack pose, MultiBufferSource buffer) {
        if (stack.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(POS_X, SURFACE_Y, POS_Z);
        pose.mulPose(Axis.YP.rotationDegrees(YAW));
        // 立着 → 躺平
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.scale(SCALE, SCALE, SCALE);
        minecraft.getItemRenderer().renderStatic(
                stack,
                ItemDisplayContext.NONE,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                pose,
                buffer,
                minecraft.level,
                0);
        pose.popPose();
    }
}
