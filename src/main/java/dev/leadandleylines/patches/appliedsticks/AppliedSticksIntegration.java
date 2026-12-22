package dev.leadandleylines.patches.appliedsticks;

import dev.leadandleylines.patches.LeylinesPatches;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class AppliedSticksIntegration {
    private AppliedSticksIntegration() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(AppliedSticksIntegration::registerNetworking);
        modBus.addListener(AppliedSticksIntegration::onCommonSetup);
        NeoForge.EVENT_BUS.addListener(AppliedSticksServerEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(AppliedSticksServerEvents::onPlayerLogout);
        NeoForge.EVENT_BUS.addListener(AppliedSticksServerEvents::onServerStopping);
        if (FMLEnvironment.dist.isClient()) {
            AppliedSticksClientBootstrap.register();
        }
    }

    private static void registerNetworking(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(LeylinesPatches.MOD_ID);
        registrar.playToClient(StickJobPacket.TYPE, StickJobPacket.STREAM_CODEC, StickJobPacket.HANDLER);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(AppliedSticksAE2::register);
    }
}
