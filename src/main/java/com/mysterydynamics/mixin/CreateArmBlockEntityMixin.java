package com.mysterydynamics.mixin;

import com.mysterydynamics.compat.create.RevealGoggles;
import com.mysterydynamics.compat.create.RevealGogglesHolder;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 动力臂方块实体：记住挂的是哪种护目镜，并存进 NBT。不碰 Create 自己的 goggles 字段。 */
@Mixin(ArmBlockEntity.class)
public abstract class CreateArmBlockEntityMixin implements RevealGogglesHolder {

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
