package dev.leadandleylines.patches.mixin;

import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NetworkRegistry.class, remap = false)
abstract class FakePlayerHasChannelMixin {
    // A FakePlayer's connection never has a netty channel, so asking whether it can receive a payload
    // throws. Village Standing asks while an iron golem is being hurt, which takes the server down.
    @Inject(
        method = "hasChannel(Lnet/minecraft/network/Connection;Lnet/minecraft/network/ConnectionProtocol;Lnet/minecraft/resources/ResourceLocation;)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void leylines$noChannelWithoutConnection(
        Connection connection, ConnectionProtocol protocol, ResourceLocation payloadId, CallbackInfoReturnable<Boolean> cir
    ) {
        if (connection.channel() == null) cir.setReturnValue(false);
    }
}
