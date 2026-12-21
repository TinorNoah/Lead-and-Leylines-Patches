package dev.leadandleylines.patches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.kryzenth.client.BackArmorCapeLayer", remap = false)
abstract class ClientKryzenthCapeLayerMixin {
    // Kryzenth 2.0.1 hardcodes the Forge 1.20.1 SRG field name "f_115291_" for LivingEntityRenderer.layers.
    @ModifyArg(
        method = "install(Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/fml/util/ObfuscationReflectionHelper;getPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;"
        ),
        index = 2,
        remap = false
    )
    private static String leylines$useMojmapLayersField(String fieldName) {
        return "f_115291_".equals(fieldName) ? "layers" : fieldName;
    }
}
