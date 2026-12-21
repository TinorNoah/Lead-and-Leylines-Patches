package dev.leadandleylines.patches;

/**
 * Pure JDK downscaling helper for capping oversized client blocks.png-atlas sprites
 * at load time without modifying third-party JARs or breaking animated frame strips.
 * Pixel integers use Minecraft NativeImage RGBA (little-endian ABGR) layout.
 */
public final class BlockAtlasSpriteDownscaler {
    public static final int DEFAULT_MAX_FRAME_SIZE = 128;
    public static final int NARROW_STRIP_MIN_DIM = 32;
    public static final String MAX_FRAME_SIZE_PROPERTY = "leylines.maxBlockAtlasSpriteSize";

    private BlockAtlasSpriteDownscaler() {}

    public static int maxFrameSize() {
        String raw = System.getProperty(MAX_FRAME_SIZE_PROPERTY);
        if (raw == null || raw.isBlank()) {
            return DEFAULT_MAX_FRAME_SIZE;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return DEFAULT_MAX_FRAME_SIZE;
        }
    }

    public static int computeScaleFactor(int frameWidth, int frameHeight, int maxDim) {
        if (maxDim <= 0 || frameWidth <= 0 || frameHeight <= 0) {
            return 1;
        }
        // Preserve skinny fluid/blade strips (e.g. 16x512, 32x1024) so width never collapses to a few pixels.
        if (Math.min(frameWidth, frameHeight) <= NARROW_STRIP_MIN_DIM) {
            return 1;
        }
        int largest = Math.max(frameWidth, frameHeight);
        if (largest <= maxDim) {
            return 1;
        }
        int scale = 1;
        while (Math.max(Math.max(1, frameWidth / scale), Math.max(1, frameHeight / scale)) > maxDim) {
            scale *= 2;
        }
        return scale;
    }

    /**
     * Downscales a single sprite frame using alpha-weighted box averaging so transparent
     * edges do not develop dark halos and neighboring animation frames never bleed.
     */
    public static int[] downscaleFrameRgba(
        int[] srcPixels,
        int srcStride,
        int srcOffsetX,
        int srcOffsetY,
        int frameW,
        int frameH,
        int newFrameW,
        int newFrameH
    ) {
        int[] out = new int[newFrameW * newFrameH];
        for (int dy = 0; dy < newFrameH; dy++) {
            int y0 = (dy * frameH) / newFrameH;
            int y1 = Math.min(frameH, Math.max(y0 + 1, ((dy + 1) * frameH) / newFrameH));
            for (int dx = 0; dx < newFrameW; dx++) {
                int x0 = (dx * frameW) / newFrameW;
                int x1 = Math.min(frameW, Math.max(x0 + 1, ((dx + 1) * frameW) / newFrameW));
                long aSum = 0;
                long rWeighted = 0;
                long gWeighted = 0;
                long bWeighted = 0;
                long rRaw = 0;
                long gRaw = 0;
                long bRaw = 0;
                int count = 0;
                for (int sy = y0; sy < y1; sy++) {
                    int rowBase = (srcOffsetY + sy) * srcStride + srcOffsetX;
                    for (int sx = x0; sx < x1; sx++) {
                        int p = srcPixels[rowBase + sx];
                        int a = (p >>> 24) & 0xFF;
                        int b = (p >>> 16) & 0xFF;
                        int g = (p >>> 8) & 0xFF;
                        int r = p & 0xFF;
                        aSum += a;
                        rWeighted += (long) r * a;
                        gWeighted += (long) g * a;
                        bWeighted += (long) b * a;
                        rRaw += r;
                        gRaw += g;
                        bRaw += b;
                        count++;
                    }
                }
                int outA = (int) ((aSum + count / 2) / count);
                int outR;
                int outG;
                int outB;
                if (aSum > 0) {
                    long half = aSum / 2;
                    outR = (int) ((rWeighted + half) / aSum);
                    outG = (int) ((gWeighted + half) / aSum);
                    outB = (int) ((bWeighted + half) / aSum);
                } else {
                    long half = count / 2;
                    outR = (int) ((rRaw + half) / count);
                    outG = (int) ((gRaw + half) / count);
                    outB = (int) ((bRaw + half) / count);
                }
                out[dy * newFrameW + dx] = (outA << 24) | (outB << 16) | (outG << 8) | outR;
            }
        }
        return out;
    }

    public static void main(String[] args) {
        // 1. 2048x2048 -> 128x128 (scale 16) and 256x256 -> 128x128 (scale 2)
        int s1 = computeScaleFactor(2048, 2048, 128);
        assert s1 == 16 : "expected scale 16, got " + s1;
        assert 2048 / s1 == 128;
        int s1b = computeScaleFactor(256, 256, 128);
        assert s1b == 2 : "expected scale 2, got " + s1b;
        assert 256 / s1b == 128;

        // 2. Non-POT 1542x822 -> 96x51 (scale 16)
        int s2 = computeScaleFactor(1542, 822, 128);
        assert s2 == 16 : "expected scale 16, got " + s2;
        assert 1542 / s2 == 96 && 822 / s2 == 51;

        // Narrow-strip guard: preserve skinny fluid/blade strips
        assert computeScaleFactor(32, 1024, 128) == 1 : "32x1024 strip must not be crushed";
        assert computeScaleFactor(16, 512, 128) == 1 : "16x512 strip must not be crushed";

        // Disabled / no-op cases
        assert computeScaleFactor(2048, 2048, 0) == 1;
        assert computeScaleFactor(128, 128, 128) == 1;

        // 3. Animated strip 512x1024 (2 frames: frame 0 solid red, frame 1 solid blue) -> zero bleed
        int fw = 512;
        int fh = 512;
        int red = 0xFF0000FF;  // ABGR: A=255, B=0, G=0, R=255
        int blue = 0xFFFF0000; // ABGR: A=255, B=255, G=0, R=0
        int[] strip = new int[fw * fh * 2];
        for (int i = 0; i < fw * fh; i++) {
            strip[i] = red;
            strip[fw * fh + i] = blue;
        }
        int s3 = computeScaleFactor(fw, fh, 256);
        assert s3 == 2;
        int[] f0 = downscaleFrameRgba(strip, fw, 0, 0, fw, fh, fw / s3, fh / s3);
        int[] f1 = downscaleFrameRgba(strip, fw, 0, fh, fw, fh, fw / s3, fh / s3);
        for (int p : f0) {
            assert p == red : "frame 0 bleed: " + Integer.toHexString(p);
        }
        for (int p : f1) {
            assert p == blue : "frame 1 bleed: " + Integer.toHexString(p);
        }

        // 4. Transparent edge halo test: 1 opaque white + 3 transparent black -> alpha ~64, pure white RGB
        int[] edge = new int[]{0xFFFFFFFF, 0x00000000, 0x00000000, 0x00000000};
        int[] edgeOut = downscaleFrameRgba(edge, 2, 0, 0, 2, 2, 1, 1);
        int ep = edgeOut[0];
        int ea = (ep >>> 24) & 0xFF;
        int eb = (ep >>> 16) & 0xFF;
        int eg = (ep >>> 8) & 0xFF;
        int er = ep & 0xFF;
        assert ea == 64 : "expected alpha 64, got " + ea;
        assert er == 255 && eg == 255 && eb == 255 : "expected pure white RGB, got " + er + "," + eg + "," + eb;

        System.out.println("BlockAtlasSpriteDownscaler self-check passed");
    }
}
