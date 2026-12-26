package nl.requios.effortlessbuilding.platform.services;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public interface IPlatformHelper {

    /**
     * Asks other mods (land claims, protection) whether the player may break this block.
     */
    boolean canBreakBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state);

    /**
     * Places a block on behalf of the player, letting other mods veto it where the loader supports that.
     *
     * @return false if the placement was vetoed and the world was left as it was
     */
    default boolean placeBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, Direction face) {
        level.setBlock(pos, state, 3);
        return true;
    }


    /**
     * Gets the name of the current platform
     *
     * @return The name of the current platform.
     */
    String getPlatformName();

    /**
     * Checks if a mod with the given id is loaded.
     *
     * @param modId The mod to check if it is loaded.
     * @return True if the mod is loaded, false otherwise.
     */
    boolean isModLoaded(String modId);

    /**
     * Check if the game is currently in a development environment.
     *
     * @return True if in a development environment, false otherwise.
     */
    boolean isDevelopmentEnvironment();

    /**
     * Gets the name of the environment type as a string.
     *
     * @return The name of the environment type.
     */
    default String getEnvironmentName() {

        return isDevelopmentEnvironment() ? "development" : "production";
    }
}