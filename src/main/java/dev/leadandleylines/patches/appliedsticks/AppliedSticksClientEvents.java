package dev.leadandleylines.patches.appliedsticks;

import appeng.api.ids.AEComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Set;
import mrbysco.constructionstick.basics.StickUtil;
import mrbysco.constructionstick.client.KeybindHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

final class AppliedSticksClientEvents {
    private AppliedSticksClientEvents() {}

    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!Screen.hasShiftDown() || !stack.is(AppliedSticksAE2.CONSTRUCTION_STICKS)) {
            return;
        }
        List<Component> lines = event.getToolTip();
        int upgradesIndex = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getString().toLowerCase().contains("upgrade")) {
                upgradesIndex = i;
                break;
            }
        }
        while (upgradesIndex > 0 && lines.get(upgradesIndex - 1).getString().trim().isEmpty()) {
            upgradesIndex--;
        }

        GlobalPos globalPos = stack.get(AEComponents.WIRELESS_LINK_TARGET);
        if (globalPos == null) {
            lines.add(upgradesIndex, Component.translatable("tooltip.appliedsticks.unlinked").withStyle(ChatFormatting.AQUA));
        } else {
            BlockPos pos = globalPos.pos();
            String dim = globalPos.dimension().location().toString();
            lines.add(upgradesIndex++, Component.translatable("tooltip.appliedsticks.linked").withStyle(ChatFormatting.AQUA));
            lines.add(upgradesIndex++, Component.literal(dim).withStyle(ChatFormatting.GREEN));
            lines.add(upgradesIndex, Component.literal(" [" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]").withStyle(ChatFormatting.GREEN));
        }
    }

    static void onRenderBlockHighlight(RenderHighlightEvent.Block event) {
        if (event.getTarget().getType() != HitResult.Type.BLOCK
            || !(event.getCamera().getEntity() instanceof Player player)
            || KeybindHandler.KEY_SHOW_PREVIOUS.isDown()) {
            return;
        }
        ItemStack stick = StickUtil.holdingStick(player);
        if (stick == null || !stick.has(AEComponents.WIRELESS_LINK_TARGET)) {
            return;
        }
        Set<BlockPos> blocks = AppliedSticksClientState.getPositions();
        if (blocks.isEmpty()) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        VertexConsumer lineBuilder = buffer.getBuffer(RenderType.LINES);
        Camera camera = event.getCamera();
        double camX = camera.getPosition().x();
        double camY = camera.getPosition().y();
        double camZ = camera.getPosition().z();
        for (BlockPos block : blocks) {
            AABB aabb = new AABB(block).move(-camX, -camY, -camZ);
            LevelRenderer.renderLineBox(poseStack, lineBuilder, aabb, 0.0F, 0.0F, 1.0F, 0.4F);
        }
        event.setCanceled(true);
    }

    static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AppliedSticksClientState.clear();
    }
}
