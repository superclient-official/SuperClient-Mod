package org.superclient.superClient.client.modules;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared world-to-screen projection and 2D line drawing helpers for ESP, Tracers and Nametags.
 *
 * <p>Projection uses the exact projection matrix and camera rotation Minecraft used to render
 * the world this frame (captured in {@code PerspectiveProjectionMatrixBufferMixin}), so FOV
 * modifiers such as sprinting/flying and view bobbing are accounted for automatically.</p>
 */
public final class RenderUtils {
    private static final double NEAR_PLANE = 0.05;
    private static final double SCREEN_MARGIN = 4.0;
    private static final int[][] BOX_EDGES = {
            {0, 1}, {1, 3}, {3, 2}, {2, 0},
            {4, 5}, {5, 7}, {7, 6}, {6, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private static final Matrix4f LEVEL_PROJECTION = new Matrix4f();
    private static boolean hasLevelProjection = false;

    private RenderUtils() {}

    /** Called by the mixin with the world projection matrix right before it is uploaded. */
    public static void captureProjection(Matrix4f matrix) {
        LEVEL_PROJECTION.set(matrix);
        hasLevelProjection = true;
    }

    public static final class Projection {
        public final double minX;
        public final double minY;
        public final double maxX;
        public final double maxY;
        /** Clipped 3D edges as {x1, y1, x2, y2} in screen space. */
        public final List<double[]> segments;
        /** True when the entity was placed at the screen edge via the off-screen fallback. */
        public final boolean offscreen;

        Projection(double minX, double minY, double maxX, double maxY, List<double[]> segments, boolean offscreen) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
            this.segments = segments;
            this.offscreen = offscreen;
        }

        public double centerX() { return (minX + maxX) / 2.0; }
        public double centerY() { return (minY + maxY) / 2.0; }
    }

    public static Projection projectEntity(Entity entity, float partialTick) {
        return projectEntity(entity, partialTick, true);
    }

    public static Projection projectEntity(Entity entity, float partialTick, boolean clampToScreen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.getWindow() == null) return null;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        Matrix4f viewRotation = viewRotation(camera);
        Matrix4f projection = getProjection(mc);

        double lerpX = entity.xo + (entity.getX() - entity.xo) * partialTick;
        double lerpY = entity.yo + (entity.getY() - entity.yo) * partialTick;
        double lerpZ = entity.zo + (entity.getZ() - entity.zo) * partialTick;
        double hw = entity.getBbWidth() / 2.0;
        double height = entity.getBbHeight();
        double minX = lerpX - hw, maxX = lerpX + hw;
        double minY = lerpY, maxY = lerpY + height;
        double minZ = lerpZ - hw, maxZ = lerpZ + hw;
        double[][] world = {
                {minX, minY, minZ}, {maxX, minY, minZ}, {minX, minY, maxZ}, {maxX, minY, maxZ},
                {minX, maxY, minZ}, {maxX, maxY, minZ}, {minX, maxY, maxZ}, {maxX, maxY, maxZ}
        };

        // View space: x right, y up, z forward (positive towards what the camera looks at).
        double[][] view = new double[8][3];
        for (int i = 0; i < 8; i++) {
            view[i] = toView(viewRotation, camPos, world[i][0], world[i][1], world[i][2]);
        }

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        double[] centerView = toView(viewRotation, camPos, lerpX, lerpY + height / 2.0, lerpZ);

        List<double[]> rawSegments = new ArrayList<>();
        double rawMinX = Double.POSITIVE_INFINITY, rawMinY = Double.POSITIVE_INFINITY;
        double rawMaxX = Double.NEGATIVE_INFINITY, rawMaxY = Double.NEGATIVE_INFINITY;
        boolean anyPoint = false;

        for (int[] edge : BOX_EDGES) {
            double[] a = view[edge[0]];
            double[] b = view[edge[1]];
            double ax = a[0], ay = a[1], az = a[2];
            double bx = b[0], by = b[1], bz = b[2];
            boolean aFront = az > NEAR_PLANE;
            boolean bFront = bz > NEAR_PLANE;
            if (!aFront && !bFront) continue;
            if (!aFront) {
                double t = (NEAR_PLANE - az) / (bz - az);
                ax += (bx - ax) * t;
                ay += (by - ay) * t;
                az = NEAR_PLANE;
            } else if (!bFront) {
                double t = (NEAR_PLANE - bz) / (az - bz);
                bx += (ax - bx) * t;
                by += (ay - by) * t;
                bz = NEAR_PLANE;
            }
            double[] pa = projectView(projection, ax, ay, az, screenW, screenH);
            double[] pb = projectView(projection, bx, by, bz, screenW, screenH);
            double pax = pa[0], pay = pa[1], pbx = pb[0], pby = pb[1];
            rawSegments.add(new double[]{pax, pay, pbx, pby});
            rawMinX = Math.min(rawMinX, Math.min(pax, pbx));
            rawMaxX = Math.max(rawMaxX, Math.max(pax, pbx));
            rawMinY = Math.min(rawMinY, Math.min(pay, pby));
            rawMaxY = Math.max(rawMaxY, Math.max(pay, pby));
            anyPoint = true;
        }

        if (!clampToScreen) {
            if (!anyPoint) return null;
            return new Projection(rawMinX, rawMinY, rawMaxX, rawMaxY, rawSegments, false);
        }

        boolean overlapsScreen = anyPoint
                && rawMaxX >= SCREEN_MARGIN && rawMinX <= screenW - SCREEN_MARGIN
                && rawMaxY >= SCREEN_MARGIN && rawMinY <= screenH - SCREEN_MARGIN;

        if (!overlapsScreen) {
            return offscreenProjection(entity, centerView, projection, screenW, screenH);
        }

        double clampedMinX = clamp(rawMinX, SCREEN_MARGIN, screenW - SCREEN_MARGIN);
        double clampedMaxX = clamp(rawMaxX, SCREEN_MARGIN, screenW - SCREEN_MARGIN);
        double clampedMinY = clamp(rawMinY, SCREEN_MARGIN, screenH - SCREEN_MARGIN);
        double clampedMaxY = clamp(rawMaxY, SCREEN_MARGIN, screenH - SCREEN_MARGIN);
        if (clampedMaxX - clampedMinX < 1.0 || clampedMaxY - clampedMinY < 1.0) {
            return offscreenProjection(entity, centerView, projection, screenW, screenH);
        }

        List<double[]> segments = new ArrayList<>(rawSegments.size());
        for (double[] seg : rawSegments) {
            segments.add(new double[]{
                    clamp(seg[0], SCREEN_MARGIN, screenW - SCREEN_MARGIN),
                    clamp(seg[1], SCREEN_MARGIN, screenH - SCREEN_MARGIN),
                    clamp(seg[2], SCREEN_MARGIN, screenW - SCREEN_MARGIN),
                    clamp(seg[3], SCREEN_MARGIN, screenH - SCREEN_MARGIN)
            });
        }
        return new Projection(clampedMinX, clampedMinY, clampedMaxX, clampedMaxY, segments, false);
    }

    private static Projection offscreenProjection(Entity entity, double[] centerView, Matrix4f projection,
                                                  int screenW, int screenH) {
        double vx = centerView[0], vy = centerView[1], vz = centerView[2];
        double dist = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (dist < 1.0E-4) dist = 1.0E-4;

        double focal = projection.m11() * (screenH / 2.0);
        double maxBoxW = Math.max(8.0, screenW - 2.0 * SCREEN_MARGIN - 4.0);
        double maxBoxH = Math.max(8.0, screenH - 2.0 * SCREEN_MARGIN - 4.0);
        double boxW = Math.min(clamp((entity.getBbWidth() / dist) * focal, 18.0, 140.0), maxBoxW);
        double boxH = Math.min(clamp((entity.getBbHeight() / dist) * focal, 28.0, 260.0), maxBoxH);

        double halfW = screenW / 2.0;
        double halfH = screenH / 2.0;
        double[] dirPoint = directionPoint(projection, vx, vy, vz, screenW, screenH);
        double[] center = rayToRect(dirPoint[0], dirPoint[1], halfW, halfH,
                SCREEN_MARGIN + boxW / 2.0, SCREEN_MARGIN + boxH / 2.0,
                screenW - SCREEN_MARGIN - boxW / 2.0, screenH - SCREEN_MARGIN - boxH / 2.0);
        double centerX = center[0];
        double centerY = center[1];

        double minX = centerX - boxW / 2.0;
        double maxX = centerX + boxW / 2.0;
        double minY = centerY - boxH / 2.0;
        double maxY = centerY + boxH / 2.0;
        List<double[]> segments = new ArrayList<>(4);
        segments.add(new double[]{minX, minY, maxX, minY});
        segments.add(new double[]{maxX, minY, maxX, maxY});
        segments.add(new double[]{maxX, maxY, minX, maxY});
        segments.add(new double[]{minX, maxY, minX, minY});
        return new Projection(minX, minY, maxX, maxY, segments, true);
    }

    /**
     * Projects an arbitrary world-space point to screen coordinates {x, y}.
     * Returns null if the point is behind the camera.
     */
    public static double[] projectPoint(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.getWindow() == null) return null;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        Matrix4f viewRotation = viewRotation(camera);
        Matrix4f projection = getProjection(mc);
        double[] view = toView(viewRotation, camPos, x, y, z);
        if (view[2] <= NEAR_PLANE) return null;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        return projectView(projection, view[0], view[1], view[2], screenW, screenH);
    }

    /**
     * Screen-space point {x, y} a tracer should point at for the given entity.
     * On-screen entities use their projected center; off-screen and behind-the-camera
     * entities are placed where the ray from the screen center toward them leaves the screen.
     */
    public static double[] tracerTarget(Entity entity, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.getWindow() == null) return null;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        Matrix4f viewRotation = viewRotation(camera);
        Matrix4f projection = getProjection(mc);

        double cx = entity.xo + (entity.getX() - entity.xo) * partialTick;
        double cy = entity.yo + (entity.getY() - entity.yo) * partialTick + entity.getBbHeight() / 2.0;
        double cz = entity.zo + (entity.getZ() - entity.zo) * partialTick;
        double[] view = toView(viewRotation, camPos, cx, cy, cz);

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        double halfW = screenW / 2.0;
        double halfH = screenH / 2.0;

        Vector4f clip = new Vector4f((float) view[0], (float) view[1], (float) -view[2], 1.0f).mul(projection);
        double px;
        double py;
        if (clip.w > NEAR_PLANE) {
            double invW = 1.0 / clip.w;
            px = ((clip.x * invW) * 0.5 + 0.5) * screenW;
            py = (0.5 - (clip.y * invW) * 0.5) * screenH;
            if (px >= SCREEN_MARGIN && px <= screenW - SCREEN_MARGIN
                    && py >= SCREEN_MARGIN && py <= screenH - SCREEN_MARGIN) {
                return new double[]{px, py};
            }
        } else {
            double w = Math.abs(clip.w) < 1.0E-4 ? -1.0E-4 : clip.w;
            double sx = ((clip.x / w) * 0.5 + 0.5) * screenW;
            double sy = (0.5 - (clip.y / w) * 0.5) * screenH;
            // Mirror behind-camera points across the screen center so the tracer points
            // to the side the entity is actually on.
            px = screenW - sx;
            py = screenH - sy;
        }
        return rayToRect(px, py, halfW, halfH,
                SCREEN_MARGIN, SCREEN_MARGIN, screenW - SCREEN_MARGIN, screenH - SCREEN_MARGIN);
    }

    /**
     * Draws a smooth, anti-aliased line of the given thickness. The line is rendered
     * as a rotated quad with feathered edges so it stays crisp at any angle. Ends are
     * butt-capped at the exact endpoints so lines meeting at a corner do not overlap
     * or stick out past it.
     */
    public static void drawLine(GuiGraphics graphics, double x1, double y1, double x2, double y2,
                                int thickness, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) return;
        int t = Math.max(1, thickness);
        double angle = Math.atan2(dy, dx);

        // Local quad: x from 0..len, y from 0..t+2 (1px feather on each side of a solid t px core).
        int xEnd = (int) Math.ceil(length);
        int transparent = color & 0x00FFFFFF;

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x1, (float) y1);
        pose.rotate((float) angle);
        pose.translate(0.0f, -(t / 2.0f + 1.0f));

        graphics.fill(0, 1, xEnd, t + 1, color);
        graphics.fillGradient(0, 0, xEnd, 1, transparent, color);
        graphics.fillGradient(0, t + 1, xEnd, t + 2, color, transparent);

        pose.popMatrix();
    }

    /**
     * Draws a rectangle outline with clean, non-overlapping corners. Horizontal edges
     * cover the corners; vertical edges run between them.
     */
    public static void drawRectOutline(GuiGraphics graphics, double x1, double y1, double x2, double y2,
                                       int thickness, int color) {
        int t = Math.max(1, thickness);
        double half = t / 2.0;
        drawLine(graphics, x1 - half, y1, x2 + half, y1, t, color);
        drawLine(graphics, x1 - half, y2, x2 + half, y2, t, color);
        if (y2 - y1 >= 2.0 * t) {
            drawLine(graphics, x1, y1 + t, x1, y2 - t, t, color);
            drawLine(graphics, x2, y1 + t, x2, y2 - t, t, color);
        }
    }

    /**
     * Draws one L-shaped corner made of two non-overlapping arms.
     * dx/dy are +1 or -1 and point inward from the corner.
     */
    public static void drawCorner(GuiGraphics graphics, double cornerX, double cornerY,
                                  double dx, double dy, double length,
                                  int thickness, int color) {
        int t = Math.max(1, thickness);
        double half = t / 2.0;
        drawLine(graphics, cornerX - dx * half, cornerY, cornerX + dx * length, cornerY, t, color);
        if (length >= t) {
            drawLine(graphics, cornerX, cornerY + dy * t, cornerX, cornerY + dy * length, t, color);
        }
    }

    /**
     * Clips a 2D line segment against a rectangle (Liang-Barsky).
     * Returns {x1, y1, x2, y2} or null if the segment is completely outside.
     */
    public static double[] clipSegment(double x1, double y1, double x2, double y2,
                                       double minX, double minY, double maxX, double maxY) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double t0 = 0.0;
        double t1 = 1.0;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {x1 - minX, maxX - x1, y1 - minY, maxY - y1};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0.0) {
                if (q[i] < 0.0) return null;
            } else {
                double r = q[i] / p[i];
                if (p[i] < 0.0) {
                    if (r > t1) return null;
                    if (r > t0) t0 = r;
                } else {
                    if (r < t0) return null;
                    if (r < t1) t1 = r;
                }
            }
        }
        return new double[]{x1 + t0 * dx, y1 + t0 * dy, x1 + t1 * dx, y1 + t1 * dy};
    }

    public static void drawClippedLine(GuiGraphics graphics, double x1, double y1, double x2, double y2,
                                       int thickness, int color, int screenW, int screenH) {
        double[] seg = clipSegment(x1, y1, x2, y2, 0.0, 0.0, screenW, screenH);
        if (seg == null) return;
        drawLine(graphics, seg[0], seg[1], seg[2], seg[3], thickness, color);
    }

    // ------------------------------------------------------------------
    // Projection helpers
    // ------------------------------------------------------------------

    private static Matrix4f viewRotation(Camera camera) {
        Quaternionf conjugated = new Quaternionf(camera.rotation()).conjugate();
        return new Matrix4f().rotation(conjugated);
    }

    private static Matrix4f getProjection(Minecraft mc) {
        if (hasLevelProjection) return LEVEL_PROJECTION;
        return mc.gameRenderer.getProjectionMatrix(mc.options.fov().get());
    }

    /** World position -> view space {right, up, forward}. */
    private static double[] toView(Matrix4f viewRotation, Vec3 camPos, double x, double y, double z) {
        Vector4f v = new Vector4f((float) (x - camPos.x), (float) (y - camPos.y), (float) (z - camPos.z), 1.0f);
        v.mul(viewRotation);
        return new double[]{v.x, v.y, -v.z};
    }

    /** View space point (in front of the near plane) -> screen coordinates {x, y}. */
    private static double[] projectView(Matrix4f projection, double vx, double vy, double vz,
                                        int screenW, int screenH) {
        Vector4f clip = new Vector4f((float) vx, (float) vy, (float) -vz, 1.0f).mul(projection);
        double invW = 1.0 / clip.w;
        double ndcX = clip.x * invW;
        double ndcY = clip.y * invW;
        return new double[]{(ndcX * 0.5 + 0.5) * screenW, (0.5 - ndcY * 0.5) * screenH};
    }

    /**
     * Projects a view-space point even if it is behind the camera, returning a screen-space
     * point whose direction from the screen center matches where the entity is.
     */
    private static double[] directionPoint(Matrix4f projection, double vx, double vy, double vz,
                                           int screenW, int screenH) {
        Vector4f clip = new Vector4f((float) vx, (float) vy, (float) -vz, 1.0f).mul(projection);
        if (clip.w > NEAR_PLANE) {
            double invW = 1.0 / clip.w;
            return new double[]{((clip.x * invW) * 0.5 + 0.5) * screenW, (0.5 - (clip.y * invW) * 0.5) * screenH};
        }
        double w = clip.w;
        if (Math.abs(w) < 1.0E-4) w = -1.0E-4;
        double sx = ((clip.x / w) * 0.5 + 0.5) * screenW;
        double sy = (0.5 - (clip.y / w) * 0.5) * screenH;
        return new double[]{screenW - sx, screenH - sy};
    }

    /** Intersects the ray from the screen center through (px, py) with the given rectangle. */
    private static double[] rayToRect(double px, double py, double halfW, double halfH,
                                      double minX, double minY, double maxX, double maxY) {
        double rx = px - halfW;
        double ry = py - halfH;
        if (Math.abs(rx) < 1.0E-6 && Math.abs(ry) < 1.0E-6) {
            return new double[]{maxX, halfH};
        }
        double scale = Double.POSITIVE_INFINITY;
        if (Math.abs(rx) > 1.0E-9) {
            double boundX = rx > 0 ? maxX - halfW : minX - halfW;
            scale = Math.min(scale, boundX / rx);
        }
        if (Math.abs(ry) > 1.0E-9) {
            double boundY = ry > 0 ? maxY - halfH : minY - halfH;
            scale = Math.min(scale, boundY / ry);
        }
        if (!Double.isFinite(scale) || scale <= 0.0) {
            return new double[]{clamp(px, minX, maxX), clamp(py, minY, maxY)};
        }
        return new double[]{halfW + rx * scale, halfH + ry * scale};
    }

    private static double clamp(double value, double min, double max) {
        if (max < min) return (min + max) / 2.0;
        return Math.max(min, Math.min(max, value));
    }
}
