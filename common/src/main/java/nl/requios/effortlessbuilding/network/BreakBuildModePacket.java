package nl.requios.effortlessbuilding.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import org.jetbrains.annotations.Nullable;

/**
 * Sent from client to server when the player completes a build-mode break sequence.
 * The server uses the supplied positions to recalculate block coordinates and break them.
 */
public record BreakBuildModePacket(
        BuildModeEnum buildMode,
        BlockPos firstPos,
        BlockPos secondPos,
        @Nullable BlockPos thirdPos,
        ModeOptions.ActionEnum fill,
        ModeOptions.ActionEnum cubeFill,
        ModeOptions.ActionEnum raisedEdge,
        ModeOptions.ActionEnum circleStart,
        ModeOptions.ActionEnum orientation,
        boolean protectTileEntities
) implements ModPacket {

    public static final Type<BreakBuildModePacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "break_build_mode"), BreakBuildModePacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(buildMode.ordinal());
        buf.writeLong(firstPos.asLong());
        buf.writeLong(secondPos.asLong());
        buf.writeBoolean(thirdPos != null);
        if (thirdPos != null) buf.writeLong(thirdPos.asLong());
        buf.writeVarInt(fill.ordinal());
        buf.writeVarInt(cubeFill.ordinal());
        buf.writeVarInt(raisedEdge.ordinal());
        buf.writeVarInt(circleStart.ordinal());
        buf.writeVarInt(orientation.ordinal());
        buf.writeBoolean(protectTileEntities);
    }

    private static BreakBuildModePacket decode(FriendlyByteBuf buf) {
        BuildModeEnum buildMode = BuildModeEnum.values()[buf.readVarInt()];
        BlockPos firstPos = BlockPos.of(buf.readLong());
        BlockPos secondPos = BlockPos.of(buf.readLong());
        BlockPos thirdPos = buf.readBoolean() ? BlockPos.of(buf.readLong()) : null;
        ModeOptions.ActionEnum fill = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum cubeFill = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum raisedEdge = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum circleStart = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum orientation = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        boolean protectTileEntities = buf.readBoolean();
        return new BreakBuildModePacket(buildMode, firstPos, secondPos, thirdPos, fill, cubeFill, raisedEdge, circleStart, orientation, protectTileEntities);
    }

    @Override
    public Type<BreakBuildModePacket> type() {
        return TYPE;
    }
}
