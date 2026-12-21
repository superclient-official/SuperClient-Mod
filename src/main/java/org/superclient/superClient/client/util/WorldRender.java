package org.superclient.superClient.client.util;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.AABB;
import org.superclient.superClient.client.modules.RenderUtils;

/** Draws world-space boxes through the HUD projection helpers in {@link RenderUtils}. */
public final class WorldRender {
    private static final int[][] BOX_EDGES = {
            {0, 1}, {1, 3}, {3, 2}, {2, 0},
            {4, 5}, {5, 7}, {7, 6}, {6, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private WorldRender() {}

    public static void drawBox(GuiGraphics graphics, AABB box, int color, int thickness) {
        if (graphics == null || box == null) return;
        if (net.minecraft.client.Minecraft.getInstance().getWindow() == null) return;
        int screenW = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();

        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        double[][] world = {
                {xs[0], ys[0], zs[0]}, {xs[1], ys[0], zs[0]}, {xs[0], ys[0], zs[1]}, {xs[1], ys[0], zs[1]},
                {xs[0], ys[1], zs[0]}, {xs[1], ys[1], zs[0]}, {xs[0], ys[1], zs[1]}, {xs[1], ys[1], zs[1]}
        };
        double[][] screen = new double[8][];
        for (int i = 0; i < 8; i++) {
            screen[i] = RenderUtils.projectPoint(world[i][0], world[i][1], world[i][2]);
        }
        for (int[] edge : BOX_EDGES) {
            double[] a = screen[edge[0]];
            double[] b = screen[edge[1]];
            if (a == null || b == null) continue;
            RenderUtils.drawClippedLine(graphics, a[0], a[1], b[0], b[1], thickness, color, screenW, screenH);
        }
    }
}
