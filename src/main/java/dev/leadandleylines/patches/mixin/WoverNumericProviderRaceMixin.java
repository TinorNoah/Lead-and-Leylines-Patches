package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.betterx.wover.surface.api.noise.NumericProviderRegistry", remap = false)
abstract class WoverNumericProviderRaceMixin {
    // Better End and Better Nether fill this registry from their constructors, which NeoForge runs in
    // parallel. It is backed by plain HashMaps, so now and then startup dies. Better Nether skips
    // WorldWeaver's register helper, so the lock has to be on the registry itself.
    @WrapOperation(
        method = "<clinit>",
        at = @At(value = "NEW", target = "(Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Lifecycle;)Lnet/minecraft/core/MappedRegistry;"),
        remap = false
    )
    private static MappedRegistry<Object> leylines$lockedRegistry(
        ResourceKey<? extends Registry<Object>> key, Lifecycle lifecycle, Operation<MappedRegistry<Object>> original
    ) {
        return new MappedRegistry<>(key, lifecycle) {
            @Override
            public synchronized Holder.Reference<Object> register(ResourceKey<Object> id, Object value, RegistrationInfo info) {
                return super.register(id, value, info);
            }
        };
    }
}
