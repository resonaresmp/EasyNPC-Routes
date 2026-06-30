package org.resonaresmp.easynpcroutes.event;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.resonaresmp.easynpcroutes.chunk.NpcChunkLoader;
import org.resonaresmp.easynpcroutes.item.ModItems;
import org.resonaresmp.easynpcroutes.net.RouteNetwork;
import org.resonaresmp.easynpcroutes.net.RouteView;
import org.resonaresmp.easynpcroutes.net.RoutesSyncPacket;
import org.resonaresmp.easynpcroutes.persistence.RouteSavedData;
import org.resonaresmp.easynpcroutes.route.RouteManager;
import org.resonaresmp.easynpcroutes.route.RouteRunner;
import org.resonaresmp.easynpcroutes.route.Waypoint;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side glue: ticking, route sync to clients, waypoint deletion, persistence lifecycle. */
public class RouteEvents {

    private static final int SYNC_INTERVAL = 8;

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
            RouteManager.get().tick(level);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % SYNC_INTERVAL != 0) {
            return;
        }
        // Send the active routes to everyone holding the Route Tool (for the in-world lines + menu).
        List<RouteView> active = buildActiveViews();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (holdingTool(player)) {
                RouteNetwork.sendTo(player, new RoutesSyncPacket(active, 0));
            }
        }
    }

    private List<RouteView> buildActiveViews() {
        List<RouteView> list = new ArrayList<>();
        for (Map.Entry<UUID, RouteRunner> e : RouteManager.get().runners().entrySet()) {
            RouteRunner runner = e.getValue();
            List<Vec3> wps = positions(runner.route.waypoints);
            int pauseSec = runner.route.size() > 0 ? Math.round(runner.route.waypoints.get(0).pauseTicks / 20f) : 0;
            list.add(new RouteView(e.getKey(), RouteView.colorFor(e.getKey()),
                    runner.waypointIndex(), runner.route.mode.ordinal(), runner.route.speed, pauseSec,
                    wps, pauseSeconds(runner.route.waypoints), List.copyOf(runner.path())));
        }
        return list;
    }

    @SubscribeEvent
    public void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (!player.getItemInHand(event.getHand()).is(ModItems.ROUTE_TOOL.get())) {
            return;
        }
        event.setCanceled(true); // the tool never breaks blocks
        if (player.level().isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        Vec3 near = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        boolean removed = RouteManager.get().removeNearestPoint(player, near, 1.7);
        player.displayClientMessage(
                Component.literal(removed ? "§cТочка удалена" : "§7Рядом нет точки маршрута"), true);
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        RouteSavedData.getOrCreate(event.getServer().overworld());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            NpcChunkLoader.get().releaseAll(level);
        }
        RouteManager.get().clearRuntime();
    }

    private static boolean holdingTool(Player player) {
        return player.getMainHandItem().is(ModItems.ROUTE_TOOL.get())
                || player.getOffhandItem().is(ModItems.ROUTE_TOOL.get());
    }

    private static List<Vec3> positions(List<Waypoint> waypoints) {
        List<Vec3> list = new ArrayList<>(waypoints.size());
        for (Waypoint wp : waypoints) {
            list.add(wp.pos);
        }
        return list;
    }

    private static List<Integer> pauseSeconds(List<Waypoint> waypoints) {
        List<Integer> list = new ArrayList<>(waypoints.size());
        for (Waypoint wp : waypoints) {
            list.add(Math.round(wp.pauseTicks / 20f));
        }
        return list;
    }
}
