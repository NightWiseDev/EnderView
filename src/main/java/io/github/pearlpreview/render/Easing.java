package io.github.pearlpreview.render;

final class Easing {
    private Easing() {}

    static double smoothstep(double t) {
        t = Math.clamp(t, 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }
}
