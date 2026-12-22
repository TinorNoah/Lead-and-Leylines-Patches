package dev.leadandleylines.patches.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

final class FtbChunksClaimGuard {
    private static final boolean LOADED = ModList.get().isLoaded("ftbchunks");

    private FtbChunksClaimGuard() {}

    static boolean isClaimed(ServerLevel level, BlockPos pos) {
        return LOADED && FtbChunksClaimChecker.isClaimed(level, pos);
    }
}
