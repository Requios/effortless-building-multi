package nl.requios.effortlessbuilding.platform;

import nl.requios.effortlessbuilding.platform.services.IPlatformHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Constructor;
import java.util.List;

public class NeoForgePlatformHelper implements IPlatformHelper {

    /**
     * The break event was renamed during the lifetime of NeoForge 26.1.2. Looking it up by name
     * lets one jar work on both the older and the newer builds.
     */
    private static final Constructor<?> BREAK_EVENT = findBreakEvent();

    private static Constructor<?> findBreakEvent() {
        for (String name : List.of("net.neoforged.neoforge.event.level.block.BreakBlockEvent",
                "net.neoforged.neoforge.event.level.BlockEvent$BreakEvent")) {
            try {
                return Class.forName(name).getConstructor(Level.class, BlockPos.class, BlockState.class, Player.class);
            } catch (ReflectiveOperationException ignored) {
                // Not this NeoForge version; try the other name.
            }
        }
        throw new IllegalStateException("No block break event found in this version of NeoForge");
    }

    @Override
    public String getPlatformName() {

        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return !FMLEnvironment.isProduction();
    }

    @Override
    public boolean canBreakBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        try {
            Event event = (Event) BREAK_EVENT.newInstance(level, pos, state, player);
            NeoForge.EVENT_BUS.post(event);
            return !((ICancellableEvent) event).isCanceled();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not ask other mods whether a block may be broken", e);
        }
    }

    @Override
    public boolean placeBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, Direction face) {
        // The place event describes a block that is already there, so place first and roll back on a veto.
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state, 3);
        if (!EventHooks.onBlockPlace(player, before, face)) return true;
        before.restore(3);
        return false;
    }
}
