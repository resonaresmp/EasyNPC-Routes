package org.resonaresmp.easynpcroutes.item;

import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.resonaresmp.easynpcroutes.net.OpenConfigPacket;
import org.resonaresmp.easynpcroutes.net.RouteNetwork;
import org.resonaresmp.easynpcroutes.route.RouteManager;

import java.util.List;
import java.util.UUID;

/**
 * Route Tool:
 * <ul>
 *   <li>RMB EasyNPC — choose it for editing and open the route menu.</li>
 *   <li>RMB block — add a point to the chosen NPC's route (at the insert position).</li>
 *   <li>LMB block — delete the nearest point of that route.</li>
 * </ul>
 */
public class RouteToolItem extends Item {

    public RouteToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(target instanceof EasyNPC<?>)) {
            player.displayClientMessage(Component.literal("§eЭто не EasyNPC."), true);
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            UUID npc = target.getUUID();
            RouteManager.get().startEditing(npc, player);
            player.displayClientMessage(
                    Component.literal("§aРедактируешь маршрут — ставь точки ПКМ по блокам"), true);
            RouteNetwork.openConfig(serverPlayer, new OpenConfigPacket(npc));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (level.isClientSide || player == null) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = ctx.getClickedPos();
        Vec3 waypoint = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        int n = RouteManager.get().addPoint(player, waypoint);
        player.displayClientMessage(Component.literal(n < 0
                ? "§eСначала ПКМ палочкой по NPC" : "§bТочка " + n + " добавлена"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7ПКМ EasyNPC — §fвыбрать NPC и открыть меню"));
        tooltip.add(Component.literal("§7ПКМ блок — добавить точку в маршрут"));
        tooltip.add(Component.literal("§7ЛКМ блок — удалить ближайшую точку"));
        tooltip.add(Component.literal("§8Паузы/режим — в меню · скорость — в атрибутах NPC"));
    }
}
