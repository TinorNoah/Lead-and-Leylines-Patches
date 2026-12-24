package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock", remap = false)
abstract class JustDireThingsMachineDropMixin {
    // BaseMachineBlock.onRemove() always spills getMachineHandler() into the world. Explosions,
    // Level.destroyBlock and Create drills call getDrops() first, so the same items were also saved
    // inside the dropped block. Keep the settings, drop every inventory onRemove() spills: the
    // default handler and the two generators' own fuel handlers.
    @WrapOperation(
        method = "getDrops",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/CustomData;of(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/item/component/CustomData;"
        ),
        remap = false
    )
    private CustomData leylines$dropSpilledInventories(CompoundTag tag, Operation<CustomData> original) {
        CompoundTag attachments = tag.getCompound(AttachmentHolder.ATTACHMENTS_NBT_KEY);
        attachments.remove("justdirethings:machine_handler");
        attachments.remove("justdirethings:generator_item_handler");
        attachments.remove("justdirethings:generator_fluid_item_handler");
        return original.call(tag);
    }
}
