package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.victoriomods.taczballisticbreaching.DistantGunshotHandler", remap = false)
abstract class TacticalBreachingGunshotLogMixin {
    @Unique
    private static final MethodHandle LEYLINES$DEBUG_ENABLED = leylines$resolveDebugEnabled();

    @Unique
    private static MethodHandle leylines$resolveDebugEnabled() {
        try {
            Class<?> handler = Class.forName("com.victoriomods.taczballisticbreaching.DistantGunshotHandler");
            Method method = handler.getDeclaredMethod("debugEnabled");
            method.setAccessible(true);
            return MethodHandles.lookup().unreflect(method);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Unique
    private static boolean leylines$isDebugEnabled() {
        if (LEYLINES$DEBUG_ENABLED == null) {
            return false;
        }
        try {
            return (boolean) LEYLINES$DEBUG_ENABLED.invokeExact();
        } catch (Throwable ignored) {
            return false;
        }
    }

    // TaCZ Tactical Breaching 1.0.7 hardcodes several LOGGER.info calls per gunshot in
    // handleGunEvent, ignoring its own distantGunshotDebugLogging toggle.
    @WrapOperation(
        method = "handleGunEvent(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/fml/LogicalSide;Lcom/victoriomods/taczballisticbreaching/DistantGunshotHandler$WeaponInfo;)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;)V"
        ),
        remap = false
    )
    private static void leylines$gateGunshotLog1(
        Logger logger,
        String format,
        Object arg,
        Operation<Void> original
    ) {
        if (leylines$isDebugEnabled()) {
            original.call(logger, format, arg);
        }
    }

    @WrapOperation(
        method = "handleGunEvent(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/fml/LogicalSide;Lcom/victoriomods/taczballisticbreaching/DistantGunshotHandler$WeaponInfo;)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"
        ),
        remap = false
    )
    private static void leylines$gateGunshotLog2(
        Logger logger,
        String format,
        Object arg1,
        Object arg2,
        Operation<Void> original
    ) {
        if (leylines$isDebugEnabled()) {
            original.call(logger, format, arg1, arg2);
        }
    }

    @WrapOperation(
        method = "handleGunEvent(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/fml/LogicalSide;Lcom/victoriomods/taczballisticbreaching/DistantGunshotHandler$WeaponInfo;)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;info(Ljava/lang/String;[Ljava/lang/Object;)V"
        ),
        remap = false
    )
    private static void leylines$gateGunshotLogVarargs(
        Logger logger,
        String format,
        Object[] args,
        Operation<Void> original
    ) {
        if (leylines$isDebugEnabled()) {
            original.call(logger, format, args);
        }
    }
}
