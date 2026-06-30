package org.resonaresmp.easynpcroutes.persistence;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.resonaresmp.easynpcroutes.route.RouteManager;

// Saves routes with the world. Lives on the overworld and reads/writes through RouteManager, which
// holds the live data.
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

    // Loads or creates the store and hands it to the manager so it can mark it dirty on changes.
    public static RouteSavedData getOrCreate(ServerLevel overworld) {
        RouteSavedData data = overworld.getDataStorage()
                .computeIfAbsent(RouteSavedData::load, RouteSavedData::new, NAME);
        RouteManager.get().bindSaved(data);
        return data;
    }
}
