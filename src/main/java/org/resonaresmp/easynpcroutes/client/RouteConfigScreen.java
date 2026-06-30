package org.resonaresmp.easynpcroutes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.resonaresmp.easynpcroutes.net.RouteActionPacket;
import org.resonaresmp.easynpcroutes.net.RouteNetwork;
import org.resonaresmp.easynpcroutes.net.RouteView;
import org.resonaresmp.easynpcroutes.route.RouteMode;

import java.util.UUID;

/**
 * Compact route configuration menu (config-panel styled): traversal mode and a scrollable list of
 * the route's points, each with its own pause (−/+), an "insert here" button and a delete button.
 * The panel sizes itself to the number of points so it stays small.
 */
public class RouteConfigScreen extends Screen {

    private static final int PAD = 6;
    private static final int ROW_H = 18;
    private static final int BTN_H = 16;
    private static final int PANEL_W = 224;
    private static final int MAX_VISIBLE = 8;

    private final UUID npc;
    private Button modeButton;
    private int scrollOffset = 0;
    private int lastListSize = -1;
    private int insertAfter = -1;
    private int left;
    private int top;
    private int panelH;
    private int listTop;
    private int rowsShown;

    public static void open(UUID npc) {
        Minecraft.getInstance().setScreen(new RouteConfigScreen(npc));
    }

    private RouteConfigScreen(UUID npc) {
        super(Component.literal("Маршрут NPC"));
        this.npc = npc;
    }

    private RouteView view() {
        for (RouteView v : ClientRouteCache.get()) {
            if (npc.equals(v.id)) {
                return v;
            }
        }
        return null;
    }

    @Override
    protected void init() {
        RouteView v = view();
        int count = v != null ? v.waypoints.size() : 0;
        lastListSize = count;
        rowsShown = Math.max(1, Math.min(count, MAX_VISIBLE));
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, count - MAX_VISIBLE)));

        panelH = 54 + rowsShown * ROW_H + 6 + BTN_H + PAD;
        left = (this.width - PANEL_W) / 2;
        top = (this.height - panelH) / 2;

        modeButton = Button.builder(Component.literal("Режим"),
                        b -> send(RouteActionPacket.Action.CYCLE_MODE, 0))
                .bounds(left + PAD, top + 22, PANEL_W - 2 * PAD, BTN_H).build();
        addRenderableWidget(modeButton);

        listTop = top + 54;
        int rEdge = left + PANEL_W - PAD;
        for (int r = 0; r < rowsShown && (scrollOffset + r) < count; r++) {
            int rowY = listTop + r * ROW_H + (ROW_H - BTN_H) / 2;
            final int idx = scrollOffset + r;
            addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustPause(idx, -1))
                    .bounds(rEdge - 82, rowY, 14, BTN_H).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustPause(idx, 1))
                    .bounds(rEdge - 66, rowY, 14, BTN_H).build());
            addRenderableWidget(Button.builder(Component.literal("Тут"), b -> {
                insertAfter = idx;
                send(RouteActionPacket.Action.SET_INSERT_AFTER, idx);
            }).bounds(rEdge - 50, rowY, 26, BTN_H).build());
            addRenderableWidget(Button.builder(Component.literal("§cУд"), b -> {
                send(RouteActionPacket.Action.DELETE_WP, idx);
                rebuildWidgets();
            }).bounds(rEdge - 22, rowY, 22, BTN_H).build());
        }

        int by = listTop + rowsShown * ROW_H + 6;
        int bw = (PANEL_W - 2 * PAD - 8) / 3;
        addRenderableWidget(Button.builder(Component.literal("В конец"), b -> {
            insertAfter = -1;
            send(RouteActionPacket.Action.SET_INSERT_AFTER, -1);
        }).bounds(left + PAD, by, bw, BTN_H).build());
        addRenderableWidget(Button.builder(Component.literal("§cСтоп"),
                b -> send(RouteActionPacket.Action.STOP, 0)).bounds(left + PAD + bw + 4, by, bw, BTN_H).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"),
                b -> onClose()).bounds(left + PAD + 2 * (bw + 4), by, bw, BTN_H).build());
    }

    private void adjustPause(int index, int deltaSeconds) {
        RouteView v = view();
        if (v == null || index < 0 || index >= v.pauses.size()) {
            return;
        }
        int next = Math.max(0, Math.min(120, v.pauses.get(index) + deltaSeconds));
        RouteNetwork.sendToServer(new RouteActionPacket(npc, RouteActionPacket.Action.SET_WP_PAUSE, next, index));
    }

    private void send(RouteActionPacket.Action action, int value) {
        RouteNetwork.sendToServer(new RouteActionPacket(npc, action, value));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (delta != 0) {
            scrollOffset = Math.max(0, scrollOffset + (delta > 0 ? -1 : 1));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        RouteView v = view();
        int count = v != null ? v.waypoints.size() : 0;
        if (count != lastListSize) {
            rebuildWidgets();
            return;
        }
        panel(g, left, top, PANEL_W, panelH);

        RouteMode mode = v != null ? RouteMode.VALUES[Math.floorMod(v.mode, RouteMode.VALUES.length)] : RouteMode.LOOP;
        modeButton.setMessage(Component.literal("Режим: §f" + mode.displayName()));

        g.drawString(this.font, this.title, left + PAD, top + 6, 0x404040, false);
        g.drawString(this.font, Component.literal("Точек: " + count + (count >= 2 ? " (идёт)" : " (нужно ≥2)")),
                left + PAD, top + 42, 0x606060, false);
        String ins = insertAfter < 0 ? "в конец" : "после #" + (insertAfter + 1);
        g.drawString(this.font, Component.literal("вставка: " + ins),
                left + PANEL_W - PAD - this.font.width("вставка: " + ins), top + 42, 0x606060, false);

        if (count == 0) {
            g.drawString(this.font, Component.literal("§8Ставь точки: ПКМ по блокам"),
                    left + PAD, listTop + 5, 0x808080, false);
        }
        for (int r = 0; r < rowsShown && (scrollOffset + r) < count; r++) {
            int index = scrollOffset + r;
            int textY = listTop + r * ROW_H + (ROW_H - 8) / 2;
            int pause = index < v.pauses.size() ? v.pauses.get(index) : 0;
            boolean target = index == v.targetIndex;
            boolean insHere = index == insertAfter;
            String label = (target ? "§2> " : "§7") + "#" + (index + 1) + " §0" + pause + "с"
                    + (insHere ? " §2<<" : "");
            g.drawString(this.font, Component.literal(label), left + PAD, textY, 0x000000, false);
        }
        if (count > MAX_VISIBLE) {
            g.drawString(this.font, Component.literal("§8" + (scrollOffset + 1) + "-"
                            + Math.min(count, scrollOffset + MAX_VISIBLE) + "/" + count + " колесо"),
                    left + PANEL_W - PAD - 78, top + 42, 0x808080, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Draws a raised, beveled gray panel like a vanilla/config GUI. */
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF2B2B2B);
        g.fill(x, y, x + w, y + h, 0xFFC6C6C6);
        g.fill(x, y, x + w, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y, x + w, y + h, 0xFF555555);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF555555);
        g.fill(x + PAD, y + 18, x + w - PAD, y + 19, 0xFF8B8B8B);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
