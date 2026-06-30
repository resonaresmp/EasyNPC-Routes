package org.resonaresmp.easynpcroutes.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.resonaresmp.easynpcroutes.route.RouteManager;

import java.util.UUID;
import java.util.function.Supplier;

/** Client → server: an action from the route configuration screen. */
public class RouteActionPacket {

    public enum Action {
        STOP, CYCLE_MODE, SET_WP_PAUSE, DELETE_WP, SET_INSERT_AFTER
    }

    public final UUID npc;
    public final Action action;
    public final int value;   // SET_SPEED: speed*100; SET_PAUSE/SET_WP_PAUSE: seconds; DELETE_WP: index
    public final int value2;  // SET_WP_PAUSE: waypoint index; otherwise unused

    public RouteActionPacket(UUID npc, Action action, int value) {
        this(npc, action, value, 0);
    }

    public RouteActionPacket(UUID npc, Action action, int value, int value2) {
        this.npc = npc;
        this.action = action;
        this.value = value;
        this.value2 = value2;
    }

    public static void encode(RouteActionPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.npc);
        buf.writeEnum(packet.action);
        buf.writeVarInt(packet.value);
        buf.writeVarInt(packet.value2);
    }

    public static RouteActionPacket decode(FriendlyByteBuf buf) {
        return new RouteActionPacket(buf.readUUID(), buf.readEnum(Action.class),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(RouteActionPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            RouteManager rm = RouteManager.get();
            switch (packet.action) {
                case STOP -> {
                    ServerLevel level = findLevel(player.getServer(), packet.npc);
                    if (level != null) {
                        rm.stopNpc(packet.npc, level);
                    }
                }
                case CYCLE_MODE -> rm.cycleMode(packet.npc);
                case SET_WP_PAUSE -> rm.setWaypointPause(packet.npc, packet.value2, packet.value * 20);
                case DELETE_WP -> rm.deleteWaypoint(packet.npc, packet.value);
                case SET_INSERT_AFTER -> rm.setInsertAfter(player, packet.value);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static ServerLevel findLevel(MinecraftServer server, UUID npc) {
        if (server == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(npc) != null) {
                return level;
            }
        }
        return null;
    }
}
