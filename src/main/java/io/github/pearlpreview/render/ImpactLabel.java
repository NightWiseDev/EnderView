package io.github.pearlpreview.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pearlpreview.config.Settings;
import io.github.pearlpreview.trajectory.Impact;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.text.NumberFormat;
import java.util.Locale;

/** Distance and flight time shown next to the marker. */
final class ImpactLabel {
    private static final double TICKS_PER_SECOND = 20.0;
    private static final int TEXT_COLOR = 0xFFF4EEFF;
    private static final int BACKGROUND_COLOR = 0x80241833;

    private ImpactLabel() {}

    /** Returns null if there is nothing to show. */
    static FormattedCharSequence create(Impact impact, Settings settings, String language) {
        if (impact == null || (!settings.showDistance && !settings.showTime)) {
            return null;
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.replace('_', '-')));
        format.setMinimumFractionDigits(1);
        format.setMaximumFractionDigits(1);

        Component distance = Component.translatable("pearl_preview.impact.distance", format.format(impact.distance()));
        Component time = Component.translatable("pearl_preview.impact.time",
                format.format(impact.ticks() / TICKS_PER_SECOND));

        Component text;
        if (settings.showDistance && settings.showTime) {
            text = Component.translatable("pearl_preview.impact.both", distance, time);
        } else {
            text = settings.showDistance ? distance : time;
        }
        return text.getVisualOrderText();
    }

    static void submit(LevelRenderContext context, FormattedCharSequence label, Vec3 markerCenter, Vec3 normal,
                       double markerRadius, Quaternionf orientation, Vec3 right, Vec3 up) {
        Vec3 anchor = markerCenter.add(normal.scale(0.052))
                .add(right.scale(markerRadius * 0.83))
                .add(up.scale(markerRadius * 0.93));
        // Grows with distance to stay readable
        float scale = (float) Math.clamp(anchor.length() * 0.00255, 0.012, 0.07);

        PoseStack pose = new PoseStack();
        pose.translate(anchor.x, anchor.y, anchor.z);
        pose.rotate(orientation);
        pose.scale(scale, -scale, scale);
        context.submitNodeCollector().submitText(pose, 0, -4, label, false, Font.DisplayMode.NORMAL,
                LightCoordsUtil.FULL_BRIGHT, TEXT_COLOR, BACKGROUND_COLOR, 0);
    }
}
