package dev.leadandleylines.patches.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.leadandleylines.patches.BlockAtlasSpriteDownscaler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpriteLoader.class, remap = false)
abstract class ClientBlockAtlasSpriteCapMixin {
    @Unique
    private static final Logger LEYLINES$LOGGER = LoggerFactory.getLogger("leylines_patches");

    @Shadow(remap = false)
    @Final
    private ResourceLocation location;

    @Unique
    private int leylines$downscaledCount;

    @Unique
    private long leylines$savedFramePixels;

    // Hook stitch() rather than loadAndStitch() because rep_ae2_bridge cancels loadAndStitch()
    // at HEAD and calls SpriteResourceLoader.create() directly. Every sprite enters stitch().
    @ModifyVariable(
        method = "stitch(Ljava/util/List;ILjava/util/concurrent/Executor;)Lnet/minecraft/client/renderer/texture/SpriteLoader$Preparations;",
        at = @At("HEAD"),
        argsOnly = true,
        remap = false
    )
    private List<SpriteContents> leylines$capOversizedBlockSprites(List<SpriteContents> contents) {
        this.leylines$downscaledCount = 0;
        this.leylines$savedFramePixels = 0L;
        int maxDim = BlockAtlasSpriteDownscaler.maxFrameSize();
        if (!TextureAtlas.LOCATION_BLOCKS.equals(this.location) || maxDim <= 0) {
            return contents;
        }

        List<SpriteContents> result = new ArrayList<>(contents.size());
        for (SpriteContents sprite : contents) {
            if (sprite.getClass() != SpriteContents.class) {
                result.add(sprite);
                continue;
            }
            int fw = sprite.width();
            int fh = sprite.height();
            int scale = BlockAtlasSpriteDownscaler.computeScaleFactor(fw, fh, maxDim);
            if (scale <= 1) {
                result.add(sprite);
                continue;
            }
            NativeImage image = sprite.getOriginalImage();
            if (image.format() != NativeImage.Format.RGBA || fw <= 0 || fh <= 0) {
                result.add(sprite);
                continue;
            }
            int imgW = image.getWidth();
            int imgH = image.getHeight();
            int cols = imgW / fw;
            int rows = imgH / fh;
            if (cols <= 0 || rows <= 0) {
                result.add(sprite);
                continue;
            }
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
            SpriteContents replacement = new SpriteContents(
                sprite.name(), new FrameSize(newFw, newFh), scaled, sprite.metadata()
            );
            sprite.close();
            this.leylines$downscaledCount++;
            this.leylines$savedFramePixels += (long) fw * fh - (long) newFw * newFh;
            result.add(replacement);
        }
        return result;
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
        if (TextureAtlas.LOCATION_BLOCKS.equals(this.location)) {
            SpriteLoader.Preparations prep = cir.getReturnValue();
            double savedM = this.leylines$savedFramePixels / 1_000_000.0;
            LEYLINES$LOGGER.info(
                "[leylines_patches] blocks atlas stitched at {}x{} (downscaled {} sprites > {}px, saved ~{}M frame px)",
                prep.width(),
                prep.height(),
                this.leylines$downscaledCount,
                BlockAtlasSpriteDownscaler.maxFrameSize(),
                String.format("%.1f", savedM)
            );
        }
    }
}
