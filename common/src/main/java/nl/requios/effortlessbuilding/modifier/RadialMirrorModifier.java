package nl.requios.effortlessbuilding.modifier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Rotation;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipeline;
import nl.requios.effortlessbuilding.config.ServerConfig;
import nl.requios.effortlessbuilding.utilities.BlockEntry;
import nl.requios.effortlessbuilding.utilities.BlockSet;

import java.util.ArrayList;
import java.util.List;

/**
 * Rotational (radial) symmetry around a vertical (Y) axis.
 *
 * <p>Origins are doubles to support half-block offsets (e.g. 0.5 places the
 * axis on a block edge).
 *
 * <p>Blocks (both original and rotated copies) that fall outside {@code size/2}
 * from the origin (XZ distance) are removed.
 */
public class RadialMirrorModifier extends AbstractModifier {

    public double originX, originY = 64, originZ;
    public int slices = 4;
    public boolean mirrorSlices = false;
    /** Diameter of the working area (blocks). Half of this is the effective radius. */
    public int size = 40;

    @Override
    public Component getDisplayName() {
        return Component.translatable("effortlessbuilding.modifier.radial_mirror");
    }


    @Override
    public void processBlocks(BlockSet blocks, Player player, BuildPipeline.BuildState action) {
        if (slices <= 1) return;
        int effectiveSize = Math.min(size, ServerConfig.INSTANCE.getMaxMirrorSize(player));
        List<BlockPos> snapshot = new ArrayList<>(blocks.keySet());

        for (int i = 1; i < slices; i++) {
            double angle = (2 * Math.PI * i) / slices;
            addRotated(blocks, snapshot, angle, false, effectiveSize);
        }

        if (mirrorSlices) {
            for (int i = 0; i < slices; i++) {
                double angle = (2 * Math.PI * i) / slices;
                addRotated(blocks, snapshot, angle, true, effectiveSize);
            }
        }
    }

    private void addRotated(BlockSet blocks, List<BlockPos> snapshot, double angle, boolean doMirrorZ, int effectiveSize) {
        double halfSize = effectiveSize / 2.0;
        double rSq = halfSize * halfSize;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Rotation sliceRotation = angleToRotation(angle);
        for (BlockPos pos : snapshot) {
            double dx = pos.getX() + 0.5 - originX;
            double dz = pos.getZ() + 0.5 - originZ;
            if (doMirrorZ) dz = -dz;
            double rx = originX + dx * cos - dz * sin - 0.5;
            double rz = originZ + dx * sin + dz * cos - 0.5;
            // Round to the nearest block. Flooring would turn 9.9999999 (cos/sin rounding noise on an
            // exact quarter turn) into 9 and shift the whole slice by one block. The bias keeps that same
            // noise from deciding which way an exact tie (an axis on a block edge in one direction) goes.
            BlockPos rotated = BlockPos.containing(rx + 0.5 + 1e-6, pos.getY(), rz + 0.5 + 1e-6);
            if (rotated.equals(pos)) continue;

            // Skip rotated copy if it falls outside the radius (XZ distance).
            double rdx = rotated.getX() + 0.5 - originX;
            double rdz = rotated.getZ() + 0.5 - originZ;
            if (rdx * rdx + rdz * rdz > rSq) continue;

            BlockEntry entry = new BlockEntry(rotated);
            BlockEntry original = blocks.get(pos);
            if (original != null) {
                entry.copyRotationSettingsFrom(original);
                entry.rotation = composeRotations(entry.rotation, sliceRotation);
                if (doMirrorZ) entry.mirrorZ = !entry.mirrorZ;
            }
            blocks.add(entry);
        }
    }

    private static Rotation angleToRotation(double angle) {
        double normalized = ((angle % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        int quarter = (int) Math.round(normalized / (Math.PI / 2)) % 4;
        return Rotation.values()[quarter];
    }

    private static Rotation composeRotations(Rotation first, Rotation second) {
        return Rotation.values()[(first.ordinal() + second.ordinal()) % 4];
    }
}
