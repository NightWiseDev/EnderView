package io.github.pearlpreview.render;

final class Colors {
    private Colors() {}

    /** Mixes an RGB color towards white. */
    static int lighten(int color, double amount) {
        int red = mix(color >> 16 & 255, amount);
        int green = mix(color >> 8 & 255, amount);
        int blue = mix(color & 255, amount);
        return red << 16 | green << 8 | blue;
    }

    private static int mix(int channel, double amount) {
        return (int) Math.round(channel + (255 - channel) * amount);
    }
}
