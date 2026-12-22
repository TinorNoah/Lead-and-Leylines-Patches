package dev.leadandleylines.patches.appliedsticks;

import java.util.Set;
import net.minecraft.core.BlockPos;

final class AppliedSticksClientState {
    private static volatile Set<BlockPos> positions = Set.of();

    private AppliedSticksClientState() {}

    static void setPositions(Set<BlockPos> newPositions) {
        positions = newPositions == null ? Set.of() : newPositions;
    }

    static Set<BlockPos> getPositions() {
        return positions;
    }

    static void clear() {
        positions = Set.of();
    }
}
