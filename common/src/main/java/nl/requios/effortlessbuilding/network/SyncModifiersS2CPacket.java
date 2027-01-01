package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/**
 * Sent from server to client to synchronise a player's modifier list.
 * Dispatched on login and after the server processes an {@link UpdateModifiersC2SPacket}.
 *
 * <p>Payload is the full modifier list serialized as a JSON string.
 */
public record SyncModifiersS2CPacket(String json) implements ModPacket {

    public static final Type<SyncModifiersS2CPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "sync_modifiers"), SyncModifiersS2CPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(json);
    }

    private static SyncModifiersS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncModifiersS2CPacket(buf.readUtf());
    }

    @Override
    public Type<SyncModifiersS2CPacket> type() {
        return TYPE;
    }
}

