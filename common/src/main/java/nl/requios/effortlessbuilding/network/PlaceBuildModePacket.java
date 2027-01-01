package nl.requios.effortlessbuilding.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildSettings;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import org.jetbrains.annotations.Nullable;

/**
 * Sent from client to server when the player completes a build-mode placement.
 * The server uses the supplied positions to recalculate block coordinates and place them.
 *
 * <p>Position semantics:
 * <ul>
 *   <li>{@link #firstPos} — first click position (always present)</li>
 *   <li>{@link #secondPos} — second click position (always present for non-disabled modes)</li>
 *   <li>{@link #thirdPos} — third click position; null for two-click modes</li>
 * </ul>
 *
 * <p>Hit semantics (from the first click):
 * <ul>
 *   <li>{@link #hitFace} — the face of the block that was clicked; drives log axis, slab half, etc.</li>
 *   <li>{@link #hitLocation} — exact world hit point; Y fraction within the block drives slab top/bottom.</li>
 * </ul>
 *
 * <p>{@link #randomizerSeed} makes the randomizer tool pick the same blocks as in the preview.
 */
public record PlaceBuildModePacket(
        BuildModeEnum buildMode,
        BlockPos firstPos,
        BlockPos secondPos,
        @Nullable BlockPos thirdPos,
        Direction hitFace,
        Vec3 hitLocation,
        ModeOptions.ActionEnum fill,
        ModeOptions.ActionEnum cubeFill,
        ModeOptions.ActionEnum raisedEdge,
        ModeOptions.ActionEnum circleStart,
        ModeOptions.ActionEnum orientation,
        BuildSettings.ReplaceMode replaceMode,
        boolean protectTileEntities,
        long randomizerSeed
) implements ModPacket {

    public static final Type<PlaceBuildModePacket> TYPE =
            new Type<>(new ResourceLocation(Constants.MOD_ID, "place_build_mode"), PlaceBuildModePacket::decode);

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(buildMode.ordinal());
        buf.writeLong(firstPos.asLong());
        buf.writeLong(secondPos.asLong());
        buf.writeBoolean(thirdPos != null);
        if (thirdPos != null) buf.writeLong(thirdPos.asLong());
        buf.writeVarInt(hitFace.ordinal());
        buf.writeDouble(hitLocation.x);
        buf.writeDouble(hitLocation.y);
        buf.writeDouble(hitLocation.z);
        buf.writeVarInt(fill.ordinal());
        buf.writeVarInt(cubeFill.ordinal());
        buf.writeVarInt(raisedEdge.ordinal());
        buf.writeVarInt(circleStart.ordinal());
        buf.writeVarInt(orientation.ordinal());
        buf.writeVarInt(replaceMode.ordinal());
        buf.writeBoolean(protectTileEntities);
        buf.writeLong(randomizerSeed);
    }

    private static PlaceBuildModePacket decode(FriendlyByteBuf buf) {
        BuildModeEnum buildMode = BuildModeEnum.values()[buf.readVarInt()];
        BlockPos firstPos = BlockPos.of(buf.readLong());
        BlockPos secondPos = BlockPos.of(buf.readLong());
        BlockPos thirdPos = buf.readBoolean() ? BlockPos.of(buf.readLong()) : null;
        Direction hitFace = Direction.values()[buf.readVarInt()];
        Vec3 hitLocation = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        ModeOptions.ActionEnum fill = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum cubeFill = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum raisedEdge = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum circleStart = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        ModeOptions.ActionEnum orientation = ModeOptions.ActionEnum.values()[buf.readVarInt()];
        BuildSettings.ReplaceMode replaceMode = BuildSettings.ReplaceMode.values()[buf.readVarInt()];
        boolean protectTileEntities = buf.readBoolean();
        long randomizerSeed = buf.readLong();
        return new PlaceBuildModePacket(buildMode, firstPos, secondPos, thirdPos,
                hitFace, hitLocation, fill, cubeFill, raisedEdge, circleStart, orientation,
                replaceMode, protectTileEntities, randomizerSeed);
    }

    @Override
    public Type<PlaceBuildModePacket> type() {
        return TYPE;
    }
}
