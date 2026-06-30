package org.resonaresmp.easynpcroutes.route;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

// A route definition: the ordered waypoints plus how the NPC traverses them.
public class Route {

    public final List<Waypoint> waypoints;
    public RouteMode mode;

    public Route(List<Waypoint> waypoints, RouteMode mode) {
        this.waypoints = new ArrayList<>(waypoints);
        this.mode = mode;
    }

    public int size() {
        return waypoints.size();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Waypoint wp : waypoints) {
            list.add(wp.save());
        }
        tag.put("waypoints", list);
        tag.putString("mode", mode.name());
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
        return new Route(wps, mode);
    }
}
