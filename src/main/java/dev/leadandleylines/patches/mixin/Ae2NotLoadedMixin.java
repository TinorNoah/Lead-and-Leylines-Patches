package dev.leadandleylines.patches.mixin;

import appeng.blockentity.AEBaseBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Adapted from CraftoriaCore (MIT), see THIRD_PARTY_NOTICES.md. Applied to the shared notLoaded()
// check so AE2 addons that rely on it are covered too.
@Mixin(value = AEBaseBlockEntity.class, remap = false)
abstract class Ae2NotLoadedMixin {
    // hasChunkAt() only checks the ticket level, so it passes for chunks that are still loading or
    // are being unloaded. The block update that follows then waits on that chunk. Under C2ME, which
    // unloads inside other loads, the server thread waits on itself (AE2 #9030).
    @ModifyReturnValue(method = "notLoaded", at = @At("RETURN"), remap = false)
    private boolean leylines$requireFullChunk(boolean notLoaded) {
        BlockEntity self = (BlockEntity) (Object) this;
        return notLoaded || self.getLevel() instanceof ServerLevel level
            && level.getChunkSource().getChunkNow(self.getBlockPos().getX() >> 4, self.getBlockPos().getZ() >> 4) == null;
    }
}
