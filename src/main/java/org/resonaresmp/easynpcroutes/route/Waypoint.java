package org.resonaresmp.easynpcroutes.route;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** A single point on a route, with an optional pause (in ticks) the NPC waits there. */
public class Waypoint {

    public final Vec3 pos;
    public final int pauseTicks;

    public Waypoint(Vec3 pos, int pauseTicks) {
        this.pos = pos;
        this.pauseTicks = Math.max(0, pauseTicks);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", pos.x);
        tag.putDouble("y", pos.y);
        tag.putDouble("z", pos.z);
        tag.putInt("pause", pauseTicks);
        return tag;
    }

    public static Waypoint load(CompoundTag tag) {
        return new Waypoint(
                new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")),
                tag.getInt("pause"));
    }
}
