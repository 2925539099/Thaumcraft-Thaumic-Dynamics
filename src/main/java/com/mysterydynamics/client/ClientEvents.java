package com.mysterydynamics.client;

import com.mysterydynamics.MysteryDynamics;
import com.simibubi.create.content.equipment.potatoCannon.PotatoCannonItemRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchBookApi;
import thaumcraft.common.registry.TCBlockEntityTypes;

/** 客户端注册（专用服务器不会加载本类）。 */
@EventBusSubscriber(modid = MysteryDynamics.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {

    static {
        // 尽早注册别名，确保研究书构建页面时已经生效。
        ResearchBookApi.addPageAlias(key -> switch (key) {
            case "INFERNALFURNACE_LINK" -> "INFERNALFURNACE";
            default -> key;
        });
        ResearchBookApi.addConstructSource(key -> {
            if (!"INTEGRATED_ESSENTIA_STORAGE".equals(key)) {
                return List.of();
            }
            ItemStack engineering = new ItemStack(MysteryDynamics.ENGINEERING_CONSTRUCT_ITEM.get());
            ItemStack tank = new ItemStack(MysteryDynamics.REINFORCED_ESSENTIA_TANK_ITEM.get());
            List<ItemStack> blocks = new java.util.ArrayList<>(27);
            // 研究书从上往下显示：顶层、中层、底层。
            for (int i = 0; i < 9; i++) blocks.add(i % 3 == 1 ? ItemStack.EMPTY : tank);
            for (int i = 0; i < 9; i++) blocks.add(i % 3 == 1 ? engineering : tank);
            for (int i = 0; i < 9; i++) blocks.add(engineering);
            AspectList cost = new AspectList()
                    .add(Aspect.AIR, 75).add(Aspect.FIRE, 75)
                    .add(Aspect.WATER, 75).add(Aspect.EARTH, 75)
                    .add(Aspect.ENTROPY, 75).add(Aspect.ORDER, 75);
            return List.of(new ResearchBookApi.Construct(cost, blocks, 3, 3, 3));
        });
        NeoForge.EVENT_BUS.addListener(StressTooltipEvents::onItemTooltip);
        ArcaneTurbinePartialModels.init();
    }

    private static final java.util.List<String> RESEARCH_ICONS = java.util.List.of(
            "textures/research/test_icon.png",
            "textures/research/cooperative_work.png",
            "textures/research/money_and_power.png",
            "textures/research/outsourcing.png",
            "textures/misc/r_infernal_boiler.png",
            "thaumcraft:textures/misc/r_infernalfurnace.png",
            "textures/misc/r_large_centrifuge.png",
            "textures/misc/r_integrated_essentia_storage.png");

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(MysteryDynamics.HIGH_PRESSURE_LAUNCHER.get(),
                PotatoCannonItemRenderer.DECORATOR);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TCBlockEntityTypes.INFUSION_MATRIX.get(), MatrixHubRenderer::new);
        event.registerBlockEntityRenderer(MysteryDynamics.REDSTONE_ENGINE_BE.get(), RedstoneEngineRenderer::new);
        event.registerBlockEntityRenderer(MysteryDynamics.INFERNAL_BOILER_BE.get(),
                InfernalBoilerRenderer::new);
        event.registerBlockEntityRenderer(MysteryDynamics.ARCANE_TURBINE_BE.get(),
                ArcaneTurbineRenderer::new);
        event.registerBlockEntityRenderer(MysteryDynamics.ESSENTIA_INTEGRATION_BE.get(),
                EssentiaIntegrationRenderer::new);
        event.registerEntityRenderer(EntityType.VILLAGER, MysticVillagerRenderer::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        // 游戏总线监听只注册一次（RegisterRenderers 不保证只触发一次）。
        NeoForge.EVENT_BUS.addListener(InfernalBoilerWorldRenderer::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(EssentiaIntegrationWorldRenderer::onRenderLevel);
        event.enqueueWork(() -> {
            ClientEvents.preloadResearchIcons();
            MatrixHubRendererHooks.replaceRenderer();
        });
    }

    @SubscribeEvent
    public static void registerReloadListeners(
            net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        // F3+T / 切换资源包后丢弃锅炉模型与 sprite 缓存。
        event.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                        InfernalBoilerRenderer.clearCaches());
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getRenderer(EntityType.VILLAGER) instanceof VillagerRenderer renderer) {
            renderer.addLayer(new MechanistSkinLayer(renderer));
        }
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new TravelerBootsSetLayer(renderer, event.getEntityModels()));
            }
        }
    }

    private static void preloadResearchIcons() {
        // 自定义研究图标不会自动进入纹理管理器；不预加载时研究书会画成黑紫缺失纹理。
        // 列表需与 data/mystery_dynamics/research/**/*.json 中的 "icon" 保持一致。
        var textureManager = Minecraft.getInstance().getTextureManager();
        for (String path : RESEARCH_ICONS) {
            ResourceLocation id = path.contains(":")
                    ? ResourceLocation.parse(path)
                    : ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, path);
            textureManager.getTexture(id);
        }
    }
}
