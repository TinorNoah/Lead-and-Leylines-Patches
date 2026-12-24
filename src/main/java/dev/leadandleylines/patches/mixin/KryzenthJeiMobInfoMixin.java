package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.kryzenth.compat.jei.KryzenthJeiPlugin", remap = false)
abstract class KryzenthJeiMobInfoMixin {
    // Kryzenth 2.0.1 asks each spawn egg for its default mob with a null stack, which 1.21.1 dereferences,
    // so JEI drops the plugin before any mob page is added. An empty stack means "default mob".
    @WrapOperation(
        method = "mobInfo",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/SpawnEggItem;getType(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/EntityType;"
        ),
        remap = false
    )
    private static EntityType<?> leylines$defaultMob(SpawnEggItem egg, ItemStack stack, Operation<EntityType<?>> original) {
        return original.call(egg, stack == null ? ItemStack.EMPTY : stack);
    }
}
