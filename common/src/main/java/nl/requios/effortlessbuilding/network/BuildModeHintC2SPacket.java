package nl.requios.effortlessbuilding.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;

/** Empty C2S packet sent after selecting a non-disabled build mode. */
public record BuildModeHintC2SPacket() implements ModPacket {
    public static final Type<BuildModeHintC2SPacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "build_mode_hint"), BuildModeHintC2SPacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        // nothing to write
    }

    private static BuildModeHintC2SPacket decode(FriendlyByteBuf buf) {
        return new BuildModeHintC2SPacket();
    }

    @Override
    public Type<BuildModeHintC2SPacket> type() {
        return TYPE;
    }
}
