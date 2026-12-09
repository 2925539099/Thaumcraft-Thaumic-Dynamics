package com.mysterydynamics.mixin;

import com.mysterydynamics.compat.create.RevealGoggles;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 动力臂：手持揭示护目镜右击也能挂上装饰。 */
@Mixin(ArmBlock.class)
public abstract class CreateArmBlockMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true, require = 0)
    private void mysterydynamics$attachRevealGoggles(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                     Player player, InteractionHand hand, BlockHitResult hit,
                                                     CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (RevealGoggles.attach(level, pos, stack)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
        }
    }
}
