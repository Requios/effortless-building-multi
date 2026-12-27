package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildmode.ThreeClicksBuildMode;

import java.util.ArrayList;
import java.util.List;

public class DiagonalLine extends ThreeClicksBuildMode {

	/**
	 * Diagonal line from first to second, including both ends. Takes one step at a time along the longest axis, so
	 * consecutive blocks always touch, and there are no doubled corners.
	 */
	public static List<BlockPos> getDiagonalLineBlocks(int x1, int y1, int z1, int x2, int y2, int z2) {
		int steps = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1)));

		List<BlockPos> list = new ArrayList<>(steps + 1);
		for (int i = 0; i <= steps; i++)
			list.add(new BlockPos(interpolate(x1, x2, i, steps), interpolate(y1, y2, i, steps), interpolate(z1, z2, i, steps)));
		return list;
	}

	/** Rounded to the nearest block. Whole numbers only, so it is just as precise far away from spawn. */
	private static int interpolate(int from, int to, int step, int steps) {
		if (steps == 0) return from;
		int offset = (2 * step * Math.abs(to - from) + steps) / (2 * steps);
		return to >= from ? from + offset : from - offset;
	}

	@Override
	protected BlockPos findSecondPos(Player player, BlockPos firstPos, boolean skipRaytrace) {
		return Floor.findFloor(player, firstPos, skipRaytrace);
	}

	@Override
	protected BlockPos findThirdPos(Player player, BlockPos firstPos, BlockPos secondPos, boolean skipRaytrace) {
		return findHeight(player, secondPos, skipRaytrace);
	}

	@Override
	protected List<BlockPos> getIntermediateBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		//Add diagonal line from first to second
		return getDiagonalLineBlocks(x1, y1, z1, x2, y2, z2);
	}

	@Override
	protected List<BlockPos> getFinalBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		//Add diagonal line from first to third
		return getDiagonalLineBlocks(x1, y1, z1, x3, y3, z3);
	}
}
