package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Empty C2S packet requesting the server to undo the player's last operation.
 */
public record UndoPacket() implements ModPacket {

    public static final Type<UndoPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "undo"), UndoPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        // nothing to write
    }

    private static UndoPacket decode(FriendlyByteBuf buf) {
        return new UndoPacket();
    }

    @Override
    public Type<UndoPacket> type() {
        return TYPE;
    }
}

