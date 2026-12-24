package dev.leadandleylines.patches.mixin;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.source.SourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.leadandleylines.patches.SourceCapTile;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SourceUtil.class, remap = false)
abstract class ArsNouveauSourceCapMixin {
    private static final String GET_BLOCK_ENTITY =
        "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;";

    // Ars Nouveau 5.14.0 only accepts SourceJarTile here, so Ars Energistique's ME Source Jar, a block
    // entity that is itself an ISourceCap, is invisible to every Ars machine.
    @WrapOperation(method = "canTakeSource", at = @At(value = "INVOKE", target = GET_BLOCK_ENTITY), remap = false)
    private static BlockEntity leylines$takeFromCap(
        Level level, BlockPos pos, Operation<BlockEntity> original, @Local List<ISpecialSourceProvider> providers
    ) {
        BlockEntity be = original.call(level, pos);
        if (be instanceof ISourceCap cap && cap.getSource() > 0) {
            providers.add(new SourceProvider(new SourceCapTile(cap), pos.immutable()));
        }
        return be;
    }

    @WrapOperation(method = "canGiveSource", at = @At(value = "INVOKE", target = GET_BLOCK_ENTITY), remap = false)
    private static BlockEntity leylines$giveToCap(
        Level level, BlockPos pos, Operation<BlockEntity> original, @Local List<ISpecialSourceProvider> providers
    ) {
        BlockEntity be = original.call(level, pos);
        if (be instanceof ISourceCap cap && cap.receiveSource(1, true) > 0) {
            providers.add(new SourceProvider(new SourceCapTile(cap), pos.immutable()));
        }
        return be;
    }
}
