package com.mysterydynamics.client;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.model.HumanoidModel;
import com.mysterydynamics.ModBlockEntities;
import com.mysterydynamics.ModItems;

import com.mysterydynamics.MysteryDynamics;
import com.simibubi.create.content.equipment.potatoCannon.PotatoCannonItemRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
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
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchBookApi;

/** 客户端注册（专用服务器不会加载本类）。 */
@EventBusSubscriber(modid = MysteryDynamics.MODID, value = Dist.CLIENT)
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
            ItemStack engineering = new ItemStack(ModItems.ENGINEERING_CONSTRUCT_ITEM.get());
            ItemStack tank = new ItemStack(ModItems.REINFORCED_ESSENTIA_TANK_ITEM.get());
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
        NeoForge.EVENT_BUS.addListener(ExoskeletonTooltipEvents::onItemTooltip);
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
        event.register(ModItems.HIGH_PRESSURE_LAUNCHER.get(),
                PotatoCannonItemRenderer.DECORATOR);
    }

    /**
     * 矩阵枢纽物品的自定义渲染器。
     *
     * <p>替代已废弃的 {@code Item#initializeClient}：元数据事件会把扩展登记到客户端，
     * 渲染器仍按需懒创建，避免在客户端初始化阶段过早构造 BEWLR。</p>
     */
    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new MatrixHubItemRenderer();
                }
                return renderer;
            }
        }, ModItems.MATRIX_HUB_ITEM.get());
        // 注意：高压动力发射器不能在这里注册。Create 的 PotatoCannonItem 会在
        // initializeClient 里注册自己的渲染器，两边同时注册会触发
        // "Duplicate client extensions registration" 崩溃，所以它保留在物品类内覆写。
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // 不替换本体的注魔矩阵渲染器：矩阵枢纽由 InfusionMatrixRendererMixin 接管，
        // 普通矩阵继续用本体的渲染器（含它更大的渲染包围盒和注魔特效）。
        event.registerBlockEntityRenderer(ModBlockEntities.REDSTONE_ENGINE_BE.get(), RedstoneEngineRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_HYDRAULIC_PRESS_BE.get(), ArcaneHydraulicPressRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MYSTIC_PRESS_BE.get(), MysticPressRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.INFERNAL_BOILER_BE.get(),
                InfernalBoilerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_TURBINE_BE.get(),
                ArcaneTurbineRenderer::new);
        event.registerEntityRenderer(EntityType.VILLAGER, MysticVillagerRenderer::new);
    }

    @SubscribeEvent
    public static void registerGeometryLoaders(
            net.neoforged.neoforge.client.event.ModelEvent.RegisterGeometryLoaders event) {
        event.register(EssentiaStationModel.LOADER, new EssentiaStationModel.Loader());
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        // 游戏总线监听只注册一次（RegisterRenderers 不保证只触发一次）。
        NeoForge.EVENT_BUS.addListener(InfernalBoilerWorldRenderer::onRenderLevel);
        event.enqueueWork(ClientEvents::preloadResearchIcons);
        event.enqueueWork(ArcaneHydraulicPressModels::init);
        event.enqueueWork(MysticPressModels::init);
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
                renderer.addLayer(new PowerBackpackHumanoidLayer(renderer));
            }
        }
        addBackpackLayerToHumanoids(event);
    }

    /**
     * 统一给所有使用原版 HumanoidModel 的人形生物渲染器挂上动力背包图层：
     * 盔甲架、僵尸/骷髅/猪灵/灾厄村民等原版人形，以及沿用原版人形模型的其它模组生物。
     * 玩家在上面通过 getSkins() 处理；不使用 HumanoidModel 的自定义模型（如 GeckoLib 生物）无法通用挂载，会被跳过。
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addBackpackLayerToHumanoids(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type == EntityType.PLAYER) {
                continue;
            }
            try {
                EntityRenderer<?> renderer = event.getRenderer((EntityType) type);
                if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
                    living.addLayer(new PowerBackpackHumanoidLayer(living));
                }
            } catch (Exception ignored) {
                // 个别实体类型没有独立渲染器或取渲染器时抛异常，跳过即可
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
