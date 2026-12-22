package dev.leadandleylines.patches.appliedsticks;

import appeng.api.ids.AEComponents;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import mrbysco.constructionstick.items.stick.ItemStick;
import mrbysco.constructionstick.stick.StickJob;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class AppliedSticksServerEvents {
    private static final Map<UUID, Set<BlockPos>> LAST_SENT_POSITIONS = new HashMap<>();

    private AppliedSticksServerEvents() {}

    static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack heldItem = player.getMainHandItem();
        if (heldItem.isEmpty()
            || !heldItem.is(AppliedSticksAE2.CONSTRUCTION_STICKS)
            || !heldItem.has(AEComponents.WIRELESS_LINK_TARGET)) {
            clearIfSent(serverPlayer);
            return;
        }
        HitResult result = player.pick(player.blockInteractionRange(), 0.0F, false);
        if (!(result instanceof BlockHitResult hitResult)) {
            clearIfSent(serverPlayer);
            return;
        }
        StickJob job = ItemStick.getStickJob(player, level, hitResult, heldItem);
        Set<BlockPos> currentPositions = job.getBlockPositions();
        UUID playerId = serverPlayer.getUUID();
        if (!Objects.equals(LAST_SENT_POSITIONS.get(playerId), currentPositions)) {
            LAST_SENT_POSITIONS.put(playerId, currentPositions);
            PacketDistributor.sendToPlayer(serverPlayer, new StickJobPacket(currentPositions));
        }
    }

    static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SENT_POSITIONS.remove(event.getEntity().getUUID());
    }

    static void onServerStopping(ServerStoppingEvent event) {
        LAST_SENT_POSITIONS.clear();
    }

    private static void clearIfSent(ServerPlayer player) {
        if (LAST_SENT_POSITIONS.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayer(player, new StickJobPacket(Set.of()));
        }
    }
}
