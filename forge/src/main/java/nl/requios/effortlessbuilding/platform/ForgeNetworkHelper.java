package nl.requios.effortlessbuilding.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.network.ModPacket;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.BreakBuildModePacket;
import nl.requios.effortlessbuilding.network.PlaceBuildModePacket;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.network.RedoPacket;
import nl.requios.effortlessbuilding.network.UpdateModifiersC2SPacket;
import nl.requios.effortlessbuilding.network.SyncModifiersS2CPacket;
import nl.requios.effortlessbuilding.network.UpdateServerConfigC2SPacket;
import nl.requios.effortlessbuilding.network.SyncServerConfigS2CPacket;
import nl.requios.effortlessbuilding.network.QueryAE2CountC2SPacket;
import nl.requios.effortlessbuilding.network.SyncAE2CountS2CPacket;
import nl.requios.effortlessbuilding.network.BuildModeHintC2SPacket;
import nl.requios.effortlessbuilding.platform.services.INetworkHelper;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class ForgeNetworkHelper implements INetworkHelper {

    /** Raise this when packets change, so that a client and server that do not understand each other refuse to connect. */
    private static final String PROTOCOL = "4";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Constants.MOD_ID, "packets"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static int nextId = 0;

    /** Call once from the mod constructor. */
    public static void register() {
        toServer(PlaceBuildModePacket.class, PlaceBuildModePacket.TYPE, PacketHandler::handlePlaceBuildMode);
        toServer(BreakBuildModePacket.class, BreakBuildModePacket.TYPE, PacketHandler::handleBreakBuildMode);
        toServer(UndoPacket.class, UndoPacket.TYPE, (packet, player) -> PacketHandler.handleUndo(player));
        toServer(RedoPacket.class, RedoPacket.TYPE, (packet, player) -> PacketHandler.handleRedo(player));
        toServer(UpdateModifiersC2SPacket.class, UpdateModifiersC2SPacket.TYPE, PacketHandler::handleUpdateModifiers);
        toServer(UpdateServerConfigC2SPacket.class, UpdateServerConfigC2SPacket.TYPE, PacketHandler::handleUpdateServerConfig);
        toServer(QueryAE2CountC2SPacket.class, QueryAE2CountC2SPacket.TYPE, PacketHandler::handleQueryAE2Count);
        toServer(BuildModeHintC2SPacket.class, BuildModeHintC2SPacket.TYPE, (packet, player) -> PacketHandler.handleBuildModeHint(player));
        toClient(SyncModifiersS2CPacket.class, SyncModifiersS2CPacket.TYPE, PacketHandler::handleSyncModifiers);
        toClient(SyncServerConfigS2CPacket.class, SyncServerConfigS2CPacket.TYPE, PacketHandler::handleSyncServerConfig);
        toClient(SyncAE2CountS2CPacket.class, SyncAE2CountS2CPacket.TYPE, PacketHandler::handleSyncAE2Count);
    }

    private static <T extends ModPacket> void toServer(Class<T> packetClass, ModPacket.Type<T> type, BiConsumer<T, ServerPlayer> handler) {
        CHANNEL.registerMessage(nextId++, packetClass, ModPacket::write, type.decoder(), (packet, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> handler.accept(packet, player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static <T extends ModPacket> void toClient(Class<T> packetClass, ModPacket.Type<T> type, Consumer<T> handler) {
        CHANNEL.registerMessage(nextId++, packetClass, ModPacket::write, type.decoder(), (packet, context) -> {
            context.get().enqueueWork(() -> handler.accept(packet));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    @Override
    public void sendToServer(PlaceBuildModePacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToServer(BreakBuildModePacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToServer(UndoPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToServer(RedoPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToServer(UpdateModifiersC2SPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncModifiersS2CPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    @Override
    public void sendToServer(UpdateServerConfigC2SPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncServerConfigS2CPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    @Override
    public void sendToServer(QueryAE2CountC2SPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToServer(BuildModeHintC2SPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncAE2CountS2CPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

}
