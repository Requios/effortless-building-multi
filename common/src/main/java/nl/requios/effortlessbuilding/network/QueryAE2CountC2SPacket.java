package nl.requios.effortlessbuilding.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import nl.requios.effortlessbuilding.Constants;

/**
 * C2S packet: client asks the server how many of {@code item} are available
 * on the player's AE2 ME network. The server replies with {@link SyncAE2CountS2CPacket}.
 */
public record QueryAE2CountC2SPacket(Item item) implements ModPacket {

    public static final Type<QueryAE2CountC2SPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "query_ae2_count"), QueryAE2CountC2SPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item));
    }

    private static QueryAE2CountC2SPacket decode(FriendlyByteBuf buf) {
        return new QueryAE2CountC2SPacket(BuiltInRegistries.ITEM.get(buf.readResourceLocation()));
    }

    @Override
    public Type<QueryAE2CountC2SPacket> type() {
        return TYPE;
    }
}
