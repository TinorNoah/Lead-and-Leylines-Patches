package dev.leadandleylines.patches.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, priority = 1500, remap = false)
abstract class ClientPointBlankHotbarCompatMixin {
    @Unique
    private static final Logger LEYLINES_LOGGER = LogUtils.getLogger();

    @Unique
    private static boolean leylines$lookupAttempted;

    @Unique
    private static boolean leylines$lookupFailed;

    @Unique
    private static MethodHandle leylines$runSyncCompute;

    @Unique
    private static MethodHandle leylines$getCoordinatorInstance;

    @Unique
    private static MethodHandle leylines$tryQueueSlotChange;

    @TargetHandler(
        mixin = "com.atir.molecularmanipulator.mixin.LanternClientInventoryMixin$HotbarKeys",
        name = "lantern$select"
    )
    @WrapOperation(
        method = "@MixinSquared:Handler",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/entity/player/Inventory;selected:I",
            opcode = Opcodes.PUTFIELD
        ),
        remap = false
    )
    private void leylines$deferPointBlankHotbarSelection(
        Inventory inventory,
        int selected,
        Operation<Void> original
    ) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && leylines$isDeferredByPointBlank(player, selected)) {
            return;
        }
        original.call(inventory, selected);
    }

    @Unique
    private static boolean leylines$isDeferredByPointBlank(LocalPlayer player, int selected) {
        if (!leylines$ensurePointBlankHandles()) {
            return false;
        }
        try {
            Supplier<Boolean> check = () -> leylines$invokeTryQueueSlotChange(player, selected);
            Object result = leylines$runSyncCompute.invoke(check);
            return Boolean.TRUE.equals(result);
        } catch (Throwable error) {
            if (!leylines$lookupFailed) {
                leylines$lookupFailed = true;
                LEYLINES_LOGGER.error("Failed delegating Point Blank hotbar swap check", error);
            }
            return false;
        }
    }

    @Unique
    private static boolean leylines$invokeTryQueueSlotChange(LocalPlayer player, int selected) {
        try {
            Object coordinator = leylines$getCoordinatorInstance.invoke();
            return Boolean.TRUE.equals(leylines$tryQueueSlotChange.invoke(coordinator, player, selected));
        } catch (Throwable error) {
            if (!leylines$lookupFailed) {
                leylines$lookupFailed = true;
                LEYLINES_LOGGER.error("Failed invoking Point Blank GunHandSwapCoordinator", error);
            }
            return false;
        }
    }

    @Unique
    private static synchronized boolean leylines$ensurePointBlankHandles() {
        if (leylines$lookupAttempted) {
            return !leylines$lookupFailed;
        }
        leylines$lookupAttempted = true;
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> clientEventHandler =
                Class.forName("com.vicmatskiv.pointblank.client.ClientEventHandler");
            Class<?> coordinatorClass =
                Class.forName("com.vicmatskiv.pointblank.client.GunHandSwapCoordinator");

            leylines$runSyncCompute = lookup.findStatic(
                clientEventHandler,
                "runSyncCompute",
                MethodType.methodType(Object.class, Supplier.class)
            );
            leylines$getCoordinatorInstance = lookup.findStatic(
                coordinatorClass,
                "getInstance",
                MethodType.methodType(coordinatorClass)
            );
            leylines$tryQueueSlotChange = lookup.findVirtual(
                coordinatorClass,
                "tryQueueDeferredMainHandSlotChange",
                MethodType.methodType(boolean.class, LocalPlayer.class, int.class)
            );
            return true;
        } catch (Throwable error) {
            leylines$lookupFailed = true;
            LEYLINES_LOGGER.error("Failed resolving Point Blank hotbar swap handles", error);
            return false;
        }
    }
}
