package dev.leadandleylines.patches.appliedsticks;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

final class AppliedSticksClientBootstrap {
    private AppliedSticksClientBootstrap() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(AppliedSticksClientEvents::onTooltip);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AppliedSticksClientEvents::onRenderBlockHighlight);
        NeoForge.EVENT_BUS.addListener(AppliedSticksClientEvents::onClientLogout);
    }
}
