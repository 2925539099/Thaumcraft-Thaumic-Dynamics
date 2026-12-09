package com.mysterydynamics.compat.create;

import com.mojang.logging.LogUtils;
import com.mysterydynamics.MysteryDynamics;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 只给渲染器用的模型表，服务端不加载。
 *
 * <p>Flywheel 的 {@code PartialModel} 必须在资源重载开始前创建，才会被
 * {@code PartialModelEventHandler.onRegisterAdditional} 登记成 standalone 模型参与烘焙。
 * 因此由客户端初始化阶段调用 {@link #preload()} 预建，而不是等渲染时才建
 * （否则会拿到 missing model，也就是粉黑格）。</p>
 */
public final class RevealGogglesClient {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 本模组随包发布的护目镜外观后缀，与 {@code assets/.../models/block/reveal_goggles} 一一对应。 */
    private static final String[] SUFFIXES = {
            "goggles_revealing",
            "revealing_engineer_goggles",
    };

    private static final Map<String, PartialModel> ARM_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, PartialModel> FROGPORT_CACHE = new ConcurrentHashMap<>();

    private RevealGogglesClient() {
    }

    /** 在 FMLClientSetupEvent 里调用，必须早于第一次资源重载。 */
    public static void preload() {
        int count = 0;
        for (String suffix : SUFFIXES) {
            if (arm(suffix) != null) {
                count++;
            }
            if (frogport(suffix) != null) {
                count++;
            }
        }
        LOGGER.info("[goggles] preloaded {} models for {} goggle types", count, SUFFIXES.length);
    }

    @Nullable
    public static PartialModel arm(@Nullable String suffix) {
        if (suffix == null) {
            return null;
        }
        PartialModel cached = ARM_CACHE.get(suffix);
        if (cached != null) {
            return cached;
        }
        PartialModel created = partial("arm_" + suffix);
        if (created == null) {
            LOGGER.warn("[goggles] model missing: arm_{}", suffix);
        } else {
            ARM_CACHE.put(suffix, created);
        }
        return created;
    }

    @Nullable
    public static PartialModel frogport(@Nullable String suffix) {
        if (suffix == null) {
            return null;
        }
        PartialModel cached = FROGPORT_CACHE.get(suffix);
        if (cached != null) {
            return cached;
        }
        PartialModel created = partial("frogport_" + suffix);
        if (created == null) {
            LOGGER.warn("[goggles] model missing: frogport_{}", suffix);
        } else {
            FROGPORT_CACHE.put(suffix, created);
        }
        return created;
    }

    @Nullable
    private static PartialModel partial(String name) {
        try {
            return PartialModel.of(ResourceLocation.fromNamespaceAndPath(
                    MysteryDynamics.MODID, "block/reveal_goggles/" + name));
        } catch (Exception e) {
            LOGGER.warn("[goggles] failed to create partial model {}", name, e);
            return null;
        }
    }
}
