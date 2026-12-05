package dev.betterelytra.map.network;

import dev.betterelytra.BetterElytraFlight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TerrainTilePayload(String image, int offset, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<TerrainTilePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(BetterElytraFlight.MOD_ID, "terrain_tile"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TerrainTilePayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, TerrainTilePayload::image,
                    ByteBufCodecs.VAR_INT, TerrainTilePayload::offset,
                    ByteBufCodecs.VAR_INT, TerrainTilePayload::total,
                    ByteBufCodecs.BYTE_ARRAY, TerrainTilePayload::data,
                    TerrainTilePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
