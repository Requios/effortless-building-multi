package nl.requios.effortlessbuilding.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildModes;
import nl.requios.effortlessbuilding.buildpipeline.BuildAnchor;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient;
import nl.requios.effortlessbuilding.screen.RadialMenu;
import nl.requios.effortlessbuilding.utilities.BlockSet;
import nl.requios.effortlessbuilding.utilities.KeyBindings;

import java.util.HashSet;
import java.util.Set;

/**
 * Plays through anchoring in a real client, with simulated keys and mouse:
 * {@code gradlew :fabric:runClientGametest}. Screenshots end up in fabric/build/clientGametest.
 */
public class AnchorClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("tp @a 0.5 ~ 0.5");
            world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:stone 64");
            context.waitTicks(40);

            anchorTheWholeWay(context, world, BuildModeEnum.WALL, 2);
            anchorTheWholeWay(context, world, BuildModeEnum.CUBE, 3);
            anchorTheWholeWay(context, world, BuildModeEnum.SPHERE, 3);

            cancelling(context);
        }
    }

    private void anchorTheWholeWay(ClientGameTestContext context, TestSingleplayerContext world, BuildModeEnum mode, int clicks) {
        startShape(context, mode, clicks);
        Set<BlockPos> live = preview(context);
        context.takeScreenshot("live_" + mode.name().toLowerCase());
        expect(live.size() > 4, mode + ": expected a real shape, got " + live.size() + " blocks");

        context.getInput().pressKey(KeyBindings.anchor);
        context.waitTicks(2);
        expect(context.computeOnClient(mc -> BuildAnchor.isActive()), mode + ": not anchored");
        expect(preview(context).equals(live), mode + ": the preview changed when anchoring");

        // Look and walk elsewhere: the preview has to stay where it is.
        context.getInput().lookAt(160, 5);
        context.getInput().holdKeyFor(options -> options.keyUp, 25);
        context.getInput().lookAt(-10, 15);
        context.waitTicks(5);
        expect(preview(context).equals(live), mode + ": the preview did not stay in place");
        context.takeScreenshot("anchored_" + mode.name().toLowerCase());

        // Facing south (+z): forward is +z, right is -x.
        context.getInput().lookAt(0, 15);
        context.waitTick();
        context.getInput().pressKey(KeyBindings.nudgeForward);
        context.getInput().pressKey(KeyBindings.nudgeForward);
        context.getInput().pressKey(KeyBindings.nudgeRight);
        context.getInput().pressKey(KeyBindings.nudgeUp);
        context.waitTicks(2);
        Set<BlockPos> moved = new HashSet<>();
        live.forEach(pos -> moved.add(pos.offset(-1, 1, 2)));
        expect(preview(context).equals(moved), mode + ": nudging did not move the preview by (-1, 1, 2)");

        context.getInput().holdAlt();
        context.waitTicks(10);
        expect(context.computeOnClient(mc -> mc.gui.screen() instanceof RadialMenu), "Menu did not open");
        context.takeScreenshot("menu_while_anchored_" + mode.name().toLowerCase());
        context.getInput().setCursorPos(5, 5);
        context.getInput().releaseAlt();
        context.waitTicks(5);
        expect(context.computeOnClient(mc -> BuildAnchor.isActive()), mode + ": opening the menu lost the anchor");

        // Confirm. Exactly the previewed blocks must be placed.
        context.getInput().holdKeyFor(options -> options.keyUse, 2);
        context.waitTicks(15);
        expect(!context.computeOnClient(mc -> BuildAnchor.isActive()), mode + ": still anchored after placing");
        expect(stoneAround(context).equals(moved), mode + ": placed blocks differ from the preview");
        context.takeScreenshot("placed_" + mode.name().toLowerCase());

        context.runOnClient(mc -> nl.requios.effortlessbuilding.network.PacketHandler.sendToServer(
                new nl.requios.effortlessbuilding.network.UndoPacket()));
        context.waitTicks(10);
        expect(stoneAround(context).isEmpty(), mode + ": undo left blocks behind");
        world.getServer().runCommand("tp @a 0.5 ~ 0.5");
        context.waitTicks(10);
    }

    private void cancelling(ClientGameTestContext context) {
        context.getInput().pressKey(KeyBindings.anchor);
        context.waitTicks(2);
        expect(!context.computeOnClient(mc -> BuildAnchor.isActive()), "Anchored without a shape");

        startShape(context, BuildModeEnum.WALL, 2);
        context.getInput().pressKey(KeyBindings.anchor);
        context.waitTicks(2);
        context.getInput().holdKeyFor(options -> options.keyAttack, 2);
        context.waitTicks(5);
        expect(!context.computeOnClient(mc -> BuildAnchor.isActive() || BuildPipelineClient.getBuildState() != null),
                "Left click did not cancel");
        expect(stoneAround(context).isEmpty(), "Cancelling placed blocks");

        startShape(context, BuildModeEnum.WALL, 2);
        context.getInput().pressKey(KeyBindings.anchor);
        context.waitTicks(2);
        context.runOnClient(mc -> BuildModes.CLIENT.setBuildMode(BuildModeEnum.FLOOR));
        context.waitTicks(3);
        expect(!context.computeOnClient(mc -> BuildAnchor.isActive() || BuildPipelineClient.getBuildState() != null),
                "Switching mode kept the anchor");
    }

    /** Leaves the shape one click short of being placed. */
    private void startShape(ClientGameTestContext context, BuildModeEnum mode, int clicks) {
        context.runOnClient(mc -> BuildModes.CLIENT.setBuildMode(mode));
        context.getInput().lookAt(20, 14);
        context.waitTicks(3);
        context.getInput().holdKeyFor(options -> options.keyUse, 2);
        context.waitTicks(3);
        if (clicks == 3) {
            context.getInput().lookAt(-15, 11);
            context.waitTicks(3);
            context.getInput().holdKeyFor(options -> options.keyUse, 2);
            context.waitTicks(3);
            context.getInput().lookAt(-15, -15);
        } else {
            context.getInput().lookAt(-20, -15);
        }
        context.waitTicks(3);
    }

    private Set<BlockPos> preview(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            BlockSet blocks = BuildPipelineClient.getPreviewBlocks(mc);
            return blocks == null ? Set.of() : new HashSet<>(blocks.keySet());
        });
    }

    private Set<BlockPos> stoneAround(ClientGameTestContext context) {
        return context.computeOnClient(this::stoneAround);
    }

    private Set<BlockPos> stoneAround(Minecraft mc) {
        Set<BlockPos> found = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-40, -62, -40), new BlockPos(40, -20, 40))) {
            if (mc.level.getBlockState(pos).is(Blocks.STONE)) found.add(pos.immutable());
        }
        return found;
    }

    private static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
