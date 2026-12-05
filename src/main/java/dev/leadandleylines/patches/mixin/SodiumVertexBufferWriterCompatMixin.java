package dev.leadandleylines.patches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// Empty on purpose: LeylinesMixinPlugin.preApply bridges VertexBufferWriter.push <-> sodium$push.
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter", remap = false)
interface SodiumVertexBufferWriterCompatMixin {}
