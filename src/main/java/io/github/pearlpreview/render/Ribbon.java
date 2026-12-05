package io.github.pearlpreview.render;

import io.github.pearlpreview.trajectory.Prediction;
import net.minecraft.world.phys.Vec3;

/** The flight path: a camera-facing strip with soft edges and a pulse running along it. */
final class Ribbon {
    private static final double NEAR_CLIP = 0.075;
    private static final double SEGMENT_LENGTH = 0.45;
    private static final int MAX_SEGMENTS = 8;
    private static final double PULSE_PERIOD_SECONDS = 1.85;
    private static final double PULSE_HALF_LENGTH = 0.115;

    // Positions across the ribbon (in half-widths) and the opacity at each
    private static final double[] OFFSETS = {-1, -0.48, -0.19, 0.19, 0.48, 1};
    private static final float[] FEATHER = {0, 0.29F, 1, 1, 0.29F, 0};

    private record Point(Vec3 center, Vec3 side, double width, float alpha, int highlight) {}

    private final Mesh mesh;
    private final TrajectoryRenderer.Frame frame;
    private final Vec3 forward;
    private final double pixelScale;
    private final double pulsePosition;

    private Ribbon(Mesh mesh, TrajectoryRenderer.Frame frame, Vec3 forward, double pixelScale, double seconds) {
        this.mesh = mesh;
        this.frame = frame;
        this.forward = forward;
        this.pixelScale = pixelScale;
        // Starts and ends slightly off the path so the pulse fades in and out
        this.pulsePosition = (seconds / PULSE_PERIOD_SECONDS % 1.0) * 1.34 - 0.17;
    }

    static void draw(Mesh mesh, TrajectoryRenderer.Frame frame, Vec3 camera, Vec3 forward, Vec3 right,
                     double pixelScale, double seconds) {
        new Ribbon(mesh, frame, forward, pixelScale, seconds).drawPath(camera, right);
    }

    private void drawPath(Vec3 camera, Vec3 right) {
        Prediction path = frame.prediction();
        Vec3 start = path.point(0).subtract(camera);
        Vec3 startSide = sideVector(path.point(1).subtract(path.point(0)), right);

        for (int i = 1; i < path.size(); i++) {
            Vec3 end = path.point(i).subtract(camera);
            Vec3 tangent = path.point(Math.min(i + 1, path.size() - 1)).subtract(path.point(i - 1));
            Vec3 endSide = sideVector(tangent, startSide);
            drawSegment(i, start, end, startSide, endSide);
            start = end;
            startSide = endSide;
        }
    }

    private void drawSegment(int index, Vec3 start, Vec3 end, Vec3 startSide, Vec3 endSide) {
        double startDepth = start.dot(forward);
        double endDepth = end.dot(forward);
        if (Math.max(startDepth, endDepth) < NEAR_CLIP) {
            return;
        }
        // Cut off whatever is behind the camera
        double from = startDepth < NEAR_CLIP ? (NEAR_CLIP - startDepth) / (endDepth - startDepth) : 0;
        double to = endDepth < NEAR_CLIP ? (NEAR_CLIP - startDepth) / (endDepth - startDepth) : 1;

        double distance = frame.lengths()[index - 1];
        double length = frame.lengths()[index] - distance;
        double totalLength = frame.lengths()[frame.lengths().length - 1];
        int steps = Math.clamp((int) Math.ceil(length / SEGMENT_LENGTH), 1, MAX_SEGMENTS);

        Point previous = point(start.lerp(end, from), startSide.lerp(endSide, from),
                (distance + length * from) / totalLength);
        for (int step = 1; step <= steps; step++) {
            double t = from + (to - from) * step / steps;
            Point next = point(start.lerp(end, t), startSide.lerp(endSide, t), (distance + length * t) / totalLength);
            drawStrip(previous, next);
            previous = next;
        }
    }

    private Vec3 sideVector(Vec3 tangent, Vec3 previous) {
        Vec3 side = forward.cross(tangent);
        if (side.lengthSqr() < 1.0e-8) {
            return previous;
        }
        side = side.normalize();
        // Avoid the ribbon twisting over itself
        return side.dot(previous) < 0 ? side.scale(-1) : side;
    }

    private Point point(Vec3 center, Vec3 side, double progress) {
        double depth = center.dot(forward);
        double nearFade = Easing.smoothstep((depth - 0.18) / 1.72);
        double pulse = Easing.smoothstep(1.0 - Math.abs(progress - pulsePosition) / PULSE_HALF_LENGTH);
        double width = pixelScale * depth * frame.width() * (1.42 - 0.30 * progress + 0.24 * pulse);
        float alpha = (float) (frame.opacity() * nearFade * (0.92 - 0.22 * progress + 0.32 * pulse));
        return new Point(center, side, width, alpha, Colors.lighten(frame.color(), 0.34 + 0.39 * pulse));
    }

    private void drawStrip(Point start, Point end) {
        if (start.alpha() < 0.004F && end.alpha() < 0.004F) {
            return;
        }
        for (int band = 0; band < OFFSETS.length - 1; band++) {
            vertex(start, band, 0);
            vertex(end, band, 1);
            vertex(end, band + 1, 2);
            vertex(start, band + 1, 3);
        }
    }

    private void vertex(Point point, int band, int corner) {
        int color = FEATHER[band] == 1 ? point.highlight() : frame.color();
        mesh.vertex(point.center(), point.side(), point.width() * OFFSETS[band], color,
                point.alpha() * FEATHER[band], forward.scale(-1), corner);
    }
}
