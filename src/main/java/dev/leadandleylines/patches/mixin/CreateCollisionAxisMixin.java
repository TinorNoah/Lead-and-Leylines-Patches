package dev.leadandleylines.patches.mixin;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = "com.simibubi.create.foundation.collision.ContinuousOBBCollider$ContinuousSeparationManifold",
    remap = false
)
abstract class CreateCollisionAxisMixin {
    @Shadow Vec3 axis;
    @Shadow Vec3 normalAxis;

    // Create 6.0.10 nulls both axes here, and separate() only assigns them when the centre distance
    // is non-zero. An entity centred exactly on a contraption block leaves them null and
    // collideMany() then crashes on axis.x. A zero axis means "no push" for that step.
    @Inject(method = "reset", at = @At("TAIL"), remap = false)
    private void leylines$seedZeroAxes(CallbackInfo ci) {
        this.axis = Vec3.ZERO;
        this.normalAxis = Vec3.ZERO;
    }
}
