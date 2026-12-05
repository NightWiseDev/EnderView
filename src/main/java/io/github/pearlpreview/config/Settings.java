package io.github.pearlpreview.config;

/** User options. Field names are the keys in pearl_preview.json. */
public final class Settings {
    public static final int DEFAULT_COLOR = 0xC5A3FF;
    public static final int MIN_OPACITY = 5;
    public static final int MAX_OPACITY = 100;
    public static final int MIN_THICKNESS = 1;
    public static final int MAX_THICKNESS = 8;
    public static final int MIN_RANGE = 16;
    public static final int MAX_RANGE = 256;

    public boolean enabled = true;
    public int color = DEFAULT_COLOR;
    public int opacity = 65;
    public int thickness = 2;
    public boolean showImpact = true;
    public boolean showLanding = true;
    public boolean showDistance = true;
    public boolean showTime = false;
    public int range = 96;
    public boolean holdToShow = false;

    public Settings copy() {
        Settings copy = new Settings();
        copy.enabled = enabled;
        copy.color = color;
        copy.opacity = opacity;
        copy.thickness = thickness;
        copy.showImpact = showImpact;
        copy.showLanding = showLanding;
        copy.showDistance = showDistance;
        copy.showTime = showTime;
        copy.range = range;
        copy.holdToShow = holdToShow;
        return copy;
    }

    /** Brings hand-edited values back into the allowed ranges. */
    void clamp() {
        if (color < 0 || color > 0xFFFFFF) {
            color = DEFAULT_COLOR;
        }
        opacity = Math.clamp(opacity, MIN_OPACITY, MAX_OPACITY);
        thickness = Math.clamp(thickness, MIN_THICKNESS, MAX_THICKNESS);
        range = Math.clamp(range, MIN_RANGE, MAX_RANGE);
    }
}
