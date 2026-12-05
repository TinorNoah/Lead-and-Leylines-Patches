package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.crist.celestech.cliente.guia.wiki.RecetasWiki", remap = false)
abstract class CelestechWikiNullRecipeResultMixin {
    @ModifyReturnValue(
        method = "resultado(Lnet/minecraft/world/item/crafting/Recipe;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"),
        remap = false
    )
    private static ItemStack leylines$emptyIfNullResult(ItemStack original) {
        return original == null ? ItemStack.EMPTY : original;
    }
}
