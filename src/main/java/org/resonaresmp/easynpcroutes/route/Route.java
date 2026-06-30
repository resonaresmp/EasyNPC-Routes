package org.resonaresmp.easynpcroutes.route;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** A route definition: an ordered list of waypoints plus a traversal mode. */
public class Route {

    public final List<Waypoint> waypoints;
    public RouteMode mode;
    public float speed = 1.0f;

    public Route(List<Waypoint> waypoints, RouteMode mode) {
        this.waypoints = new ArrayList<>(waypoints);
        this.mode = mode;
    }

    public int size() {
        return waypoints.size();
    }

    /** Sets the pause (ticks) on every waypoint. */
    public void setAllPauses(int pauseTicks) {
        for (int i = 0; i < waypoints.size(); i++) {
            waypoints.set(i, new Waypoint(waypoints.get(i).pos, pauseTicks));
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Waypoint wp : waypoints) {
            list.add(wp.save());
        }
        tag.put("waypoints", list);
        tag.putString("mode", mode.name());
        tag.putFloat("speed", speed);
        return tag;
    }

    public static Route load(CompoundTag tag) {
        List<Waypoint> wps = new ArrayList<>();
        ListTag list = tag.getList("waypoints", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            wps.add(Waypoint.load(list.getCompound(i)));
        }
        RouteMode mode;
        try {
            mode = RouteMode.valueOf(tag.getString("mode"));
        } catch (IllegalArgumentException e) {
            mode = RouteMode.LOOP;
        }
        Route route = new Route(wps, mode);
        if (tag.contains("speed")) {
            route.speed = tag.getFloat("speed");
        }
        return route;
    }
}
