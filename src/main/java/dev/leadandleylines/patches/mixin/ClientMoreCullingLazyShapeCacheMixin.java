package dev.leadandleylines.patches.mixin;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase", priority = 1500, remap = false)
abstract class ClientMoreCullingLazyShapeCacheMixin {
    @Unique
    private static final ThreadLocal<Boolean> LEYLINES$LAZY_INIT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Unique
    private static volatile MethodHandle leylines$initShapeCacheHandle;

    @Unique
    private volatile boolean leylines$cullShapeReady;

    // MoreCulling eagerly iterates Block.BLOCK_STATE_REGISTRY calling moreculling$initShapeCache()
    // during resource reload, defeating ModernFix dynamic_resources (~738 MiB extra live heap and
    // ~25-29s reload stall). Turn eager calls into cheap invalidations and populate on first query.
    @Inject(method = "moreculling$initShapeCache()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void leylines$deferShapeCacheInit(CallbackInfo ci) {
        if (!Boolean.TRUE.equals(LEYLINES$LAZY_INIT.get())) {
            this.leylines$cullShapeReady = false;
            ci.cancel();
        }
    }

    @Inject(
        method = "moreculling$getFaceCullingShape(Lnet/minecraft/core/Direction;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"),
        remap = false
    )
    private void leylines$ensureShapeCacheInitialized(Direction direction, CallbackInfoReturnable<?> cir) {
        if (this.leylines$cullShapeReady) {
            return;
        }
        synchronized (this) {
            if (this.leylines$cullShapeReady) {
                return;
            }
            MethodHandle handle = leylines$initShapeCacheHandle;
            if (handle == null) {
                try {
                    handle = MethodHandles.publicLookup().findVirtual(
                        BlockBehaviour.BlockStateBase.class,
                        "moreculling$initShapeCache",
                        MethodType.methodType(void.class)
                    );
                    leylines$initShapeCacheHandle = handle;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Failed to resolve MoreCulling moreculling$initShapeCache", e);
                }
            }
            LEYLINES$LAZY_INIT.set(Boolean.TRUE);
            try {
                handle.invoke(this);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable t) {
                throw new RuntimeException("Failed to lazily initialize MoreCulling shape cache", t);
            } finally {
                LEYLINES$LAZY_INIT.set(Boolean.FALSE);
            }
            this.leylines$cullShapeReady = true;
        }
    }
}
