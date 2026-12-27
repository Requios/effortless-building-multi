package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
		int sizeA = maxA - minA + 1;
		int sizeB = maxB - minB + 1;
		int layers = Math.abs(tip - base) + 1;
		boolean hollow = ModeOptions.getFill() != ModeOptions.ActionEnum.FULL;

		List<BlockPos> list = new ArrayList<>();
		for (int layer = 0; layer < layers; layer++) {
			RoundAxis axisA = getAxis(sizeA, layer, layers);
			RoundAxis axisB = getAxis(sizeB, layer, layers);
			RoundAxis aboveA = getAxis(sizeA, layer + 1, layers);
			RoundAxis aboveB = getAxis(sizeB, layer + 1, layers);
			int c = tip >= base ? base + layer : base - layer;

			for (int a = 0; a < sizeA; a++) {
				for (int b = 0; b < sizeB; b++) {
					if (!RoundAxis.isInside(axisA.distance(a), axisB.distance(b))) continue;

					// Hollow keeps every block that shows from the outside, so a flat roof has no gaps between its layers.
					if (hollow && !RoundAxis.isEdge(axisA, a, axisB, b)
							&& layer + 1 < layers && RoundAxis.isInside(aboveA.distance(a), aboveB.distance(b))) continue;

					list.add(position.create(minA + a, minB + b, c));
				}
			}
		}
		return list;
	}

	/** Full size at the base, a single point at the last layer. */
	private static RoundAxis getAxis(int size, int layer, int layers) {
		double scale = layers == 1 ? 1 : Math.max(0, 1 - layer / (layers - 1.0));
		return new RoundAxis(size, (size - 1) / 2.0 * scale);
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
