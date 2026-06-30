package org.resonaresmp.easynpcroutes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.resonaresmp.easynpcroutes.EasyNpcRoutes;
import org.resonaresmp.easynpcroutes.item.ModItems;
import org.resonaresmp.easynpcroutes.net.RouteView;

import java.util.List;

/**
 * Draws routes in the world while the Route Tool is held: the A* path the NPC walks, a dim outline
 * through the waypoints, a chunky node marker at each point (ground cross + floating cube + beam),
 * and a billboarded {@code #N} id label above each point. Each NPC's route uses its own colour.
 */
@Mod.EventBusSubscriber(modid = EasyNpcRoutes.MODID, value = Dist.CLIENT)
public final class RouteRenderer {

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!player.getMainHandItem().is(ModItems.ROUTE_TOOL.get())
                && !player.getOffhandItem().is(ModItems.ROUTE_TOOL.get())) {
            return;
        }
        List<RouteView> views = ClientRouteCache.get();
        if (views.isEmpty()) {
            return;
        }

        PoseStack ps = event.getPoseStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();

        // --- lines (world space, translated by the camera) ---
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer vc = buffer.getBuffer(RenderType.lines());
        PoseStack.Pose pose = ps.last();
        for (RouteView v : views) {
            drawRoute(pose, vc, v);
        }
        ps.popPose();
        buffer.endBatch(RenderType.lines());

        // --- floating #N labels (billboarded toward the camera) ---
        Quaternionf camRot = mc.gameRenderer.getMainCamera().rotation();
        for (RouteView v : views) {
            for (int i = 0; i < v.waypoints.size(); i++) {
                Vec3 w = v.waypoints.get(i);
                double h = (i == v.targetIndex) ? 1.95 : 1.45;
                drawLabel(ps, buffer, mc.font, w.add(0, h, 0), cam, camRot, "#" + (i + 1), v.color);
            }
        }
        buffer.endBatch();
    }

    private static void drawRoute(PoseStack.Pose pose, VertexConsumer vc, RouteView v) {
        int bright = v.color;
        int mid = (v.color & 0x00FFFFFF) | 0xB0000000;
        int dim = (v.color & 0x00FFFFFF) | 0x55000000;

        // Dim straight outline through the waypoints (the plan).
        for (int i = 0; i + 1 < v.waypoints.size(); i++) {
            line(pose, vc, v.waypoints.get(i).add(0, 0.05, 0), v.waypoints.get(i + 1).add(0, 0.05, 0), dim);
        }
        // The actual A* path the NPC walks (bright, lifted so it reads above the ground).
        for (int i = 0; i + 1 < v.path.size(); i++) {
            line(pose, vc, v.path.get(i).add(0, 0.18, 0), v.path.get(i + 1).add(0, 0.18, 0), bright);
        }
        // Node marker at each waypoint.
        for (int i = 0; i < v.waypoints.size(); i++) {
            Vec3 w = v.waypoints.get(i);
            boolean isTarget = i == v.targetIndex;
            double beam = isTarget ? 1.7 : 1.2;
            line(pose, vc, w.add(-0.35, 0.03, 0), w.add(0.35, 0.03, 0), mid);
            line(pose, vc, w.add(0, 0.03, -0.35), w.add(0, 0.03, 0.35), mid);
            box(pose, vc, w.x, w.y + 0.55, w.z, 0.22, bright);
            line(pose, vc, w.add(0, 0.03, 0), w.add(0, beam, 0), isTarget ? bright : mid);
            if (isTarget) {
                box(pose, vc, w.x, w.y + 0.03, w.z, 0.45, bright);
            }
        }
    }

    /** A 12-edge cube outline centred at (cx,cy,cz) with half-size r. */
    private static void box(PoseStack.Pose pose, VertexConsumer vc, double cx, double cy, double cz,
                            double r, int color) {
        double x0 = cx - r, x1 = cx + r, y0 = cy - r, y1 = cy + r, z0 = cz - r, z1 = cz + r;
        Vec3 a = new Vec3(x0, y0, z0), b = new Vec3(x1, y0, z0), c = new Vec3(x1, y0, z1), d = new Vec3(x0, y0, z1);
        Vec3 e = new Vec3(x0, y1, z0), f = new Vec3(x1, y1, z0), g = new Vec3(x1, y1, z1), h = new Vec3(x0, y1, z1);
        line(pose, vc, a, b, color); line(pose, vc, b, c, color); line(pose, vc, c, d, color); line(pose, vc, d, a, color);
        line(pose, vc, e, f, color); line(pose, vc, f, g, color); line(pose, vc, g, h, color); line(pose, vc, h, e, color);
        line(pose, vc, a, e, color); line(pose, vc, b, f, color); line(pose, vc, c, g, color); line(pose, vc, d, h, color);
    }

    private static void drawLabel(PoseStack ps, MultiBufferSource buffer, Font font, Vec3 world,
                                  Vec3 cam, Quaternionf camRot, String text, int color) {
        ps.pushPose();
        ps.translate(world.x - cam.x, world.y - cam.y, world.z - cam.z);
        ps.mulPose(camRot);
        ps.scale(-0.025f, -0.025f, 0.025f);
        Matrix4f mat = ps.last().pose();
        float x = -font.width(text) / 2.0f;
        font.drawInBatch(text, x, 0f, color, true, mat, buffer, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        ps.popPose();
    }

    private static void line(PoseStack.Pose pose, VertexConsumer vc, Vec3 a, Vec3 b, int argb) {
        int al = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int bl = argb & 0xFF;
        float nx = (float) (b.x - a.x);
        float ny = (float) (b.y - a.y);
        float nz = (float) (b.z - a.z);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0e-5f) {
            return;
        }
        nx /= len;
        ny /= len;
        nz /= len;
        vc.vertex(pose.pose(), (float) a.x, (float) a.y, (float) a.z)
                .color(r, g, bl, al).normal(pose.normal(), nx, ny, nz).endVertex();
        vc.vertex(pose.pose(), (float) b.x, (float) b.y, (float) b.z)
                .color(r, g, bl, al).normal(pose.normal(), nx, ny, nz).endVertex();
    }
}
