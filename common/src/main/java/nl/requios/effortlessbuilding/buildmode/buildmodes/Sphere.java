package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.buildmode.ThreeClicksBuildMode;

import java.util.ArrayList;
import java.util.List;

public class Sphere extends ThreeClicksBuildMode {

	public static List<BlockPos> getSphereBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		//Adjust for CIRCLE_START
		if (ModeOptions.getCircleStart() != ModeOptions.ActionEnum.CIRCLE_START_CORNER) {
			x1 -= x2 - x1;
			y1 -= y3 - y1;
			z1 -= z2 - z1;
		}

		boolean hollow = ModeOptions.getFill() != ModeOptions.ActionEnum.FULL;
		int stepX = x1 < x2 ? 1 : -1;
		int stepY = y1 < y3 ? 1 : -1;
		int stepZ = z1 < z2 ? 1 : -1;
		RoundAxis axisX = new RoundAxis(Math.abs(x2 - x1) + 1);
		RoundAxis axisY = new RoundAxis(Math.abs(y3 - y1) + 1);
		RoundAxis axisZ = new RoundAxis(Math.abs(z2 - z1) + 1);

		List<BlockPos> list = new ArrayList<>();
		for (int i = 0; i <= Math.abs(x2 - x1); i++) {
			for (int k = 0; k <= Math.abs(z2 - z1); k++) {
				double distanceXZ = axisX.distance(i) + axisZ.distance(k);
				for (int j = 0; j <= Math.abs(y3 - y1); j++) {
					if (!RoundAxis.isInside(distanceXZ, axisY.distance(j))) continue;

					// Hollow keeps every block with a neighbour outside. One layer high it is a hollow circle.
					if (hollow && (y1 == y3 || RoundAxis.isInside(distanceXZ, axisY.outerDistance(j)))
							&& RoundAxis.isInside(axisX.outerDistance(i) + axisZ.distance(k), axisY.distance(j))
							&& RoundAxis.isInside(axisX.distance(i) + axisZ.outerDistance(k), axisY.distance(j))) continue;

					list.add(new BlockPos(x1 + i * stepX, y1 + j * stepY, z1 + k * stepZ));
				}
			}
		}
		return list;
	}

	@Override
	public BlockPos findSecondPos(Player player, BlockPos firstPos, boolean skipRaytrace) {
		return Floor.findFloor(player, firstPos, skipRaytrace);
	}

	@Override
	public BlockPos findThirdPos(Player player, BlockPos firstPos, BlockPos secondPos, boolean skipRaytrace) {
		return findHeight(player, secondPos, skipRaytrace);
	}

	@Override
	public List<BlockPos> getIntermediateBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		return Circle.getCircleBlocks(player, x1, y1, z1, x2, y2, z2);
	}

	@Override
	public List<BlockPos> getFinalBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		return getSphereBlocks(player, x1, y1, z1, x2, y2, z2, x3, y3, z3);
	}
}