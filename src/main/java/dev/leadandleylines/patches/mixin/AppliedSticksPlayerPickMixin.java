package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.benbenlaw.appliedsticks.event.ServerEvents", remap = false)
abstract class AppliedSticksPlayerPickMixin {
    @Unique
    private static final TagKey<Item> LEYLINES$CONSTRUCTION_STICKS =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("constructionstick", "construction_sticks"));

    @Unique
    private static final ResourceLocation LEYLINES$WIRELESS_LINK_TARGET_ID =
        ResourceLocation.fromNamespaceAndPath("ae2", "wireless_link_target");

    @Unique
    private static volatile DataComponentType<?> leylines$wirelessLinkTarget;

    // Applied Construction Sticks raycasts on every server PlayerTick before checking the held item;
    // returning null here lets its else branch still clean up lastSentPositions without forcing chunk loads.
    @WrapOperation(
        method = "updateStickJob(Lnet/neoforged/neoforge/event/tick/PlayerTickEvent$Pre;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;pick(DFZ)Lnet/minecraft/world/phys/HitResult;"
        ),
        remap = false
    )
    private static HitResult leylines$skipPickWithoutLinkedConstructionStick(
        Player player,
        double hitDistance,
        float partialTicks,
        boolean hitFluids,
        Operation<HitResult> original
    ) {
        ItemStack heldItem = player.getMainHandItem();
        if (heldItem.isEmpty() || !heldItem.is(LEYLINES$CONSTRUCTION_STICKS)) {
            return null;
        }
        DataComponentType<?> linkTarget = leylines$wirelessLinkTarget;
        if (linkTarget == null) {
            linkTarget = BuiltInRegistries.DATA_COMPONENT_TYPE.get(LEYLINES$WIRELESS_LINK_TARGET_ID);
            leylines$wirelessLinkTarget = linkTarget;
        }
        if (linkTarget != null && !heldItem.has(linkTarget)) {
            return null;
        }
        return original.call(player, hitDistance, partialTicks, hitFluids);
    }
}
