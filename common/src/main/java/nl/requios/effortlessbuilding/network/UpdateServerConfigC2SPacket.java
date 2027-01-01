package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Sent from client to server when an operator updates the server config.
 * Carries the full config as a JSON string.
 */
public record UpdateServerConfigC2SPacket(String json) implements ModPacket {

    public static final Type<UpdateServerConfigC2SPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "update_server_config"), UpdateServerConfigC2SPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(json, 32767);
    }

    private static UpdateServerConfigC2SPacket decode(FriendlyByteBuf buf) {
        return new UpdateServerConfigC2SPacket(buf.readUtf(32767));
    }

    @Override
    public Type<UpdateServerConfigC2SPacket> type() {
        return TYPE;
    }
}
