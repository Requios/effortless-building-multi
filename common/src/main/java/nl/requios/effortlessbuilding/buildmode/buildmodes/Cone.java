package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.buildmode.ThreeClicksBuildMode;

import java.util.ArrayList;
import java.util.List;

/**
 * A circle that narrows to a point, such as the roof of a round tower. The base is exactly the circle that the
 * circle and cylinder modes make with the same clicks. The point can also hang down, or face sideways.
 */
public class Cone extends ThreeClicksBuildMode {

	public static List<BlockPos> getConeBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		// Calculate it with the base in the a-b plane and the point along the third axis.
		Direction.Axis axis = Circle.isVertical() ? Circle.getNormalAxis(x1, x2) : Direction.Axis.Y;
		return switch (axis) {
			case X -> getConeBlocks(y1, z1, y2, z2, x1, x3, (a, b, c) -> new BlockPos(c, a, b));
			case Y -> getConeBlocks(x1, z1, x2, z2, y1, y3, (a, b, c) -> new BlockPos(a, c, b));
			case Z -> getConeBlocks(x1, y1, x2, y2, z1, z3, (a, b, c) -> new BlockPos(a, b, c));
		};
	}

	private static List<BlockPos> getConeBlocks(int a1, int b1, int a2, int b2, int base, int tip, PositionFactory position) {
		//Adjust for CIRCLE_START
		if (ModeOptions.getCircleStart() != ModeOptions.ActionEnum.CIRCLE_START_CORNER) {
			a1 -= a2 - a1;
			b1 -= b2 - b1;
		}

		int minA = Math.min(a1, a2);
		int minB = Math.min(b1, b2);
		int maxA = Math.max(a1, a2);
		int maxB = Math.max(b1, b2);
		float radiusA = (maxA - minA) / 2f;
		float radiusB = (maxB - minB) / 2f;
		int layers = Math.abs(tip - base) + 1;
		boolean hollow = ModeOptions.getFill() != ModeOptions.ActionEnum.FULL;

		List<BlockPos> list = new ArrayList<>();
		for (int layer = 0; layer < layers; layer++) {
			float scale = getScale(layer, layers);
			float scaleAbove = getScale(layer + 1, layers);
			int c = tip >= base ? base + layer : base - layer;

			for (int a = minA; a <= maxA; a++) {
				for (int b = minB; b <= maxB; b++) {
					// Relative to the edge first: a float cannot hold half blocks far away from spawn.
					float offsetA = (a - minA) - radiusA;
					float offsetB = (b - minB) - radiusB;
					if (!isInside(offsetA, offsetB, radiusA * scale, radiusB * scale)) continue;

					// Hollow keeps every block that shows from the outside, so a flat roof has no gaps between its layers.
					if (hollow && layer + 1 < layers
							&& isInside(offsetA, offsetB, radiusA * scaleAbove, radiusB * scaleAbove)
							&& isInside(offsetA + 1, offsetB, radiusA * scale, radiusB * scale)
							&& isInside(offsetA - 1, offsetB, radiusA * scale, radiusB * scale)
							&& isInside(offsetA, offsetB + 1, radiusA * scale, radiusB * scale)
							&& isInside(offsetA, offsetB - 1, radiusA * scale, radiusB * scale)) continue;

					list.add(position.create(a, b, c));
				}
			}
		}
		return list;
	}

	/** Full size at the base, a single point at the last layer. */
	private static float getScale(int layer, int layers) {
		return layers == 1 ? 1f : Math.max(0f, 1f - layer / (layers - 1f));
	}

	private static boolean isInside(float offsetA, float offsetB, float radiusA, float radiusB) {
		// The one, two or four blocks around the middle, so that the point is never missing.
		if (Math.abs(offsetA) < 1f && Math.abs(offsetB) < 1f) return true;
		if (radiusA == 0f || radiusB == 0f)
			return Math.abs(offsetA) < radiusA + 0.4f && Math.abs(offsetB) < radiusB + 0.4f;

		// Same rounding as Circle.
		float distance = Mth.sqrt(offsetA * offsetA + offsetB * offsetB);
		float scale = Mth.sqrt(Mth.square(offsetA / radiusA) + Mth.square(offsetB / radiusB));
		return distance < distance / scale + 0.4f;
	}

	@Override
	public BlockPos findSecondPos(Player player, BlockPos firstPos, boolean skipRaytrace) {
		return Circle.isVertical() ? Wall.findWall(player, firstPos, skipRaytrace) : Floor.findFloor(player, firstPos, skipRaytrace);
	}

	@Override
	public BlockPos findThirdPos(Player player, BlockPos firstPos, BlockPos secondPos, boolean skipRaytrace) {
		if (Circle.isVertical())
			return findLength(player, secondPos, Circle.getNormalAxis(firstPos.getX(), secondPos.getX()), skipRaytrace);
		return findHeight(player, secondPos, skipRaytrace);
	}

	@Override
	public List<BlockPos> getIntermediateBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2) {
		return Circle.getOrientedCircleBlocks(player, x1, y1, z1, x2, y2, z2);
	}

	@Override
	public List<BlockPos> getFinalBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		return getConeBlocks(player, x1, y1, z1, x2, y2, z2, x3, y3, z3);
	}

	@FunctionalInterface
	private interface PositionFactory {
		BlockPos create(int a, int b, int c);
	}
}
