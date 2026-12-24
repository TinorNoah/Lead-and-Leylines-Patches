package dev.leadandleylines.patches.mixin;

import com.direwolf20.justdirethings.common.entities.CreatureCatcherEntity;
import com.direwolf20.justdirethings.common.items.CreatureCatcher;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CreatureCatcherEntity.class, remap = false)
abstract class JustDireThingsCreatureCatcherMixin {
    // The mob is saved into the item on impact but only removed a few ticks later, so a second
    // catcher (or a killing blow) in that window yields the mob twice. Remove it as it is saved.
    @Inject(method = "captureMob", at = @At("TAIL"), remap = false)
    private void leylines$removeCapturedMob(Mob mob, CallbackInfo ci) {
        if (CreatureCatcher.hasEntity(((CreatureCatcherEntity) (Object) this).getReturnStack())) mob.discard();
    }
}
