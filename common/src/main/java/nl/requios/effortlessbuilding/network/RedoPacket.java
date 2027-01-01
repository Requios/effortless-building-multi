package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Empty C2S packet requesting the server to redo the player's last undone operation.
 */
public record RedoPacket() implements ModPacket {

    public static final Type<RedoPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "redo"), RedoPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        // nothing to write
    }

    private static RedoPacket decode(FriendlyByteBuf buf) {
        return new RedoPacket();
    }

    @Override
    public Type<RedoPacket> type() {
        return TYPE;
    }
}

