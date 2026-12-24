package dev.leadandleylines.patches.mixin;

import com.direwolf20.justdirethings.common.blockentities.SensorT1BE;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SensorT1BE.class, remap = false)
abstract class JustDireThingsSensorLivingMixin {
    @Shadow public SensorT1BE.SENSE_TARGET sense_target;

    // "Target All Living" has no check of its own and also fires on dropped items, arrows and boats.
    @Inject(method = "isValidEntity", at = @At("HEAD"), cancellable = true, remap = false)
    private void leylines$onlyLiving(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (this.sense_target == SensorT1BE.SENSE_TARGET.LIVING && !(entity instanceof LivingEntity)) cir.setReturnValue(false);
    }
}
