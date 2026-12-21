package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.victoriomods.taczballisticbreaching.ClientWeaponHeatHandler", remap = false)
abstract class ClientTacticalBreachingHeatGuardMixin {
    @Unique
    private static volatile ModConfigSpec leylines$spec;

    @Unique
    private static ModConfigSpec leylines$resolveSpec() {
        ModConfigSpec spec = leylines$spec;
        if (spec != null) {
            return spec;
        }
        try {
            Class<?> configClass = Class.forName("com.victoriomods.taczballisticbreaching.BallisticBlockConfig");
            spec = (ModConfigSpec) configClass.getField("SPEC").get(null);
            leylines$spec = spec;
            return spec;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    // TaCZ Tactical Breaching 1.0.7 calls ENABLE_WEAPON_HEAT.get() on client tick before
    // checking whether the config spec is loaded, risking a startup crash.
    @WrapOperation(
        method = "tick()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/ModConfigSpec$BooleanValue;get()Ljava/lang/Object;",
            ordinal = 0
        ),
        remap = false
    )
    private static Object leylines$guardUnloadedWeaponHeatConfig(
        ModConfigSpec.BooleanValue instance,
        Operation<Object> original
    ) {
        ModConfigSpec spec = leylines$resolveSpec();
        if (spec != null && !spec.isLoaded()) {
            return Boolean.FALSE;
        }
        return original.call(instance);
    }
}
