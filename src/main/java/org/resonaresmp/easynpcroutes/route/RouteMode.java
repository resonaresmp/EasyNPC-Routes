package org.resonaresmp.easynpcroutes.route;

public enum RouteMode {
    LOOP,        // A B C A B C ...
    PING_PONG,   // A B C B A B C ...
    ONCE;        // A B C, then stop

    public static final RouteMode[] VALUES = values();

    public RouteMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public String translationKey() {
        return "easynpcroutes.mode." + name().toLowerCase();
    }
}
