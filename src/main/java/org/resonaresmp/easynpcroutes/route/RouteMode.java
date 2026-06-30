package org.resonaresmp.easynpcroutes.route;

/** How an NPC traverses its waypoints. */
public enum RouteMode {
    /** ... A B C A B C ... (jump from last back to first). */
    LOOP("Петля"),
    /** ... A B C B A B C ... (reverse direction at each end). */
    PING_PONG("Туда-обратно"),
    /** A B C, then stop at the last waypoint. */
    ONCE("Один раз");

    public static final RouteMode[] VALUES = values();

    private final String displayName;

    RouteMode(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public RouteMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }
}
