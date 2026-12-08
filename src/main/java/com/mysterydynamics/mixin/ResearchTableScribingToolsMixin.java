package com.mysterydynamics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mysterydynamics.client.ResearchTablePencilRenderer;
import com.mysterydynamics.item.PencilItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumcraft.common.blockentities.ResearchTableBlockEntity;

/**
 * 笔槽里放铅笔时，用「物品模型」替换研究台上原版的墨水瓶座 + 羽毛笔。
 *
 * <p>{@code ResearchTableBlockEntityRenderer#renderScribingTools} 同时画墨水瓶座与羽毛笔，
 * 这里整段取消，改画槽里那件物品的物品模型（走原版 {@code ItemRenderer}，
 * 贴图与朝向由 {@code models/item/pencil.json} 决定）。
 * 槽里放本体笔与墨时保持原样。</p>
 */
@Mixin(targets = "thaumcraft.client.renderers.blockentity.ResearchTableBlockEntityRenderer")
public abstract class ResearchTableScribingToolsMixin {

    /** render 与 renderScribingTools 都在渲染线程上跑，用来把方块实体带进静态方法。 */
    @Unique
    private static final ThreadLocal<ResearchTableBlockEntity> CURRENT_TABLE = new ThreadLocal<>();

    @Inject(method = "render", at = @At("HEAD"))
    private void mysterydynamics$captureTable(ResearchTableBlockEntity table, float partialTick,
                                              PoseStack poseStack, MultiBufferSource buffer,
                                              int packedLight, int packedOverlay, CallbackInfo ci) {
        CURRENT_TABLE.set(table);
    }

    @Inject(method = "renderScribingTools", at = @At("HEAD"), cancellable = true)
    private static void mysterydynamics$replaceVanillaTools(PoseStack poseStack, MultiBufferSource buffer,
                                                            int packedLight, CallbackInfo ci) {
        ResearchTableBlockEntity table = CURRENT_TABLE.get();
        if (table == null) {
            return;
        }
        ItemStack tools = table.getItem(0);
        if (!(tools.getItem() instanceof PencilItem)) {
            return;
        }
        ci.cancel();
        ResearchTablePencilRenderer.render(tools, poseStack, buffer);
    }
}
