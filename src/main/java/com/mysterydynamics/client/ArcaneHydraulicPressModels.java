package com.mysterydynamics.client;

import com.mysterydynamics.MysteryDynamics;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** 奥法液压机的两个 partial model，必须在资源重载前创建（见 ClientEvents#clientSetup）。 */
public final class ArcaneHydraulicPressModels {

    public static final PartialModel BASE = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/arcane_hydraulic_press/base"));
    public static final PartialModel HEAD = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/arcane_hydraulic_press/head"));

    public static final PartialModel SHAFT = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/arcane_hydraulic_press/shaft"));

    private ArcaneHydraulicPressModels() {
    }

    /** 触发类加载与静态初始化。 */
    public static void init() {
    }
}
