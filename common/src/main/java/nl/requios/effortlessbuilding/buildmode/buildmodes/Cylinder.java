package nl.requios.effortlessbuilding.buildmode.buildmodes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildmode.ThreeClicksBuildMode;

import java.util.ArrayList;
import java.util.List;

public class Cylinder extends ThreeClicksBuildMode {

	public static List<BlockPos> getCylinderBlocks(Player player, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {
		List<BlockPos> list = new ArrayList<>();

		//Get circle blocks (using CIRCLE_START and FILL options built-in)
		List<BlockPos> circleBlocks = Circle.getOrientedCircleBlocks(player, x1, y1, z1, x2, y2, z2);

		if (Circle.isVertical()) {
			//Copy circle sideways
			Direction.Axis axis = Circle.getNormalAxis(x1, x2);
			int from = axis.choose(x1, y1, z1);
			int to = axis.choose(x3, y3, z3);
			for (int i = Math.min(from, to); i <= Math.max(from, to); i++) {
				for (BlockPos blockPos : circleBlocks) {
					list.add(axis == Direction.Axis.X
							? new BlockPos(i, blockPos.getY(), blockPos.getZ())
							: new BlockPos(blockPos.getX(), blockPos.getY(), i));
				}
			}
			return list;
		}

		int lowest = Math.min(y1, y3);
		int highest = Math.max(y1, y3);

		//Copy circle on y axis
		for (int y = lowest; y <= highest; y++) {
			for (BlockPos blockPos : circleBlocks) {
				list.add(new BlockPos(blockPos.getX(), y, blockPos.getZ()));
			}
		}

		return list;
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
		return getCylinderBlocks(player, x1, y1, z1, x2, y2, z2, x3, y3, z3);
	}
}