package org.resonaresmp.easynpcroutes;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.resonaresmp.easynpcroutes.event.RouteEvents;
import org.resonaresmp.easynpcroutes.item.ModItems;
import org.resonaresmp.easynpcroutes.net.RouteNetwork;
import org.slf4j.Logger;

import java.util.Set;

/**
 * EasyNPC Routes — an addon for EasyNPC (Bd-EasyNPC) adding a route/path system: drop waypoints,
 * assign them to an NPC, and it walks them with a custom A* pathfinder, chunk-loading the area it
 * travels through. Routes render as in-world lines while the Route Tool is held.
 */
@Mod(EasyNpcRoutes.MODID)
public class EasyNpcRoutes {

    public static final String MODID = "easynpcroutes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EasyNpcRoutes() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(new RouteEvents());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        RouteNetwork.register();
        event.enqueueWork(() ->
                // Drop any forced-chunk tickets left over from a previous session on load; the route
                // runners re-establish them as they tick, so nothing leaks.
                ForgeChunkManager.setForcedChunkLoadingCallback(MODID, (level, helper) ->
                        Set.copyOf(helper.getEntityTickets().keySet()).forEach(helper::removeAllTickets)));
    }
}
