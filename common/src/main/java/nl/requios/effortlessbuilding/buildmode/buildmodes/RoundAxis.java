package nl.requios.effortlessbuilding.buildmode.buildmodes;

/**
 * One axis of a round shape. A block is inside the shape when the distances of all its axes add up to less than 1,
 * following (dx/rx)^2 + (dy/ry)^2 + (dz/rz)^2 = 1. Blocks are counted from the edge of the shape, so this is just
 * as precise far away from spawn.
 */
final class RoundAxis {
	/** Makes the edge of a shape look round, and lets it reach the outermost blocks. */
	private static final double ROUNDING = 0.4;

	private final double[] distances;

	RoundAxis(int size) {
		this(size, (size - 1) / 2.0);
	}

	/** A radius smaller than half the size gives a smaller shape around the same middle. */
	RoundAxis(int size, double radius) {
		// Includes the block just outside on both ends.
		distances = new double[size + 2];
		double middle = (size - 1) / 2.0;
		for (int i = 0; i < distances.length; i++) {
			double offset = Math.abs(i - 1 - middle);
			// The one or two middle blocks always count as the exact middle, so that flat shapes reach their ends.
			double distance = offset < 1 ? 0 : offset / (radius + ROUNDING);
			distances[i] = distance * distance;
		}
	}

	double distance(int index) {
		return distances[index + 1];
	}

	/** The distance of the neighbour that is furthest from the middle. */
	double outerDistance(int index) {
		return Math.max(distances[index], distances[index + 2]);
	}

	static boolean isInside(double distanceA, double distanceB) {
		return distanceA + distanceB < 1;
	}

	/** Whether the block, which must be inside, has a neighbour outside the ellipse. */
	static boolean isEdge(RoundAxis axisA, int a, RoundAxis axisB, int b) {
		return !isInside(axisA.outerDistance(a), axisB.distance(b)) || !isInside(axisA.distance(a), axisB.outerDistance(b));
	}
}
