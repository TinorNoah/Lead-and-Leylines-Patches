package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.muksc.taczpackupgrader.Upgrader", remap = false)
abstract class TaczPackUpgraderRecipeDirMixin {
    // Dual-format TaCZ gun packs (e.g., WaT-Fifth-Gate.zip) ship both legacy data/*/recipes/ and
    // native 1.21.1 data/*/recipe/, so Upgrader.upgradeRecipes throws FileAlreadyExistsException on Files.move.
    @WrapOperation(
        method = "upgradeRecipes(Ljava/nio/file/Path;)V",
        at = @At(
            value = "INVOKE",
            target = "Ljava/nio/file/Files;move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;"
        ),
        remap = false
    )
    private Path leylines$mergeExistingRecipeDirectory(
        Path source,
        Path target,
        CopyOption[] options,
        Operation<Path> original
    ) throws IOException {
        if (!Files.isDirectory(source) || !Files.isDirectory(target)) {
            return original.call(source, target, options);
        }
        List<Path> entries;
        try (Stream<Path> walk = Files.walk(source)) {
            entries = walk.toList();
        }
        for (Path entry : entries) {
            Path rel = source.relativize(entry);
            Path dest = target.resolve(rel);
            if (Files.isDirectory(entry)) {
                Files.createDirectories(dest);
            } else if (!Files.exists(dest)) {
                Files.createDirectories(dest.getParent());
                Files.move(entry, dest, options);
            }
        }
        entries.stream()
            .sorted(Comparator.reverseOrder())
            .forEach(entry -> {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException ignored) {
                }
            });
        return target;
    }
}
