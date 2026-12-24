package dev.leadandleylines.patches.mixin;

import com.direwolf20.justdirethings.util.FakePlayerUtil;
import com.direwolf20.justdirethings.util.UsefulFakePlayer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FakePlayerUtil.class, remap = false)
abstract class JustDireThingsClickerSweepMixin {
    // The clicker's fake player is teleported, never ticked, so it always counts as airborne and
    // vanilla skips the sword sweep (Just Dire Things PR #530).
    @WrapOperation(
        method = "processUseEntity",
        at = @At(
            value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/util/UsefulFakePlayer;attack(Lnet/minecraft/world/entity/Entity;)V"
        ),
        remap = false
    )
    private static void leylines$attackFromGround(UsefulFakePlayer player, Entity target, Operation<Void> original) {
        player.setOnGround(true);
        original.call(player, target);
    }
}
