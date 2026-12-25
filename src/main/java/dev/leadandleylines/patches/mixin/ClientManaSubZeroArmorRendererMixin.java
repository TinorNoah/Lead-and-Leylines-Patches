package dev.leadandleylines.patches.mixin;

import io.redspace.ironslib.transmog.client.TransmogArmorRenderer;
import net.hazen.mana_sub_zero.Items.Armor.TerribleWarlockArmor.TerribleWarlockArmorItem;
import net.hazen.mana_sub_zero.Items.Armor.TerribleWarlockArmor.TerribleWarlockArmorModel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Pseudo
@Mixin(targets = "net.hazen.mana_sub_zero.Items.Armor.TerribleWarlockArmor.TerribleWarlockArmorItem", remap = false)
abstract class ClientManaSubZeroArmorRendererMixin {
    // Mana Sub Zero 1.0.1's renderer constructor uses TransmogArmorRenderer$CapeBone, which Iron's Lib 2.5.0 no
    // longer has. Build the same renderer through the current withCapeBone API so the broken class never loads.
    @Inject(
        method = "supplyRenderer()Lsoftware/bernie/geckolib/renderer/GeoArmorRenderer;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void leylines$useCurrentCapeApi(CallbackInfoReturnable<GeoArmorRenderer<?>> cir) {
        cir.setReturnValue(
            new TransmogArmorRenderer<TerribleWarlockArmorItem>(new TerribleWarlockArmorModel())
                .withCapeBone("cape", new Vec3(0.5, 0.5, 0.5))
        );
    }
}
