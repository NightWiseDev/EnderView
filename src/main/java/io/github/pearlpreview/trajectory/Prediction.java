package io.github.pearlpreview.trajectory;

import net.minecraft.world.phys.Vec3;

public final class Prediction {
    private final Vec3[] points;
    private final Impact impact;

    private final Landing landing;

    Prediction(Vec3[] points, Impact impact, Landing landing) {
        this.points = points;
        this.impact = impact;
        this.landing = landing;
    }

    public int size() {
        return points.length;
    }

    public Vec3 point(int index) {
        return points[index];
    }

    /** Null if nothing is hit within range. */
    public Impact impact() {
        return impact;
    }

    /** Null if nothing is hit or there is no ground to land on. */
    public Landing landing() {
        return landing;
    }
}
