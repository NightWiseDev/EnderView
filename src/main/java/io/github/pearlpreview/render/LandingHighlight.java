package io.github.pearlpreview.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Frames the block you will stand on and raises a soft glow from it, visible from far away. */
final class LandingHighlight {
    private static final double LIFT = 0.012;
    private static final double BORDER = 0.09;
    private static final double GLOW_HEIGHT = 1.1;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private LandingHighlight() {}

    static void draw(Mesh mesh, TrajectoryRenderer.Frame frame, Vec3 camera) {
        AABB surface = frame.prediction().landing().surface();
        double y = surface.maxY + LIFT - camera.y;
        double x0 = surface.minX - camera.x;
        double x1 = surface.maxX - camera.x;
        double z0 = surface.minZ - camera.z;
        double z1 = surface.maxZ - camera.z;
        // Stays clearly visible even with a faint trajectory
        float strength = 0.55F + 0.45F * frame.opacity();
        int color = frame.color();
        int bright = Colors.lighten(color, 0.45);
        double border = Math.min(BORDER, Math.min(x1 - x0, z1 - z0) / 2);

        flat(mesh, x0, z0, x1, z1, y, color, 0.38F * strength);
        flat(mesh, x0, z0, x1, z0 + border, y + 0.002, bright, strength);
        flat(mesh, x0, z1 - border, x1, z1, y + 0.002, bright, strength);
        flat(mesh, x0, z0 + border, x0 + border, z1 - border, y + 0.002, bright, strength);
        flat(mesh, x1 - border, z0 + border, x1, z1 - border, y + 0.002, bright, strength);

        float glow = 0.45F * strength;
        wall(mesh, x0, z0, x1, z0, y, color, glow);
        wall(mesh, x1, z0, x1, z1, y, color, glow);
        wall(mesh, x1, z1, x0, z1, y, color, glow);
        wall(mesh, x0, z1, x0, z0, y, color, glow);
    }

    private static void flat(Mesh mesh, double x0, double z0, double x1, double z1, double y, int color, float alpha) {
        point(mesh, x0, y, z0, color, alpha, 0);
        point(mesh, x0, y, z1, color, alpha, 1);
        point(mesh, x1, y, z1, color, alpha, 2);
        point(mesh, x1, y, z0, color, alpha, 3);
    }

    private static void wall(Mesh mesh, double x0, double z0, double x1, double z1, double y, int color, float alpha) {
        point(mesh, x0, y, z0, color, alpha, 0);
        point(mesh, x1, y, z1, color, alpha, 1);
        point(mesh, x1, y + GLOW_HEIGHT, z1, color, 0, 2);
        point(mesh, x0, y + GLOW_HEIGHT, z0, color, 0, 3);
    }

    private static void point(Mesh mesh, double x, double y, double z, int color, float alpha, int corner) {
        mesh.vertex(new Vec3(x, y, z), Vec3.ZERO, 0, color, alpha, UP, corner);
    }
}
