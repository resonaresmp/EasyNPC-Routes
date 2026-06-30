package org.resonaresmp.easynpcroutes.client;

import net.minecraft.ChatFormatting;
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

import static org.resonaresmp.easynpcroutes.net.RouteActionPacket.Action;

// Route config panel: mode button on top, a scrollable list of points (each with pause -/+, an
// "insert here" button and delete), and the bottom row. The panel grows with the number of points.
public class RouteConfigScreen extends Screen {

    private static final int PAD = 6;
    private static final int ROW_H = 18;
    private static final int BTN_H = 16;
    private static final int PANEL_W = 224;
    private static final int MAX_VISIBLE = 8;

    private final UUID npc;
    private Button modeButton;
    private int scrollOffset;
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
        super(Component.translatable("easynpcroutes.menu.title"));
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

        modeButton = Button.builder(Component.empty(), b -> send(Action.CYCLE_MODE, 0))
                .bounds(left + PAD, top + 22, PANEL_W - 2 * PAD, BTN_H).build();
        addRenderableWidget(modeButton);

        listTop = top + 54;
        int rEdge = left + PANEL_W - PAD;
        for (int r = 0; r < rowsShown && (scrollOffset + r) < count; r++) {
            int rowY = listTop + r * ROW_H + (ROW_H - BTN_H) / 2;
            int idx = scrollOffset + r;
            addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustPause(idx, -1))
                    .bounds(rEdge - 82, rowY, 14, BTN_H).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustPause(idx, 1))
                    .bounds(rEdge - 66, rowY, 14, BTN_H).build());
            addRenderableWidget(Button.builder(Component.translatable("easynpcroutes.menu.here"), b -> {
                insertAfter = idx;
                send(Action.SET_INSERT_AFTER, idx);
            }).bounds(rEdge - 50, rowY, 26, BTN_H).build());
            addRenderableWidget(Button.builder(Component.translatable("easynpcroutes.menu.delete")
                    .withStyle(ChatFormatting.RED), b -> {
                send(Action.DELETE_WP, idx);
                rebuildWidgets();
            }).bounds(rEdge - 22, rowY, 22, BTN_H).build());
        }

        int by = listTop + rowsShown * ROW_H + 6;
        int bw = (PANEL_W - 2 * PAD - 8) / 3;
        addRenderableWidget(Button.builder(Component.translatable("easynpcroutes.menu.to_end"), b -> {
            insertAfter = -1;
            send(Action.SET_INSERT_AFTER, -1);
        }).bounds(left + PAD, by, bw, BTN_H).build());
        addRenderableWidget(Button.builder(Component.translatable("easynpcroutes.menu.stop")
                .withStyle(ChatFormatting.RED), b -> send(Action.STOP, 0))
                .bounds(left + PAD + bw + 4, by, bw, BTN_H).build());
        addRenderableWidget(Button.builder(Component.translatable("easynpcroutes.menu.close"), b -> onClose())
                .bounds(left + PAD + 2 * (bw + 4), by, bw, BTN_H).build());
    }

    private void adjustPause(int index, int deltaSeconds) {
        RouteView v = view();
        if (v == null || index < 0 || index >= v.pauses.size()) {
            return;
        }
        int next = Math.max(0, Math.min(120, v.pauses.get(index) + deltaSeconds));
        RouteNetwork.sendToServer(new RouteActionPacket(npc, Action.SET_WP_PAUSE, next, index));
    }

    private void send(Action action, int value) {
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
        modeButton.setMessage(Component.translatable("easynpcroutes.menu.mode",
                Component.translatable(mode.translationKey())));

        g.drawString(this.font, this.title, left + PAD, top + 6, 0x404040, false);

        String state = count >= 2 ? tr("easynpcroutes.menu.running") : tr("easynpcroutes.menu.need_two");
        g.drawString(this.font, tr("easynpcroutes.menu.points", count) + " " + state,
                left + PAD, top + 42, 0x606060, false);
        if (count <= MAX_VISIBLE) {
            String where = insertAfter < 0 ? tr("easynpcroutes.menu.insert_end")
                    : tr("easynpcroutes.menu.insert_after", insertAfter + 1);
            String ins = tr("easynpcroutes.menu.insert", where);
            g.drawString(this.font, ins, left + PANEL_W - PAD - this.font.width(ins), top + 42, 0x606060, false);
        } else {
            String pager = "§8" + (scrollOffset + 1) + "-" + Math.min(count, scrollOffset + MAX_VISIBLE)
                    + "/" + count + " " + tr("easynpcroutes.menu.scroll");
            g.drawString(this.font, pager, left + PANEL_W - PAD - this.font.width(pager), top + 42, 0x808080, false);
        }

        if (count == 0) {
            g.drawString(this.font, "§8" + tr("easynpcroutes.menu.hint_place"), left + PAD, listTop + 5, 0x808080, false);
        }
        String sec = tr("easynpcroutes.unit.seconds");
        for (int r = 0; r < rowsShown && (scrollOffset + r) < count; r++) {
            int index = scrollOffset + r;
            int textY = listTop + r * ROW_H + (ROW_H - 8) / 2;
            int pause = index < v.pauses.size() ? v.pauses.get(index) : 0;
            String label = (index == v.targetIndex ? "§2> " : "§7") + "#" + (index + 1) + " §0" + pause + sec
                    + (index == insertAfter ? " §2<<" : "");
            g.drawString(this.font, label, left + PAD, textY, 0x000000, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    // raised, beveled gray panel, vanilla-ish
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
