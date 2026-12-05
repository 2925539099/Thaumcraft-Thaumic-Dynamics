package com.mysterydynamics.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

/** 允许把矩阵枢纽方块加入神秘时代原版 INFUSION_MATRIX 方块实体类型的有效方块集合。 */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {

    @Accessor("validBlocks")
    Set<Block> mysterydynamics$getValidBlocks();

    @Mutable
    @Accessor("validBlocks")
    void mysterydynamics$setValidBlocks(Set<Block> blocks);
}
