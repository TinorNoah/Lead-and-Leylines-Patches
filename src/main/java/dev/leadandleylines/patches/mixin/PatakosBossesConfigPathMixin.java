package dev.leadandleylines.patches.mixin;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.alberto.patakos_bosses.DivineMap", remap = false)
abstract class PatakosBossesConfigPathMixin {
    // Patakos's Bosses 1.3.24 passes List.of("botin.fijo") instead of List.of("botin", "fijo")
    // to ModConfigSpec.Builder.defineListAllowEmpty, causing NightConfig / ConfigTracker to
    // treat patakos_bosses.toml as invalid and rewrite it every ~2s on FileWatcher.
    @ModifyArg(
        method = "<clinit>()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/ModConfigSpec$Builder;defineListAllowEmpty(Ljava/util/List;Ljava/util/function/Supplier;Ljava/util/function/Predicate;)Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;"
        ),
        index = 0,
        remap = false
    )
    private static List<String> leylines$splitBotinFijoPath(List<String> path) {
        if (path != null && path.size() == 1 && "botin.fijo".equals(path.get(0))) {
            return List.of("botin", "fijo");
        }
        return path;
    }
}
