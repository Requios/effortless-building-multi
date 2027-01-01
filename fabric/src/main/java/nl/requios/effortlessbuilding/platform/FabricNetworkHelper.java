package nl.requios.effortlessbuilding.platform;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import nl.requios.effortlessbuilding.network.BreakBuildModePacket;
import nl.requios.effortlessbuilding.network.ModPacket;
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

public class FabricNetworkHelper implements INetworkHelper {

    @Override
    public void sendToServer(PlaceBuildModePacket packet) {
        send(packet);
    }

    @Override
    public void sendToServer(BreakBuildModePacket packet) {
        send(packet);
    }

    @Override
    public void sendToServer(UndoPacket packet) {
        send(packet);
    }

    @Override
    public void sendToServer(RedoPacket packet) {
        send(packet);
    }

    @Override
    public void sendToServer(UpdateModifiersC2SPacket packet) {
        send(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncModifiersS2CPacket packet) {
        send(player, packet);
    }

    @Override
    public void sendToServer(UpdateServerConfigC2SPacket packet) {
        send(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncServerConfigS2CPacket packet) {
        send(player, packet);
    }

    @Override
    public void sendToServer(QueryAE2CountC2SPacket packet) {
        send(packet);
    }

    @Override
    public void sendToServer(BuildModeHintC2SPacket packet) {
        send(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncAE2CountS2CPacket packet) {
        send(player, packet);
    }

    private static void send(ModPacket packet) {
        ClientPlayNetworking.send(packet.type().id(), write(packet));
    }

    private static void send(ServerPlayer player, ModPacket packet) {
        ServerPlayNetworking.send(player, packet.type().id(), write(packet));
    }

    private static FriendlyByteBuf write(ModPacket packet) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        packet.write(buf);
        return buf;
    }
}
