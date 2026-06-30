package org.resonaresmp.easynpcroutes.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import org.resonaresmp.easynpcroutes.client.ClientRouteCache;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

// Server -> client: the routes the tool-holding player should see drawn in the world.
public class RoutesSyncPacket {

    public final List<RouteView> views;

    public RoutesSyncPacket(List<RouteView> views) {
        this.views = views;
    }

    public static void encode(RoutesSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.views.size());
        for (RouteView v : packet.views) {
            buf.writeBoolean(v.id != null);
            if (v.id != null) {
                buf.writeUUID(v.id);
            }
            buf.writeInt(v.color);
            buf.writeVarInt(v.targetIndex);
            buf.writeVarInt(v.mode);
            writeVecs(buf, v.waypoints);
            buf.writeVarInt(v.pauses.size());
            for (int p : v.pauses) {
                buf.writeVarInt(p);
            }
            writeVecs(buf, v.path);
        }
    }

    public static RoutesSyncPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<RouteView> views = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            UUID id = buf.readBoolean() ? buf.readUUID() : null;
            int color = buf.readInt();
            int target = buf.readVarInt();
            int mode = buf.readVarInt();
            List<Vec3> waypoints = readVecs(buf);
            int pn = buf.readVarInt();
            List<Integer> pauses = new ArrayList<>(pn);
            for (int j = 0; j < pn; j++) {
                pauses.add(buf.readVarInt());
            }
            List<Vec3> path = readVecs(buf);
            views.add(new RouteView(id, color, target, mode, waypoints, pauses, path));
        }
        return new RoutesSyncPacket(views);
    }

    public static void handle(RoutesSyncPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientRouteCache.set(packet.views));
        ctx.get().setPacketHandled(true);
    }

    private static void writeVecs(FriendlyByteBuf buf, List<Vec3> vecs) {
        buf.writeVarInt(vecs.size());
        for (Vec3 v : vecs) {
            buf.writeDouble(v.x);
            buf.writeDouble(v.y);
            buf.writeDouble(v.z);
        }
    }

    private static List<Vec3> readVecs(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Vec3> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return list;
    }
}
