package org.resonaresmp.easynpcroutes.net;

import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * A render-ready snapshot of one route, sent to clients. {@code id} is the NPC's UUID for an
 * assigned route, or {@code null} for the route a player is currently building.
 */
public class RouteView {

    public final UUID id;
    public final int color;          // ARGB
    public final int targetIndex;    // current waypoint the NPC heads to (-1 while editing)
    public final int mode;           // RouteMode ordinal (0 while editing)
    public final float speed;
    public final int pauseSeconds;       // representative pause (kept for compatibility)
    public final List<Vec3> waypoints;
    public final List<Integer> pauses;   // per-waypoint pause in seconds (parallel to waypoints)
    public final List<Vec3> path;        // the actual A* path being walked (may be empty)

    public RouteView(UUID id, int color, int targetIndex, int mode, float speed, int pauseSeconds,
                     List<Vec3> waypoints, List<Integer> pauses, List<Vec3> path) {
        this.id = id;
        this.color = color;
        this.targetIndex = targetIndex;
        this.mode = mode;
        this.speed = speed;
        this.pauseSeconds = pauseSeconds;
        this.waypoints = waypoints;
        this.pauses = pauses;
        this.path = path;
    }

    /** A bright, stable colour derived from a UUID (so each NPC's path is visually distinct). */
    public static int colorFor(UUID uuid) {
        float hue = ((uuid.hashCode() >>> 8) & 0xFFFF) / 65535.0f;
        return 0xFF000000 | (hsbToRgb(hue, 0.85f, 1.0f) & 0xFFFFFF);
    }

    private static int hsbToRgb(float h, float s, float b) {
        float r = 0, g = 0, bl = 0;
        int i = (int) (h * 6) % 6;
        float f = h * 6 - (float) Math.floor(h * 6);
        float p = b * (1 - s);
        float q = b * (1 - f * s);
        float t = b * (1 - (1 - f) * s);
        switch (i) {
            case 0 -> { r = b; g = t; bl = p; }
            case 1 -> { r = q; g = b; bl = p; }
            case 2 -> { r = p; g = b; bl = t; }
            case 3 -> { r = p; g = q; bl = b; }
            case 4 -> { r = t; g = p; bl = b; }
            default -> { r = b; g = p; bl = q; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (bl * 255);
    }
}
