package com.mysterydynamics.mixin;

import com.mysterydynamics.compat.create.RevealGoggles;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 货物蛙港：手持揭示护目镜右击挂装饰，并记住是哪一种。 */
@Mixin(FrogportBlockEntity.class)
public abstract class CreateFrogportBlockEntityMixin implements RevealGogglesHolder {

    @Unique
    @Nullable
    private String mysterydynamics$revealSuffix;

    @Override
    @Nullable
    public String md$revealSuffix() {
        return this.mysterydynamics$revealSuffix;
    }

    @Override
    public void md$setRevealSuffix(@Nullable String suffix) {
        this.mysterydynamics$revealSuffix = suffix;
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true, require = 0)
    private void mysterydynamics$useRevealGoggles(Player player, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (player == null) {
            return;
        }
        FrogportBlockEntity self = (FrogportBlockEntity) (Object) this;
        if (RevealGoggles.attach(self.getLevel(), self.getBlockPos(), player.getMainHandItem())) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
        }
    }

    @Inject(method = "write", at = @At("TAIL"), require = 0)
    private void mysterydynamics$writeRevealGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                    boolean clientPacket, CallbackInfo ci) {
        if (this.mysterydynamics$revealSuffix != null) {
            tag.putString(RevealGoggles.nbtKey(), this.mysterydynamics$revealSuffix);
        }
    }

    @Inject(method = "read", at = @At("TAIL"), require = 0)
    private void mysterydynamics$readRevealGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                   boolean clientPacket, CallbackInfo ci) {
        String value = tag.getString(RevealGoggles.nbtKey());
        this.mysterydynamics$revealSuffix = value.isEmpty() ? null : value;
    }
}
