package org.resonaresmp.easynpcroutes.persistence;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.resonaresmp.easynpcroutes.route.RouteManager;

/**
 * Persists assigned routes across restarts. Stored on the overworld; delegates the actual data to
 * {@link RouteManager} (the single source of truth).
 */
public class RouteSavedData extends SavedData {

    public static final String NAME = "easynpcroutes_routes";

    public static RouteSavedData load(CompoundTag tag) {
        RouteManager.get().readRoutes(tag);
        return new RouteSavedData();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return RouteManager.get().writeRoutes(tag);
    }

    /** Loads (or creates) the store from the level and binds it to the manager for dirty-marking. */
    public static RouteSavedData getOrCreate(ServerLevel overworld) {
        RouteSavedData data = overworld.getDataStorage()
                .computeIfAbsent(RouteSavedData::load, RouteSavedData::new, NAME);
        RouteManager.get().bindSaved(data);
        return data;
    }
}
