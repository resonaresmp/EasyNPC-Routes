package org.resonaresmp.easynpcroutes.client;

import org.resonaresmp.easynpcroutes.net.RouteView;

import java.util.List;

/**
 * Client-side cache of the routes received from the server. A plain holder (no rendering imports)
 * so the common packet handler can write to it safely.
 */
public final class ClientRouteCache {

    private static volatile List<RouteView> views = List.of();
    private static volatile int stopDurationSeconds = 2;

    private ClientRouteCache() {
    }

    public static void set(List<RouteView> v, int stopDuration) {
        views = v;
        stopDurationSeconds = stopDuration;
    }

    public static List<RouteView> get() {
        return views;
    }

    public static int stopDurationSeconds() {
        return stopDurationSeconds;
    }
}
