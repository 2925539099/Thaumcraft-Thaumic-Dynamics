package com.mysterydynamics;

import com.mysterydynamics.item.ExoskeletonAttachRecipe;
import com.mysterydynamics.item.ExoskeletonDetachRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 本模组的特殊合成配方序列化器。 */
public final class ModRecipes {

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MysteryDynamics.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ExoskeletonAttachRecipe>> EXOSKELETON_ATTACH_SERIALIZER =
            RECIPE_SERIALIZERS.register("exoskeleton_attach",
                    () -> new SimpleCraftingRecipeSerializer<>(ExoskeletonAttachRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ExoskeletonDetachRecipe>> EXOSKELETON_DETACH_SERIALIZER =
            RECIPE_SERIALIZERS.register("exoskeleton_detach",
                    () -> new SimpleCraftingRecipeSerializer<>(ExoskeletonDetachRecipe::new));

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
