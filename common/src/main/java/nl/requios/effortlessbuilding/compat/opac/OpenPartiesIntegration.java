package nl.requios.effortlessbuilding.compat.opac;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.platform.Services;

import java.lang.reflect.Method;

/**
 * Respects land claims of Open Parties and Claims, including party members, allies and exceptions.
 *
 * <p>Breaking and, on NeoForge, placing already reach OPAC through loader events. Fabric has no place event,
 * and undo, redo and tools change blocks without one, so those ask OPAC directly.
 *
 * <p>Uses reflection on OPAC's public API, because there is no OPAC build for every supported Minecraft version.
 */
public class OpenPartiesIntegration {

    private static final String MOD_ID = "openpartiesandclaims";
    private static boolean initialized = false;
    private static Method getApi;
    private static Method getChunkProtection;
    private static Method onEntityPlaceBlock;

    private static void init() {
        initialized = true;
        if (!Services.PLATFORM.isModLoaded(MOD_ID)) return;
        try {
            Class<?> api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Class<?> protection = Class.forName("xaero.pac.common.server.claims.protection.api.IChunkProtectionAPI");
            getApi = api.getMethod("get", MinecraftServer.class);
            getChunkProtection = api.getMethod("getChunkProtection");
            onEntityPlaceBlock = protection.getMethod("onEntityPlaceBlock", Entity.class, ServerLevel.class, BlockPos.class);
            Constants.LOG.info("[OPAC] Open Parties and Claims detected, claims are respected.");
        } catch (ReflectiveOperationException | LinkageError e) {
            onEntityPlaceBlock = null;
            Constants.LOG.error("[OPAC] Open Parties and Claims has an unknown API, its claims are not fully respected", e);
        }
    }

    /** Whether the claims allow this player to change the block at this position. True without OPAC. */
    public static boolean mayBuild(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!initialized) init();
        if (onEntityPlaceBlock == null) return true;
        try {
            Object protection = getChunkProtection.invoke(getApi.invoke(null, level.getServer()));
            return !(boolean) onEntityPlaceBlock.invoke(protection, player, level, pos);
        } catch (ReflectiveOperationException e) {
            // Better to refuse than to let someone build in another player's claim.
            Constants.LOG.error("[OPAC] Could not check the claim at {}", pos, e);
            return false;
        }
    }
}
