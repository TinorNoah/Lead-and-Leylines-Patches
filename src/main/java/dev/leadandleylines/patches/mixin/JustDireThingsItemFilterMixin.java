package dev.leadandleylines.patches.mixin;

import com.direwolf20.justdirethings.common.blockentities.basebe.FilterableBE;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FilterableBE.class, remap = false)
interface JustDireThingsItemFilterMixin {
    // The entity filter only understands spawn eggs and creature catchers, so dropped items never
    // match it (Just Dire Things #414). Check them against the normal item filter.
    @Inject(method = "isEntityValidFilter", at = @At("HEAD"), cancellable = true, remap = false)
    private void leylines$filterDroppedItems(Entity entity, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof ItemEntity item) cir.setReturnValue(((FilterableBE) this).isStackValidFilter(item.getItem()));
    }
}
