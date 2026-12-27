package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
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
		List<BlockPos> list = new ArrayList<>();

		float centerX = x1;
		float centerZ = z1;

		//Adjust for CIRCLE_START
		if (ModeOptions.getCircleStart() == ModeOptions.ActionEnum.CIRCLE_START_CORNER) {
			centerX = x1 + (x2 - x1) / 2f;
			centerZ = z1 + (z2 - z1) / 2f;
		} else {
			x1 = (int) (centerX - (x2 - centerX));
			z1 = (int) (centerZ - (z2 - centerZ));
		}

		float radiusX = Mth.abs(x2 - centerX);
		float radiusZ = Mth.abs(z2 - centerZ);

		if (radiusX == 0 || radiusZ == 0) // One block wide: a straight line
			Floor.addFloorBlocks(list, x1, x2, y1, z1, z2);
		else if (ModeOptions.getFill() == ModeOptions.ActionEnum.FULL)
			addCircleBlocks(list, x1, y1, z1, x2, y2, z2, centerX, centerZ, radiusX, radiusZ);
		else
			addHollowCircleBlocks(list, x1, y1, z1, x2, y2, z2, centerX, centerZ, radiusX, radiusZ);

		return list;
	}

	public static void addCircleBlocks(List<BlockPos> list, int x1, int y1, int z1, int x2, int y2, int z2, float centerX, float centerZ, float radiusX, float radiusZ) {

		for (int l = x1; x1 < x2 ? l <= x2 : l >= x2; l += x1 < x2 ? 1 : -1) {

			for (int n = z1; z1 < z2 ? n <= z2 : n >= z2; n += z1 < z2 ? 1 : -1) {

				float distance = distance(l, n, centerX, centerZ);
				float radius = calculateEllipseRadius(centerX, centerZ, radiusX, radiusZ, l, n);
				if (distance < radius + 0.4f)
					list.add(new BlockPos(l, y1, n));
			}
		}
	}

	public static void addHollowCircleBlocks(List<BlockPos> list, int x1, int y1, int z1, int x2, int y2, int z2, float centerX, float centerZ, float radiusX, float radiusZ) {

		for (int l = x1; x1 < x2 ? l <= x2 : l >= x2; l += x1 < x2 ? 1 : -1) {

			for (int n = z1; z1 < z2 ? n <= z2 : n >= z2; n += z1 < z2 ? 1 : -1) {

				float distance = distance(l, n, centerX, centerZ);
				float radius = calculateEllipseRadius(centerX, centerZ, radiusX, radiusZ, l, n);
				if (distance < radius + 0.4f && distance > radius - 0.6f)
					list.add(new BlockPos(l, y1, n));
			}
		}
	}

	private static float distance(float x1, float z1, float x2, float z2) {
		return Mth.sqrt((x2 - x1) * (x2 - x1) + (z2 - z1) * (z2 - z1));
	}

	public static float calculateEllipseRadius(float centerX, float centerZ, float radiusX, float radiusZ, int x, int z) {
		//https://math.stackexchange.com/questions/432902/how-to-get-the-radius-of-an-ellipse-at-a-specific-angle-by-knowing-its-semi-majo
		float theta = (float) Mth.atan2(z - centerZ, x - centerX);
		float part1 = radiusX * radiusX * Mth.sin(theta) * Mth.sin(theta);
		float part2 = radiusZ * radiusZ * Mth.cos(theta) * Mth.cos(theta);
		return radiusX * radiusZ / Mth.sqrt(part1 + part2);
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
