package dev.leadandleylines.patches.appliedsticks;

import dev.leadandleylines.patches.LeylinesPatches;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadHandler;

public record StickJobPacket(Set<BlockPos> positions) implements CustomPacketPayload {
    public static final Type<StickJobPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(LeylinesPatches.MOD_ID, "applied_sticks_job_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StickJobPacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)),
        StickJobPacket::positions,
        StickJobPacket::new
    );

    public static final IPayloadHandler<StickJobPacket> HANDLER =
        (packet, context) -> context.enqueueWork(() -> AppliedSticksClientState.setPositions(packet.positions()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
