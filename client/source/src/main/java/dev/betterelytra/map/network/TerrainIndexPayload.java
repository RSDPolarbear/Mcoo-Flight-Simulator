package dev.betterelytra.map.network;

import dev.betterelytra.BetterElytraFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TerrainIndexPayload(String json) implements CustomPacketPayload {
    public static final Type<TerrainIndexPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(BetterElytraFlight.MOD_ID, "terrain_index"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TerrainIndexPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TerrainIndexPayload::json, TerrainIndexPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
