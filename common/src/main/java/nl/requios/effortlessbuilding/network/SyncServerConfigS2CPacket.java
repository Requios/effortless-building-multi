package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Sent from server to client to synchronise the server config.
 * Carries the full config as a JSON string.
 */
public record SyncServerConfigS2CPacket(String json) implements ModPacket {

    public static final Type<SyncServerConfigS2CPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "sync_server_config"), SyncServerConfigS2CPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(json, 32767);
    }

    private static SyncServerConfigS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncServerConfigS2CPacket(buf.readUtf(32767));
    }

    @Override
    public Type<SyncServerConfigS2CPacket> type() {
        return TYPE;
    }
}
