package com.mysterydynamics.compat.create;

import org.jetbrains.annotations.Nullable;

/** 让本模组能读写 Create 方块实体上的“揭示护目镜”状态。 */
public interface RevealGogglesHolder {

    /** 挂着的护目镜类型后缀（物品 id 的 path），没挂时为 null。 */
    @Nullable
    String md$revealSuffix();

    void md$setRevealSuffix(@Nullable String suffix);
}
