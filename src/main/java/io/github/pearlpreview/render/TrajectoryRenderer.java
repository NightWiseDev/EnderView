package io.github.pearlpreview.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pearlpreview.PearlPreview;
import io.github.pearlpreview.config.Settings;
import io.github.pearlpreview.trajectory.Impact;
import io.github.pearlpreview.trajectory.Prediction;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TrajectoryRenderer {
    private static final RenderStateDataKey<Frame> FRAME_KEY = RenderStateDataKey.create(() -> PearlPreview.MOD_ID);
    private static final Identifier WHITE_TEXTURE =
            Identifier.fromNamespaceAndPath(PearlPreview.MOD_ID, "textures/preview.png");
    private static final double SURFACE_OFFSET = 0.018F;
    private static final double MIN_MARKER_DEPTH = 0.24;
    private static final long START_TIME = System.nanoTime();

    /** Everything needed to draw, prepared during extraction. */
    record Frame(Prediction prediction, double[] lengths, int color, float opacity, float width,
                 boolean showMarker, boolean showLanding, FormattedCharSequence label, double pulseStart) {}

    private final ImpactMarker.Pulse pulse = new ImpactMarker.Pulse();
    private Prediction lastPrediction;
    private Settings lastSettings;
    private String lastLanguage;
    private Frame frame;

    public void extract(LevelExtractionContext context, Prediction prediction, Settings settings, String language) {
        if (prediction != lastPrediction || settings != lastSettings || !language.equals(lastLanguage)) {
            lastPrediction = prediction;
            lastSettings = settings;
            lastLanguage = language;
            frame = createFrame(prediction, settings, language);
        }
        ((FabricRenderState) context.levelState()).setData(FRAME_KEY, frame);
    }

    public void submit(LevelRenderContext context) {
        Frame current = ((FabricRenderState) context.levelState()).getData(FRAME_KEY);
        if (current == null || IrisCompat.isShadowPass()) {
            return;
        }
        int windowHeight = Minecraft.getInstance().getWindow().getHeight();
        if (windowHeight < 1) {
            return;
        }
        var cameraState = context.levelState().cameraRenderState;
        Vec3 camera = cameraState.pos;
        Quaternionf orientation = cameraState.orientation;
        Vec3 forward = rotate(orientation, 0, 0, -1);
        Vec3 right = rotate(orientation, 1, 0, 0);
        // World units covered by one pixel at depth 1
        double pixelScale = 2.0 / (windowHeight * cameraState.projectionMatrix.m11());
        double seconds = seconds();

        // Iris maps the emissive entity pipeline. The vanilla color pipeline keeps the gradient unlit.
        boolean textured = IrisCompat.isShaderPackActive();
        var renderType = textured ? RenderTypes.entityTranslucentEmissive(WHITE_TEXTURE) : RenderTypes.debugQuads();
        PoseStack pose = new PoseStack();

        context.submitNodeCollector().submitCustomGeometry(pose, renderType, (transform, buffer) ->
                Ribbon.draw(new Mesh(buffer, transform, textured), current, camera, forward, right, pixelScale, seconds));

        if (current.showLanding() && current.prediction().landing() != null) {
            context.submitNodeCollector().submitCustomGeometry(pose, renderType, (transform, buffer) ->
                    LandingHighlight.draw(new Mesh(buffer, transform, textured), current, camera));
        }

        Impact impact = current.prediction().impact();
        if (impact == null || (!current.showMarker() && current.label() == null)) {
            return;
        }
        // Entities have no hit face, so the marker faces the camera instead
        Vec3 normal = impact.face() == null
                ? camera.subtract(impact.position()).normalize()
                : Vec3.atLowerCornerOf(impact.face().getUnitVec3i());
        if (normal.lengthSqr() < 0.5) {
            return;
        }
        Vec3 center = impact.position().add(normal.scale(SURFACE_OFFSET)).subtract(camera);
        if (center.dot(forward) <= MIN_MARKER_DEPTH) {
            return;
        }
        double radius = ImpactMarker.radius(center);

        if (current.showMarker()) {
            context.submitNodeCollector().submitCustomGeometry(pose, renderType, (transform, buffer) ->
                    ImpactMarker.draw(new Mesh(buffer, transform, textured), current, center, normal,
                            radius, seconds - current.pulseStart()));
        }
        if (current.label() != null) {
            ImpactLabel.submit(context, current.label(), center, normal, radius,
                    orientation, right, rotate(orientation, 0, 1, 0));
        }
    }

    private Frame createFrame(Prediction prediction, Settings settings, String language) {
        Impact impact = prediction == null ? null : prediction.impact();
        double pulseStart = pulse.update(impact, seconds());
        if (prediction == null || prediction.size() < 2) {
            return null;
        }
        return new Frame(prediction, cumulativeLengths(prediction), settings.color, settings.opacity / 100.0F,
                settings.thickness, settings.showImpact, settings.showLanding,
                ImpactLabel.create(impact, settings, language), pulseStart);
    }

    private static double[] cumulativeLengths(Prediction path) {
        double[] lengths = new double[path.size()];
        for (int i = 1; i < lengths.length; i++) {
            lengths[i] = lengths[i - 1] + path.point(i - 1).distanceTo(path.point(i));
        }
        return lengths;
    }

    private static Vec3 rotate(Quaternionf orientation, float x, float y, float z) {
        return new Vec3(orientation.transform(new Vector3f(x, y, z)));
    }

    private static double seconds() {
        return (System.nanoTime() - START_TIME) / 1_000_000_000.0;
    }
}
