package org.resonaresmp.easynpcroutes.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.resonaresmp.easynpcroutes.EasyNpcRoutes;

/** Network channel for syncing routes to clients. */
public final class RouteNetwork {

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EasyNpcRoutes.MODID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private static int nextId = 0;

    private RouteNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, RoutesSyncPacket.class,
                RoutesSyncPacket::encode, RoutesSyncPacket::decode, RoutesSyncPacket::handle);
        CHANNEL.registerMessage(nextId++, OpenConfigPacket.class,
                OpenConfigPacket::encode, OpenConfigPacket::decode, OpenConfigPacket::handle);
        CHANNEL.registerMessage(nextId++, RouteActionPacket.class,
                RouteActionPacket::encode, RouteActionPacket::decode, RouteActionPacket::handle);
    }

    public static void sendTo(ServerPlayer player, RoutesSyncPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void openConfig(ServerPlayer player, OpenConfigPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
