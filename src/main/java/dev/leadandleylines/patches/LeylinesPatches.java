package dev.leadandleylines.patches;

import dev.leadandleylines.patches.appliedsticks.AppliedSticksIntegration;
import dev.leadandleylines.patches.fluid.FluidThrottleTracker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(LeylinesPatches.MOD_ID)
public final class LeylinesPatches {
    public static final String MOD_ID = "leylines_patches";

    public LeylinesPatches(IEventBus modBus) {
        FluidThrottleTracker.register();
        if (ModList.get().isLoaded("ae2") && ModList.get().isLoaded("constructionstick")) {
            AppliedSticksIntegration.init(modBus);
        }
    }
}
