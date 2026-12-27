package nl.requios.effortlessbuilding.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildModes;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.buildmode.ModeOptions.ActionEnum;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.utilities.BlockSet;

import java.util.HashMap;
import java.util.Map;

/** Builds upright circles and cylinders and uses the randomizer in a real client. The result must equal the preview. */
public class ShapesClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("tp @a 0.5 ~ 0.5");
            world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:oak_planks 64");
            context.waitTicks(40);
            context.runOnClient(mc -> ModeOptions.performAction(mc.player, ActionEnum.VERTICAL));

            aim(context, BuildModeEnum.CIRCLE);
            Map<BlockPos, Block> circle = preview(context);
            expect(circle.keySet().stream().map(BlockPos::getY).distinct().count() > 3, "Circle is not upright");
            expect(circle.keySet().stream().map(BlockPos::getZ).distinct().count() == 1
                    || circle.keySet().stream().map(BlockPos::getX).distinct().count() == 1, "Circle is not flat");
            context.takeScreenshot("vertical_circle");
            placeAndCheck(context, circle, "vertical circle");

            aim(context, BuildModeEnum.CYLINDER);
            int base = preview(context).size();
            click(context);
            lookAt(context, -8, -6);
            context.waitTicks(3);
            Map<BlockPos, Block> cylinder = preview(context);
            expect(cylinder.size() >= base * 3, "Cylinder did not extend sideways: " + base + " -> " + cylinder.size());
            context.takeScreenshot("vertical_cylinder");
            context.getInput().holdAlt();
            context.waitTicks(10);
            context.takeScreenshot("orientation_menu");
            context.getInput().setCursorPos(5, 5);
            context.getInput().releaseAlt();
            context.waitTicks(5);
            placeAndCheck(context, cylinder, "vertical cylinder");
            context.runOnClient(mc -> ModeOptions.performAction(mc.player, ActionEnum.HORIZONTAL));

            // From a circle on the ground, up to a point.
            context.runOnClient(mc -> BuildModes.CLIENT.setBuildMode(BuildModeEnum.CONE));
            lookAt(context, 20, 20);
            context.waitTicks(3);
            click(context);
            lookAt(context, -25, 9);
            context.waitTicks(3);
            int circle2 = preview(context).size();
            click(context);
            lookAt(context, -25, -25);
            context.waitTicks(3);
            Map<BlockPos, Block> cone = preview(context);
            expect(cone.size() > circle2, "Cone did not get higher: " + circle2 + " -> " + cone.size());
            context.takeScreenshot("cone");
            context.getInput().holdAlt();
            context.waitTicks(10);
            context.takeScreenshot("cone_menu");
            context.getInput().setCursorPos(5, 5);
            context.getInput().releaseAlt();
            context.waitTicks(5);
            placeAndCheck(context, cone, "cone");

            world.getServer().runCommand("item replace entity @a weapon.mainhand with effortlessbuilding:randomizer_tool"
                    + "[custom_data={RandomizerBlocks:[\"minecraft:stone\",\"minecraft:oak_planks\",\"minecraft:bricks\"],"
                    + "RandomizerRatios:[I;1,1,1]}]");
            context.waitTicks(10);
            aim(context, BuildModeEnum.WALL);
            Map<BlockPos, Block> mix = preview(context);
            lookAt(context, -10, -10);
            context.waitTicks(5);
            preview(context).forEach((pos, block) ->
                    expect(mix.getOrDefault(pos, block) == block, "Preview changed while looking around"));
            lookAt(context, -20, -15);
            context.waitTicks(5);
            expect(preview(context).equals(mix), "Preview flickers");
            context.takeScreenshot("randomizer_first");
            placeAndCheck(context, mix, "randomizer");

            aim(context, BuildModeEnum.WALL);
            Map<BlockPos, Block> next = preview(context);
            expect(next.keySet().equals(mix.keySet()), "Expected the same wall again");
            expect(!next.equals(mix), "The second build has the same mix as the first");
            context.takeScreenshot("randomizer_second");
            placeAndCheck(context, next, "second randomizer");
        }
    }

    /** Clicks the first corner and looks at the opposite one, up in the air. */
    private static void aim(ClientGameTestContext context, BuildModeEnum mode) {
        context.runOnClient(mc -> BuildModes.CLIENT.setBuildMode(mode));
        lookAt(context, 20, 14);
        context.waitTicks(3);
        click(context);
        lookAt(context, -20, -15);
        context.waitTicks(3);
    }

    private static void lookAt(ClientGameTestContext context, float yaw, float pitch) {
        context.runOnClient(mc -> {
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        });
    }

    private static void click(ClientGameTestContext context) {
        context.getInput().holdKeyFor(options -> options.keyUse, 2);
        context.waitTicks(3);
    }

    private static Map<BlockPos, Block> preview(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            BlockSet blocks = BuildPipelineClient.getPreviewBlocks(mc);
            Map<BlockPos, Block> result = new HashMap<>();
            if (blocks != null) blocks.forEach((pos, entry) -> result.put(pos, entry.item instanceof BlockItem item
                    ? item.getBlock() : ((BlockItem) mc.player.getMainHandItem().getItem()).getBlock()));
            return result;
        });
    }

    private static void placeAndCheck(ClientGameTestContext context, Map<BlockPos, Block> preview, String name) {
        click(context);
        context.waitTicks(15);
        context.takeScreenshot("placed_" + name.replace(' ', '_'));
        context.runOnClient(mc -> preview.forEach((pos, block) -> expect(mc.level.getBlockState(pos).is(block),
                name + ": placed " + mc.level.getBlockState(pos) + " instead of " + block + " at " + pos)));
        context.runOnClient(mc -> PacketHandler.sendToServer(new UndoPacket()));
        context.waitTicks(10);
    }

    private static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
