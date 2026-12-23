package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "io.github.genichimaruo.singuloarsenal.compat.jei.ArsenalJeiPlugin", remap = false)
abstract class ClientSinguloArsenalJeiNullResultMixin {
    // Singulo Arsenal 0.4.2 calls Recipe.getResultItem(...).is(...) on every JEI recipe during client tick;
    // return ItemStack.EMPTY when a modded recipe returns null so JEI reconciliation cannot crash the client.
    @WrapOperation(
        method = "makesRailgun(Ljava/lang/Object;Lnet/minecraft/client/Minecraft;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Recipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"
        ),
        remap = false
    )
    private static ItemStack leylines$nullSafeResultItem(
        Recipe<?> recipe,
        HolderLookup.Provider registries,
        Operation<ItemStack> original
    ) {
        ItemStack result = original.call(recipe, registries);
        return result != null ? result : ItemStack.EMPTY;
    }
}
