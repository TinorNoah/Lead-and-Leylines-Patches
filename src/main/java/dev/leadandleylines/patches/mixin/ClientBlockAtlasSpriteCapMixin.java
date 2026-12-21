package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import dev.leadandleylines.patches.BlockAtlasSpriteDownscaler;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpriteLoader.class, remap = false)
abstract class ClientBlockAtlasSpriteCapMixin {
    @Unique
    private static final Logger LEYLINES$LOGGER = LoggerFactory.getLogger("leylines_patches");

    @Shadow(remap = false)
    @Final
    private ResourceLocation location;

    @Unique
    private final AtomicInteger leylines$downscaledCount = new AtomicInteger();

    @Unique
    private final AtomicLong leylines$savedFramePixels = new AtomicLong();

    @WrapOperation(
        method = "loadAndStitch(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/ResourceLocation;ILjava/util/concurrent/Executor;Ljava/util/Collection;)Ljava/util/concurrent/CompletableFuture;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;create(Ljava/util/Collection;)Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;"
        ),
        remap = false
    )
    private SpriteResourceLoader leylines$wrapBlockAtlasLoader(
        Collection<MetadataSectionSerializer<?>> serializers,
        Operation<SpriteResourceLoader> original
    ) {
        SpriteResourceLoader delegate = original.call(serializers);
        int maxDim = BlockAtlasSpriteDownscaler.maxFrameSize();
        if (!TextureAtlas.LOCATION_BLOCKS.equals(this.location) || maxDim <= 0) {
            return delegate;
        }
        this.leylines$downscaledCount.set(0);
        this.leylines$savedFramePixels.set(0);
        return (id, resource, constructor) -> delegate.loadSprite(
            id,
            resource,
            (spriteId, frameSize, image, metadata) -> {
                if (image.format() != NativeImage.Format.RGBA || frameSize.width() <= 0 || frameSize.height() <= 0) {
                    return constructor.create(spriteId, frameSize, image, metadata);
                }
                int fw = frameSize.width();
                int fh = frameSize.height();
                int scale = BlockAtlasSpriteDownscaler.computeScaleFactor(fw, fh, maxDim);
                if (scale <= 1) {
                    return constructor.create(spriteId, frameSize, image, metadata);
                }
                int imgW = image.getWidth();
                int imgH = image.getHeight();
                int cols = imgW / fw;
                int rows = imgH / fh;
                int newFw = Math.max(1, fw / scale);
                int newFh = Math.max(1, fh / scale);

                int[] srcPixels = new int[imgW * imgH];
                for (int y = 0; y < imgH; y++) {
                    int rowBase = y * imgW;
                    for (int x = 0; x < imgW; x++) {
                        srcPixels[rowBase + x] = image.getPixelRGBA(x, y);
                    }
                }
                NativeImage scaled = new NativeImage(NativeImage.Format.RGBA, newFw * cols, newFh * rows, false);
                for (int row = 0; row < rows; row++) {
                    for (int col = 0; col < cols; col++) {
                        int[] frame = BlockAtlasSpriteDownscaler.downscaleFrameRgba(
                            srcPixels, imgW, col * fw, row * fh, fw, fh, newFw, newFh
                        );
                        int dstX = col * newFw;
                        int dstY = row * newFh;
                        for (int dy = 0; dy < newFh; dy++) {
                            int frameRow = dy * newFw;
                            for (int dx = 0; dx < newFw; dx++) {
                                scaled.setPixelRGBA(dstX + dx, dstY + dy, frame[frameRow + dx]);
                            }
                        }
                    }
                }
                image.close();
                this.leylines$downscaledCount.incrementAndGet();
                this.leylines$savedFramePixels.addAndGet((long) fw * fh - (long) newFw * newFh);
                return constructor.create(spriteId, new FrameSize(newFw, newFh), scaled, metadata);
            }
        );
    }

    @Inject(
        method = "stitch(Ljava/util/List;ILjava/util/concurrent/Executor;)Lnet/minecraft/client/renderer/texture/SpriteLoader$Preparations;",
        at = @At("RETURN"),
        remap = false
    )
    private void leylines$logBlockAtlasSummary(
        List<SpriteContents> contents,
        int mipLevel,
        Executor executor,
        CallbackInfoReturnable<SpriteLoader.Preparations> cir
    ) {
        int count = this.leylines$downscaledCount.get();
        if (TextureAtlas.LOCATION_BLOCKS.equals(this.location) && count > 0) {
            SpriteLoader.Preparations prep = cir.getReturnValue();
            double savedM = this.leylines$savedFramePixels.get() / 1_000_000.0;
            LEYLINES$LOGGER.info(
                "[leylines_patches] blocks atlas stitched at {}x{} (downscaled {} sprites > {}px, saved ~{}M frame px)",
                prep.width(),
                prep.height(),
                count,
                BlockAtlasSpriteDownscaler.maxFrameSize(),
                String.format("%.1f", savedM)
            );
        }
    }
}
