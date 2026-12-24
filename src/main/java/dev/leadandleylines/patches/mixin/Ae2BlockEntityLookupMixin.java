package dev.leadandleylines.patches.mixin;

import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.AEBaseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Adapted from CraftoriaCore (MIT), see THIRD_PARTY_NOTICES.md.
@Mixin(value = AEBaseEntityBlock.class, remap = false)
abstract class Ae2BlockEntityLookupMixin {
    // Shape and collision queries come through here and must never load a chunk (AE2 #9030).
    // Callers already treat null as "no block entity".
    @Inject(
        method = "getBlockEntity(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lappeng/blockentity/AEBaseBlockEntity;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void leylines$neverLoadChunk(BlockGetter getter, BlockPos pos, CallbackInfoReturnable<AEBaseBlockEntity> cir) {
        if (getter instanceof ServerLevel level
            && level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            cir.setReturnValue(null);
        }
    }
}
