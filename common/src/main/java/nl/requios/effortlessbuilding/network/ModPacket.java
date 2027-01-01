package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * A packet of this mod. Minecraft 1.20.1 has no shared payload type of its own,
 * so the loader modules send and receive packets through this one.
 */
public interface ModPacket {

    Type<?> type();

    void write(FriendlyByteBuf buf);

    /** The channel of a packet, and how to read it back. */
    record Type<T extends ModPacket>(ResourceLocation id, Function<FriendlyByteBuf, T> decoder) {}
}
