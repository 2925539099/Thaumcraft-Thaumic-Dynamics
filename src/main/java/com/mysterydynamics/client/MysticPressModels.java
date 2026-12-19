package com.mysterydynamics.client;

import com.mysterydynamics.MysteryDynamics;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** 神秘冲压机的 partial model（客户端初始化时创建，见 ClientEvents#clientSetup）。 */
public final class MysticPressModels {

    public static final PartialModel BASE = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/mystic_press/base"));
    public static final PartialModel HEAD = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/mystic_press/head"));
    public static final PartialModel SHAFT = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "block/mystic_press/shaft"));

    private MysticPressModels() {
    }

    public static void init() {
    }
}
