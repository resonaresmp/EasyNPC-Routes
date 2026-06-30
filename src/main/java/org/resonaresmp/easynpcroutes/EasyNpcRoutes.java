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

// EasyNPC: Routes — an EasyNPC add-on with a route system: drop waypoints, assign them to an NPC,
// and it walks the route, keeping the chunks it travels through loaded. Routes draw in the world
// while the Route Tool is held. Mod entry point: registers the item, the network and the events.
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
        // On world load, drop any forced-chunk tickets left from a previous session; the route
        // runners re-add the ones they still need.
        event.enqueueWork(() ->
                ForgeChunkManager.setForcedChunkLoadingCallback(MODID, (level, helper) ->
                        Set.copyOf(helper.getEntityTickets().keySet()).forEach(helper::removeAllTickets)));
    }
}
