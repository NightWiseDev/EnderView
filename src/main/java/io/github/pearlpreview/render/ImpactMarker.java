package io.github.pearlpreview.render;

import io.github.pearlpreview.trajectory.Impact;
import net.minecraft.world.phys.Vec3;

/** A diamond between two open arcs, lying flat against the surface that gets hit. */
final class ImpactMarker {
    private static final double PULSE_SECONDS = 0.42;
    private static final double MOVE_THRESHOLD_SQUARED = 0.16;
    private static final int ARC_STEPS = 20;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);

    private final Mesh mesh;
    private final Vec3 center;
    private final Vec3 normal;
    private final Vec3 tangent;
    private final Vec3 bitangent;

    private ImpactMarker(Mesh mesh, Vec3 center, Vec3 normal) {
        this.mesh = mesh;
        this.center = center;
        this.normal = normal;
        this.tangent = normal.cross(Math.abs(normal.y) > 0.9 ? EAST : UP).normalize();
        this.bitangent = normal.cross(tangent);
    }

    static double radius(Vec3 center) {
        return Math.clamp(0.22 + center.length() * 0.012, 0.24, 0.66);
    }

    static void draw(Mesh mesh, TrajectoryRenderer.Frame frame, Vec3 center, Vec3 normal, double radius, double age) {
        new ImpactMarker(mesh, center, normal).drawShape(frame, radius, age);
    }

    private void drawShape(TrajectoryRenderer.Frame frame, double radius, double age) {
        double reaction = Math.max(0, 1.0 - age / PULSE_SECONDS);
        double recoil = 0.19 * Math.sin(Math.PI * reaction) * reaction;
        double spread = radius * (1 + recoil);
        float alpha = frame.opacity() * (0.88F + (float) reaction * 0.10F);

        int arcColor = Colors.lighten(frame.color(), 0.42);
        arc(spread, -0.70, 2.02, arcColor, alpha);
        arc(spread, 2.64, 1.79, arcColor, alpha * 0.82F);

        // A faint larger diamond works as a glow behind the bright one
        Vec3 crest = center.add(normal.scale(0.003));
        double size = radius * 0.27;
        diamond(crest, size * 1.45, frame.color(), alpha * 0.18F);
        diamond(crest.add(normal.scale(0.002)), size, Colors.lighten(frame.color(), 0.65), alpha);
    }

    private void arc(double radius, double start, double sweep, int color, float alpha) {
        double halfWidth = radius * 0.12;
        Vec3 previous = direction(start);
        for (int step = 1; step <= ARC_STEPS; step++) {
            double progress = (double) step / ARC_STEPS;
            Vec3 next = direction(start + sweep * progress);
            float from = alpha * taper(progress - 1.0 / ARC_STEPS);
            float to = alpha * taper(progress);
            band(previous, next, radius - halfWidth, radius, color, 0, 0, from, to);
            band(previous, next, radius, radius + halfWidth, color, from, to, 0, 0);
            previous = next;
        }
    }

    private void band(Vec3 from, Vec3 to, double inner, double outer, int color,
                      float innerFrom, float innerTo, float outerFrom, float outerTo) {
        mesh.vertex(center, from, inner, color, innerFrom, normal, 0);
        mesh.vertex(center, to, inner, color, innerTo, normal, 1);
        mesh.vertex(center, to, outer, color, outerTo, normal, 2);
        mesh.vertex(center, from, outer, color, outerFrom, normal, 3);
    }

    private void diamond(Vec3 middle, double size, int color, float alpha) {
        mesh.vertex(middle, tangent, size, color, alpha, normal, 0);
        mesh.vertex(middle, bitangent, size, color, alpha, normal, 1);
        mesh.vertex(middle, tangent, -size, color, alpha, normal, 2);
        mesh.vertex(middle, bitangent, -size, color, alpha, normal, 3);
    }

    private Vec3 direction(double angle) {
        return tangent.scale(Math.cos(angle)).add(bitangent.scale(Math.sin(angle)));
    }

    private static float taper(double progress) {
        return (float) (Easing.smoothstep(progress * 7) * Easing.smoothstep((1 - progress) * 7));
    }

    /** Decides when the marker should replay its "snap" animation. */
    static final class Pulse {
        private Impact anchor;
        private double startTime;

        double update(Impact impact, double now) {
            if (impact == null) {
                anchor = null;
            } else if (anchor == null || impact.face() != anchor.face() || movedFar(impact, now)) {
                anchor = impact;
                startTime = now;
            }
            return startTime;
        }

        private boolean movedFar(Impact impact, double now) {
            return now - startTime >= PULSE_SECONDS
                    && impact.position().distanceToSqr(anchor.position()) > MOVE_THRESHOLD_SQUARED;
        }
    }
}
