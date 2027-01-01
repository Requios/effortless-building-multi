package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Sent from client to server when the player changes their modifier list
 * (e.g. closing the Modifiers screen).
 *
 * <p>Payload is the full modifier list serialized as a JSON string.
 */
public record UpdateModifiersC2SPacket(String json) implements ModPacket {

    public static final Type<UpdateModifiersC2SPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "update_modifiers"), UpdateModifiersC2SPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(json);
    }

    private static UpdateModifiersC2SPacket decode(FriendlyByteBuf buf) {
        return new UpdateModifiersC2SPacket(buf.readUtf());
    }

    @Override
    public Type<UpdateModifiersC2SPacket> type() {
        return TYPE;
    }
}

