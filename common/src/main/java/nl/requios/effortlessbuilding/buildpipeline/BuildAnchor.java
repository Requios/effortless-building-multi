package nl.requios.effortlessbuilding.buildpipeline;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildModes;
import nl.requios.effortlessbuilding.buildmode.ThreeClicksBuildMode;
import nl.requios.effortlessbuilding.utilities.BlockEntry;
import nl.requios.effortlessbuilding.utilities.BlockSet;
import nl.requios.effortlessbuilding.utilities.KeyBindings;
import org.jetbrains.annotations.Nullable;

/**
 * Pins the shape being built to the world, so the player can walk around it, inspect it from all
 * sides and nudge it block by block before confirming.
 *
 * <p>Only the clicked positions are remembered. The shape itself is recalculated from them in the
 * same way the server does it, so the preview always matches the result, and options, modifiers and
 * the held item can still be changed while anchored.
 *
 * <p>Client only. Idea by Michael Saad (watdafawx).
 */
public final class BuildAnchor {

    private record Pinned(ResourceKey<Level> dimension, BuildModeEnum mode, BlockPos first, BlockPos second,
                          @Nullable BlockPos third, BlockHitResult hit) {

        Pinned move(Vec3i offset) {
            BlockHitResult movedHit = new BlockHitResult(hit.getLocation().add(offset.getX(), offset.getY(), offset.getZ()),
                    hit.getDirection(), hit.getBlockPos().offset(offset), hit.isInside());
            return new Pinned(dimension, mode, first.offset(offset), second.offset(offset),
                    third == null ? null : third.offset(offset), movedHit);
        }
    }

    @Nullable private static Pinned pinned = null;

    private BuildAnchor() {}

    public static boolean isActive() {
        return pinned != null;
    }

    static BlockPos first() { return pinned.first(); }
    static BlockPos second() { return pinned.second(); }
    @Nullable static BlockPos third() { return pinned.third(); }
    static BlockHitResult hit() { return pinned.hit(); }

    static void clear() {
        pinned = null;
    }

    /** Pins the current preview, or releases it so that it follows the crosshair again. */
    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (pinned != null) {
            pinned = null;
            feedback(mc, "effortlessbuilding.message.anchor_released", 0.8f);
            return;
        }

        BlockHitResult hit = BuildPipelineClient.getFirstClickHit();
        BuildModeEnum mode = BuildModes.CLIENT.getBuildMode();
        BlockSet preview = new BlockSet();
        if (BuildPipelineClient.getBuildState() != null) mode.instance.findCoordinates(preview, mc.player);
        if (hit == null || preview.firstPos == null || preview.lastPos == null) {
            mc.player.displayClientMessage(Component.translatable("effortlessbuilding.message.anchor_no_shape"), true);
            return;
        }

        BlockPos intermediate = mode.instance.getIntermediatePos();
        BlockPos second = intermediate != null ? intermediate : preview.lastPos;
        // A three-click shape that is still at its base gets pinned as that flat base.
        BlockPos third = mode.instance instanceof ThreeClicksBuildMode ? preview.lastPos : null;
        pinned = new Pinned(mc.level.dimension(), mode, preview.firstPos, second, third, hit);
        feedback(mc, "effortlessbuilding.message.anchored", 1.2f);
    }

    /** The anchored shape, before modifiers and constraints. */
    static BlockSet getBlocks(Player player) {
        BlockSet blocks = new BlockSet();
        for (BlockPos pos : pinned.mode().instance.getServerBlocks(player, pinned.first(), pinned.second(), pinned.third())) {
            blocks.add(new BlockEntry(pos));
        }
        blocks.firstPos = pinned.first();
        blocks.lastPos = pinned.third() != null ? pinned.third() : pinned.second();
        return blocks;
    }

    /** Handles the anchor keys. Call once per client tick, before mouse clicks are handled. */
    public static void tick(Minecraft mc) {
        if (pinned != null && (mc.player == null || mc.level == null
                || mc.level.dimension() != pinned.dimension()
                || BuildModes.CLIENT.getBuildMode() != pinned.mode())) {
            BuildPipelineClient.cancelCurrentSequence();
        }

        while (KeyBindings.anchor.consumeClick()) toggle();

        nudge(mc, KeyBindings.nudgeForward, 0);
        nudge(mc, KeyBindings.nudgeRight, 1);
        nudge(mc, KeyBindings.nudgeBack, 2);
        nudge(mc, KeyBindings.nudgeLeft, 3);
        while (KeyBindings.nudgeUp.consumeClick()) move(mc, Direction.UP);
        while (KeyBindings.nudgeDown.consumeClick()) move(mc, Direction.DOWN);
    }

    private static void nudge(Minecraft mc, net.minecraft.client.KeyMapping key, int quarterTurns) {
        while (key.consumeClick()) {
            if (mc.player == null) continue;
            Direction direction = mc.player.getDirection();
            for (int i = 0; i < quarterTurns; i++) direction = direction.getClockWise();
            move(mc, direction);
        }
    }

    private static void move(Minecraft mc, Direction direction) {
        if (pinned == null) return;
        pinned = pinned.move(direction.getUnitVec3i());
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.1f));
    }

    private static void feedback(Minecraft mc, String message, float pitch) {
        mc.player.displayClientMessage(Component.translatable(message), true);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.15f));
    }
}
