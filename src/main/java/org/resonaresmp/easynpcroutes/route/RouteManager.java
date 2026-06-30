package org.resonaresmp.easynpcroutes.route;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.resonaresmp.easynpcroutes.chunk.NpcChunkLoader;
import org.resonaresmp.easynpcroutes.persistence.RouteSavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Central server-side state. Each player edits one NPC at a time ("edit target", set by right-
 * clicking it): points placed with the tool go straight into that NPC's live route, inserted after
 * the player's current "insert-after" index (or appended). Active routes are persisted.
 */
public final class RouteManager {

    private static final RouteManager INSTANCE = new RouteManager();

    private final Map<UUID, RouteRunner> runners = new HashMap<>();
    private final Map<UUID, UUID> editTarget = new HashMap<>();    // player -> NPC being edited
    private final Map<UUID, Integer> insertAfter = new HashMap<>(); // player -> index (-1 = append)
    private RouteSavedData saved;

    private RouteManager() {
    }

    public static RouteManager get() {
        return INSTANCE;
    }

    public void bindSaved(RouteSavedData saved) {
        this.saved = saved;
    }

    private void markDirty() {
        if (saved != null) {
            saved.setDirty();
        }
    }

    // ---- editing ----

    /** Marks an NPC as the one this player is editing; new points go to the end of its route. */
    public void startEditing(UUID npcUuid, Player player) {
        editTarget.put(player.getUUID(), npcUuid);
        insertAfter.put(player.getUUID(), -1);
    }

    public UUID getEditTarget(Player player) {
        return editTarget.get(player.getUUID());
    }

    /** Sets where the player's next placed points go (after this index; -1 = end of route). */
    public void setInsertAfter(Player player, int index) {
        insertAfter.put(player.getUUID(), index);
    }

    /** Adds a point to the edited NPC's route at the insert position. Returns the new size, or -1. */
    public int addPoint(Player player, Vec3 pos) {
        UUID npc = editTarget.get(player.getUUID());
        if (npc == null) {
            return -1;
        }
        RouteRunner runner = runners.get(npc);
        if (runner == null) {
            runner = new RouteRunner(new Route(new ArrayList<>(), RouteMode.LOOP));
            runners.put(npc, runner);
        }
        List<Waypoint> wps = runner.route.waypoints;
        int after = insertAfter.getOrDefault(player.getUUID(), -1);
        int at = (after < 0 || after >= wps.size()) ? wps.size() : after + 1;
        wps.add(at, new Waypoint(pos, 0));
        insertAfter.put(player.getUUID(), at); // chain: next point follows this one
        markDirty();
        return wps.size();
    }

    /** Removes the point of the edited NPC's route nearest to {@code near} (within {@code maxDist}). */
    public boolean removeNearestPoint(Player player, Vec3 near, double maxDist) {
        UUID npc = editTarget.get(player.getUUID());
        if (npc == null) {
            return false;
        }
        RouteRunner runner = runners.get(npc);
        if (runner == null) {
            return false;
        }
        List<Waypoint> wps = runner.route.waypoints;
        int best = -1;
        double bestSqr = maxDist * maxDist;
        for (int i = 0; i < wps.size(); i++) {
            double d = wps.get(i).pos.distanceToSqr(near);
            if (d < bestSqr) {
                bestSqr = d;
                best = i;
            }
        }
        if (best >= 0) {
            wps.remove(best);
            markDirty();
            return true;
        }
        return false;
    }

    // ---- route edits (from the menu) ----

    public RouteMode cycleMode(UUID npcUuid) {
        RouteRunner runner = runners.get(npcUuid);
        if (runner == null) {
            return null;
        }
        runner.route.mode = runner.route.mode.next();
        markDirty();
        return runner.route.mode;
    }

    public void setWaypointPause(UUID npcUuid, int index, int ticks) {
        RouteRunner runner = runners.get(npcUuid);
        if (runner != null && index >= 0 && index < runner.route.waypoints.size()) {
            Waypoint wp = runner.route.waypoints.get(index);
            runner.route.waypoints.set(index, new Waypoint(wp.pos, Math.max(0, ticks)));
            markDirty();
        }
    }

    public void deleteWaypoint(UUID npcUuid, int index) {
        RouteRunner runner = runners.get(npcUuid);
        if (runner != null && index >= 0 && index < runner.route.waypoints.size()) {
            runner.route.waypoints.remove(index);
            markDirty();
        }
    }

    public boolean stopNpc(UUID npcUuid, ServerLevel level) {
        boolean removed = runners.remove(npcUuid) != null;
        if (removed) {
            NpcChunkLoader.get().release(level, npcUuid);
            markDirty();
        }
        return removed;
    }

    public boolean hasRoute(UUID npcUuid) {
        return runners.containsKey(npcUuid);
    }

    public Map<UUID, RouteRunner> runners() {
        return runners;
    }

    // ---- ticking ----

    public void tick(ServerLevel level) {
        if (runners.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, RouteRunner>> it = runners.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, RouteRunner> entry = it.next();
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null) {
                continue; // NPC not in this level — it is ticked by the level it lives in
            }
            if (!entity.isAlive() || !(entity instanceof PathfinderMob mob)) {
                NpcChunkLoader.get().release(level, entry.getKey());
                it.remove();
                markDirty();
                continue;
            }
            entry.getValue().tick(mob, level, entry.getKey());
        }
    }

    // ---- persistence ----

    public CompoundTag writeRoutes(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, RouteRunner> e : runners.entrySet()) {
            if (e.getValue().route.size() == 0) {
                continue; // don't persist empty placeholder routes
            }
            CompoundTag entry = new CompoundTag();
            entry.putUUID("npc", e.getKey());
            entry.put("route", e.getValue().route.save());
            list.add(entry);
        }
        tag.put("routes", list);
        return tag;
    }

    public void readRoutes(CompoundTag tag) {
        runners.clear();
        ListTag list = tag.getList("routes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            runners.put(entry.getUUID("npc"), new RouteRunner(Route.load(entry.getCompound("route"))));
        }
    }

    public void clearRuntime() {
        runners.clear();
        editTarget.clear();
        insertAfter.clear();
        saved = null;
    }
}
