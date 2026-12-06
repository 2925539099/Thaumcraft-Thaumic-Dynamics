package com.mysterydynamics.compat;
import com.mysterydynamics.ModBlockEntities;

import com.mysterydynamics.MysteryDynamics;
import com.simibubi.create.AllBlocks;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import thaumcraft.api.aspects.EssentiaCapabilities;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.wands.WandTriggerRegistry;
import thaumcraft.common.items.TCFunctionalItems;
import thaumcraft.common.registry.TCBlocks;

/** 大型奥法离心机的法杖触发兼容层。 */
public final class LargeCentrifugeCompat {

    private LargeCentrifugeCompat() {
    }

    public static void register() {
        WandTriggerRegistry.registerWandBlockTrigger(new LargeCentrifugeTrigger(), 0,
                LargeCentrifugeCompat::isStructureBlock, "large_centrifuge");
        // receiveCanceled = false：领地/保护模组取消交互后不再成型（与炼狱锅炉一致）
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false,
                LargeCentrifugeCompat::onRightClickBlock);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT,
                ModBlockEntities.LARGE_CENTRIFUGE_PORT_BE.get(), (be, side) -> be);
    }

    private static boolean isStructureBlock(BlockState state) {
        return state.is(TCBlocks.ARCANE_STONE_BRICKS.get())
                || state.is(TCBlocks.ALCHEMICAL_CONSTRUCT.get())
                || state.is(AllBlocks.MECHANICAL_BEARING.get())
                || state.is(AllBlocks.WINDMILL_BEARING.get())
                || state.is(AllBlocks.CLUTCH.get());
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof TCFunctionalItems.WandCastingItem)) {
            return;
        }
        if (!isStructureBlock(event.getLevel().getBlockState(event.getPos()))) {
            return;
        }
        LargeCentrifugeTrigger.Outcome outcome =
                LargeCentrifugeTrigger.attempt(event.getLevel(), stack, player, event.getPos());
        if (outcome != LargeCentrifugeTrigger.Outcome.NOT_APPLICABLE) {
            // 失败时同样吞掉这次点击：否则法杖物品还会经由 WandTriggerRegistry
            // 再触发一次，导致提示与结构扫描重复。
            event.setCanceled(true);
            event.setCancellationResult(outcome == LargeCentrifugeTrigger.Outcome.FORMED
                    ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
        }
    }
}
