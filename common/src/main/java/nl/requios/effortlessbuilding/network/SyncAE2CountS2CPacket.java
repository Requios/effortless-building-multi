package nl.requios.effortlessbuilding.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import nl.requios.effortlessbuilding.Constants;

/**
 * S2C packet: server responds with how many of {@code item} the player has
 * on their AE2 ME network. Received by {@link nl.requios.effortlessbuilding.utilities.ItemUsageTracker}.
 */
public record SyncAE2CountS2CPacket(Item item, int count) implements ModPacket {

    public static final Type<SyncAE2CountS2CPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "sync_ae2_count"), SyncAE2CountS2CPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item));
        buf.writeVarInt(count);
    }

    private static SyncAE2CountS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncAE2CountS2CPacket(BuiltInRegistries.ITEM.get(buf.readResourceLocation()), buf.readVarInt());
    }

    @Override
    public Type<SyncAE2CountS2CPacket> type() {
        return TYPE;
    }
}
