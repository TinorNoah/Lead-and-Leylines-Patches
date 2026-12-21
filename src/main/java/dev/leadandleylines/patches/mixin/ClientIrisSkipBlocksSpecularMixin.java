package dev.leadandleylines.patches.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pbr.loader.AtlasPBRLoader", remap = false)
abstract class ClientIrisSkipBlocksSpecularMixin {
    @Unique
    private static final Logger LEYLINES$LOGGER = LoggerFactory.getLogger("leylines_patches");

    @Unique
    private static final boolean LEYLINES$SKIP_BLOCKS_SPECULAR =
        Boolean.parseBoolean(System.getProperty("leylines.skipBlocksSpecularAtlas", "true"));

    @Unique
    private static final AtomicBoolean LEYLINES$LOGGED_SKIP = new AtomicBoolean(false);

    // Only 220 sprites across 4 mods ship _s.png specular maps, which forces Iris to allocate an
    // entire second 16384x8192 blocks PBR atlas (~682 MiB VRAM/unified RAM) whenever shaders are on.
    // Set -Dleylines.skipBlocksSpecularAtlas=false to restore specular maps.
    @WrapOperation(
        method = "load(Lnet/minecraft/client/renderer/texture/TextureAtlas;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/irisshaders/iris/pbr/loader/PBRTextureLoader$PBRTextureConsumer;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/irisshaders/iris/pbr/loader/AtlasPBRLoader;createPBRSprite(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/client/renderer/texture/TextureAtlas;IIILnet/irisshaders/iris/pbr/texture/PBRType;)Lnet/irisshaders/iris/pbr/loader/AtlasPBRLoader$PBRTextureAtlasSprite;"
        ),
        remap = false
    )
    private @Coerce Object leylines$skipBlocksSpecularSprite(
        @Coerce Object self,
        TextureAtlasSprite sprite,
        ResourceManager resourceManager,
        TextureAtlas atlas,
        int atlasWidth,
        int atlasHeight,
        int mipLevel,
        @Coerce Object pbrType,
        Operation<Object> original
    ) {
        if (LEYLINES$SKIP_BLOCKS_SPECULAR
            && pbrType instanceof Enum<?> type
            && "SPECULAR".equals(type.name())
            && TextureAtlas.LOCATION_BLOCKS.equals(atlas.location())) {
            if (LEYLINES$LOGGED_SKIP.compareAndSet(false, true)) {
                LEYLINES$LOGGER.info(
                    "[leylines_patches] skipping blocks.png-atlas specular PBR atlas (~682 MiB VRAM savings with shaders; override with -Dleylines.skipBlocksSpecularAtlas=false)"
                );
            }
            return null;
        }
        return original.call(self, sprite, resourceManager, atlas, atlasWidth, atlasHeight, mipLevel, pbrType);
    }
}
