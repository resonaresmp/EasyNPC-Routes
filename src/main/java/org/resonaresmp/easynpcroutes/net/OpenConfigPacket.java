package org.resonaresmp.easynpcroutes.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server → client: open the route configuration screen for the given NPC. */
public class OpenConfigPacket {

    public final UUID npc;

    public OpenConfigPacket(UUID npc) {
        this.npc = npc;
    }

    public static void encode(OpenConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.npc);
    }

    public static OpenConfigPacket decode(FriendlyByteBuf buf) {
        return new OpenConfigPacket(buf.readUUID());
    }

    public static void handle(OpenConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> org.resonaresmp.easynpcroutes.client.RouteConfigScreen.open(packet.npc)));
        ctx.get().setPacketHandled(true);
    }
}
