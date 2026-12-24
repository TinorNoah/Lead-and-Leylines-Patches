package dev.leadandleylines.patches.mixin;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "net.mcreator.armageddonmod.procedures.BloodyToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.BloodyToolsDealingDamagePreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.CALToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.CALToolsDealingDamagesPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.DiamondToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.DiamondToolsDealingDamagesPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.ElveniteToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.ElveniteToolsDealingDamagesPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.EmeraldToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.EmeraldToolsDealingDamagesPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.EnchantedToolDealingDamageProcedure",
    "net.mcreator.armageddonmod.procedures.EnchantedToolsBreakingBlocksProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.HelioniteToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.HelioniteToolsDealingDamagePreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.PreventGoldToolPickaxeDestroyingBlockProcedure",
    "net.mcreator.armageddonmod.procedures.PreventGoldenToolsDealingDamgeProcedure",
    "net.mcreator.armageddonmod.procedures.PreventIronPickaxeDestroyingBlockProcedure",
    "net.mcreator.armageddonmod.procedures.PreventIronToolDealDamageProcedure",
    "net.mcreator.armageddonmod.procedures.PreventNetheriteToolDestroyingBlockProcedure",
    "net.mcreator.armageddonmod.procedures.PreventNetheriteToolsDealingDamagesProcedure",
    "net.mcreator.armageddonmod.procedures.ShadowToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.ShadowToolsDealingDamagePreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.VoideriteToolsBreakingBlocksPreventionProcedureProcedure",
    "net.mcreator.armageddonmod.procedures.VoideriteToolsDealingDamagesPreventionProcedureProcedure"
}, remap = false)
abstract class ArmageddonMachineToolLockMixin {
    // Armageddon unlocks each tool tier with a boss advancement, which fake players never earn, so a
    // machine's tools stay useless forever. The ore locks are separate classes and still apply.
    @Inject(
        method = "execute(Lnet/neoforged/bus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void leylines$machinesMayUseTools(Event event, Entity entity, CallbackInfo ci) {
        if (entity instanceof FakePlayer) ci.cancel();
    }
}
