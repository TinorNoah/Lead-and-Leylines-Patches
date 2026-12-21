package dev.leadandleylines.patches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// Marker Mixin (dedicated server only) triggering LeylinesMixinPlugin.preApply to stub
// appendHoverText() so JVM verification never loads net.minecraft.client.player.LocalPlayer.
@Pseudo
@Mixin(targets = "com.kryzenth.royal.RoyalArmorItem", remap = false)
abstract class ServerKryzenthRoyalArmorMixin {}
