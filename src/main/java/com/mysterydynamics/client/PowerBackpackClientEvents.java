package com.mysterydynamics.client;

import com.mysterydynamics.ModItems;
import com.mysterydynamics.MysteryDynamics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@EventBusSubscriber(modid = MysteryDynamics.MODID, value = Dist.CLIENT)
public final class PowerBackpackClientEvents {

    private PowerBackpackClientEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // 早于 RegisterAdditional 触发 partial model 类加载
            PowerBackpackModels.init();
            CuriosRendererRegistry.register(ModItems.POWER_BACKPACK.get(), PowerBackpackCurioRenderer::new);
        });
    }
}
