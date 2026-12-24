package dev.leadandleylines.patches.mixin;

import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Adapted from CraftoriaCore (MIT), see THIRD_PARTY_NOTICES.md.
@Pseudo
@Mixin(targets = "com.glodblock.github.extendedae.common.tileentities.matrix.TileAssemblerMatrixBase", remap = false)
abstract class ExtendedAeMatrixShapeUpdateMixin {
    // Only POWERED/FORMED change here, which no neighbour's shape depends on. Without this flag every
    // power change shape-updates the neighbours and loads the chunk next door, even mid-unload.
    @ModifyArg(
        method = "updateSubType",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
        ),
        index = 2,
        remap = false
    )
    private int leylines$skipShapeUpdates(int flags) {
        return flags | Block.UPDATE_KNOWN_SHAPE;
    }
}
