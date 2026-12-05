package io.github.pearlpreview;

import io.github.pearlpreview.config.ModConfig;
import io.github.pearlpreview.config.Settings;
import io.github.pearlpreview.render.TrajectoryRenderer;
import io.github.pearlpreview.trajectory.Launch;
import io.github.pearlpreview.trajectory.Prediction;
import io.github.pearlpreview.trajectory.TrajectorySimulator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;

public final class PearlPreview implements ClientModInitializer {
    public static final String MOD_ID = "pearl_preview";

    private static final long SIMULATION_INTERVAL_NANOS = 1_000_000_000L / 60;
    private static final ModConfig CONFIG =
            new ModConfig(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));

    private final TrajectorySimulator simulator = new TrajectorySimulator();
    private final TrajectoryRenderer renderer = new TrajectoryRenderer();
    private Keybinds keybinds;

    private ClientLevel level;
    private LocalPlayer player;
    private Prediction prediction;

    // What the current prediction was calculated from
    private Launch lastLaunch;
    private int lastRange;
    private long lastTick;
    private long lastSimulationTime;
    private long tick;

    public static ModConfig config() {
        return CONFIG;
    }

    @Override
    public void onInitializeClient() {
        keybinds = new Keybinds(CONFIG);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tick++;
            keybinds.tick(client);
        });
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, newLevel) -> reset());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        LevelExtractionEvents.END_EXTRACTION.register(this::onExtract);
        LevelRenderEvents.COLLECT_SUBMITS.register(renderer::submit);
    }

    private void onExtract(LevelExtractionContext context) {
        Minecraft client = Minecraft.getInstance();
        Settings settings = CONFIG.settings();

        if (shouldShow(client, context, settings)) {
            updatePrediction(client.player, context, settings.range);
        } else {
            reset();
        }
        renderer.extract(context, prediction, settings, client.options.languageCode);
    }

    private boolean shouldShow(Minecraft client, LevelExtractionContext context, Settings settings) {
        LocalPlayer current = client.player;
        if (!settings.enabled || (settings.holdToShow && !keybinds.isHoldKeyDown())) {
            return false;
        }
        if (current == null || !current.isAlive() || current.isSpectator()) {
            return false;
        }
        if (client.getCameraEntity() != current || client.level != context.level()) {
            return false;
        }
        if (client.gui.screen() != null || client.gui.overlay() != null || client.gui.hud.isHidden()) {
            return false;
        }
        return current.getMainHandItem().is(Items.ENDER_PEARL) || current.getOffhandItem().is(Items.ENDER_PEARL);
    }

    private void updatePrediction(LocalPlayer current, LevelExtractionContext context, int range) {
        if (player != current || level != context.level()) {
            reset();
            player = current;
            level = context.level();
        }

        long now = System.nanoTime();
        if (prediction != null && now - lastSimulationTime < SIMULATION_INTERVAL_NANOS) {
            return;
        }
        lastSimulationTime = now;

        Launch launch = Launch.from(current, context.levelState().worldPartialTicks);
        // An identical throw within the same tick gives the same result, so keep the old one
        if (prediction != null && tick == lastTick && range == lastRange && launch.equals(lastLaunch)) {
            return;
        }
        prediction = simulator.simulate(level, current, launch, range);
        lastLaunch = launch;
        lastRange = range;
        lastTick = tick;
    }

    private void reset() {
        level = null;
        player = null;
        prediction = null;
        lastLaunch = null;
    }
}
