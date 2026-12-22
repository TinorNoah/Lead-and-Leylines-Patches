package dev.leadandleylines.patches.mixin;

import dev.leadandleylines.patches.fluid.FluidThrottleTracker;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerLevel.class, remap = false)
abstract class FluidThrottleServerLevelMixin {
    @Inject(
        method = "tickFluid",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"
        ),
        cancellable = true,
        remap = false
    )
    private void leylines$throttleDistantFluidTick(BlockPos pos, Fluid fluid, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (ThreadLocalRandom.current().nextFloat() < FluidThrottleTracker.DELAY_CHANCE
            && FluidThrottleTracker.canDelay(level, pos)) {
            level.scheduleTick(pos, fluid, fluid.getTickDelay(level));
            ci.cancel();
        }
    }
}
