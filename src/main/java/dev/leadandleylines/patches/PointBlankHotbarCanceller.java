package dev.leadandleylines.patches;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.util.List;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;

/**
 * Cancels Point Blank's hotbar {@code @Redirect} when OmniSequence: Transfinite is loaded so
 * {@code ClientPointBlankHotbarCompatMixin} can chain Point Blank's guard inside OmniSequence's handler.
 */
public final class PointBlankHotbarCanceller implements MixinCanceller {
    private static final String POINT_BLANK_HOTBAR_MIXIN =
        "com.vicmatskiv.pointblank.mixin.MinecraftHotbarSelectionMixin";
    private static final String POINT_BLANK_MOD_ID = "pointblank";
    private static final String POINT_BLANK_VERSION = "2.2.0";
    private static final String OMNISEQUENCE_MOD_ID = "molecularmanipulator";
    private static final String OMNISEQUENCE_VERSION = "21.3.0.8";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return mixinClassName.equals(POINT_BLANK_HOTBAR_MIXIN) && shouldBridge();
    }

    public static boolean shouldBridge() {
        return hasExactVersion(POINT_BLANK_MOD_ID, POINT_BLANK_VERSION)
            && hasExactVersion(OMNISEQUENCE_MOD_ID, OMNISEQUENCE_VERSION);
    }

    private static boolean hasExactVersion(String modId, String expectedVersion) {
        ModFileInfo file = LoadingModList.get().getModFileById(modId);
        return file != null && file.getMods().stream()
            .anyMatch(mod -> mod.getModId().equals(modId) && mod.getVersion().toString().equals(expectedVersion));
    }
}
