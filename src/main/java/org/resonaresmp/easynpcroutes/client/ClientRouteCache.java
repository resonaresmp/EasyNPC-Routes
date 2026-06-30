package org.resonaresmp.easynpcroutes.client;

import org.resonaresmp.easynpcroutes.net.RouteView;

import java.util.List;

// Client-side cache of the routes received from the server. Plain data holder, no render imports,
// so the common packet handler can write to it from either side.
public final class ClientRouteCache {

    private static volatile List<RouteView> views = List.of();

    private ClientRouteCache() {
    }

    public static void set(List<RouteView> v) {
        views = v;
    }

    public static List<RouteView> get() {
        return views;
    }
}
