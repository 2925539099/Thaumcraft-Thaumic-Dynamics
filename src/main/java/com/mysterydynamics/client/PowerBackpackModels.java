package com.mysterydynamics.client;

import com.mysterydynamics.MysteryDynamics;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** 动力背包穿戴用模型（客户端初始化时创建，见 PowerBackpackClientEvents）。 */
public final class PowerBackpackModels {

    public static final PartialModel BACKPACK = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "entity/power_backpack"));

    private PowerBackpackModels() {
    }

    public static void init() {
    }
}
