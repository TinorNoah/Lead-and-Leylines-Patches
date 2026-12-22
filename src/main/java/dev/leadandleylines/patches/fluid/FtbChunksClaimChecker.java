package dev.leadandleylines.patches.fluid;

import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class FtbChunksClaimChecker {
    private FtbChunksClaimChecker() {}

    static boolean isClaimed(ServerLevel level, BlockPos pos) {
        FTBChunksAPI.API api = FTBChunksAPI.api();
        if (!api.isManagerLoaded()) {
            return false;
        }
        return api.getManager().getChunk(new ChunkDimPos(level, pos)) != null;
    }
}
