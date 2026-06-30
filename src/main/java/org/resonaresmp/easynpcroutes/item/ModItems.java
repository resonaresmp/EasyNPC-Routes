package org.resonaresmp.easynpcroutes.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.resonaresmp.easynpcroutes.EasyNpcRoutes;

/** Items + creative tab for the addon. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, EasyNpcRoutes.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EasyNpcRoutes.MODID);

    public static final RegistryObject<Item> ROUTE_TOOL = ITEMS.register("route_tool",
            () -> new RouteToolItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.literal("EasyNPC Routes"))
                    .icon(() -> ROUTE_TOOL.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(ROUTE_TOOL.get()))
                    .build());

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
