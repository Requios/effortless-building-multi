package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.buildmode.TwoClicksBuildMode;

import java.util.ArrayList;
import java.util.List;

public class Circle extends TwoClicksBuildMode {

	/** A circle lying flat, or standing upright like a wall, depending on the ORIENTATION option. */
	public static List<BlockPos> getOrientedCircleBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		if (!isVertical()) return getCircleBlocks(player, x1, y1, z1, x2, y2, z2);

		// Calculate it lying flat, then tip it over.
		List<BlockPos> list = new ArrayList<>();
		if (getNormalAxis(x1, x2) == Direction.Axis.X) {
			for (BlockPos pos : getCircleBlocks(player, y1, x1, z1, y2, x2, z2))
				list.add(new BlockPos(pos.getY(), pos.getX(), pos.getZ()));
		} else {
			for (BlockPos pos : getCircleBlocks(player, x1, z1, y1, x2, z2, y2))
				list.add(new BlockPos(pos.getX(), pos.getZ(), pos.getY()));
		}
		return list;
	}

	public static boolean isVertical() {
		return ModeOptions.getOrientation() == ModeOptions.ActionEnum.VERTICAL;
	}

	/** The horizontal axis an upright circle faces, chosen the same way as for walls. */
	public static Direction.Axis getNormalAxis(int x1, int x2) {
		return x1 == x2 ? Direction.Axis.X : Direction.Axis.Z;
	}

	public static List<BlockPos> getCircleBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		//Adjust for CIRCLE_START
		if (ModeOptions.getCircleStart() != ModeOptions.ActionEnum.CIRCLE_START_CORNER) {
			x1 -= x2 - x1;
			z1 -= z2 - z1;
		}

		boolean hollow = ModeOptions.getFill() != ModeOptions.ActionEnum.FULL;
		int stepX = x1 < x2 ? 1 : -1;
		int stepZ = z1 < z2 ? 1 : -1;
		RoundAxis axisX = new RoundAxis(Math.abs(x2 - x1) + 1);
		RoundAxis axisZ = new RoundAxis(Math.abs(z2 - z1) + 1);

		List<BlockPos> list = new ArrayList<>();
		for (int i = 0; i <= Math.abs(x2 - x1); i++) {
			for (int k = 0; k <= Math.abs(z2 - z1); k++) {
				if (!RoundAxis.isInside(axisX.distance(i), axisZ.distance(k))) continue;
				if (hollow && !RoundAxis.isEdge(axisX, i, axisZ, k)) continue;
				list.add(new BlockPos(x1 + i * stepX, y1, z1 + k * stepZ));
			}
		}
		return list;
	}

	@Override
	protected BlockPos findSecondPos(Player player, BlockPos firstPos, boolean skipRaytrace) {
		return isVertical() ? Wall.findWall(player, firstPos, skipRaytrace) : Floor.findFloor(player, firstPos, skipRaytrace);
	}

	@Override
	protected List<BlockPos> getAllBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		return getOrientedCircleBlocks(player, x1, y1, z1, x2, y2, z2);
	}
}
