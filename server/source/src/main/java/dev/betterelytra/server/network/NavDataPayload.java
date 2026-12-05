package dev.betterelytra.server.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record NavDataPayload(String json) implements CustomPacketPayload {
    public static final String CHANNEL_NAMESPACE = "elytra_flight_simulator";
    public static final Type<NavDataPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CHANNEL_NAMESPACE, "navdata"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NavDataPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, NavDataPayload::json, NavDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
