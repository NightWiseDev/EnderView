package io.github.pearlpreview;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.pearlpreview.config.ConfigScreen;
import io.github.pearlpreview.config.ModConfig;
import io.github.pearlpreview.config.Settings;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class Keybinds {
    private final ModConfig config;
    private final KeyMapping toggleKey;
    private final KeyMapping holdKey;
    private final KeyMapping settingsKey;
    private boolean toggleWasDown;

    Keybinds(ModConfig config) {
        this.config = config;

        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(PearlPreview.MOD_ID, "controls"));
        toggleKey = register(category, "toggle", InputConstants.KEY_H);
        holdKey = register(category, "hold", InputConstants.KEY_G);
        settingsKey = register(category, "settings", InputConstants.KEY_J);

        registerTitleScreenShortcut();
    }

    boolean isHoldKeyDown() {
        return holdKey.isDown();
    }

    void tick(Minecraft client) {
        // Queued clicks are always consumed so they don't fire later, after a screen closes
        boolean togglePressed = consumeClicks(toggleKey);
        boolean settingsPressed = consumeClicks(settingsKey);
        consumeClicks(holdKey);

        boolean justToggled = togglePressed && !toggleWasDown;
        toggleWasDown = toggleKey.isDown();

        if (client.player == null || client.gui.screen() != null || !client.isWindowActive()) {
            return;
        }
        if (settingsPressed) {
            client.gui.setScreen(new ConfigScreen(null, config));
        } else if (justToggled) {
            togglePreview(client);
        }
    }

    private void togglePreview(Minecraft client) {
        Settings changed = config.settings().copy();
        changed.enabled = !changed.enabled;

        String message;
        if (!config.save(changed)) {
            message = "pearl_preview.settings.save_error";
        } else if (changed.enabled) {
            message = "pearl_preview.status.enabled";
        } else {
            message = "pearl_preview.status.disabled";
        }
        client.gui.hud.setOverlayMessage(Component.translatable(message), false);
    }

    // The settings key should also work on the title screen
    private void registerTitleScreenShortcut() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen)) {
                return;
            }
            ScreenKeyboardEvents.allowKeyPress(screen).register((title, event) -> {
                if (!settingsKey.matches(event)) {
                    return true;
                }
                client.gui.setScreen(new ConfigScreen(title, config));
                return false;
            });
        });
    }

    private static KeyMapping register(KeyMapping.Category category, String name, int key) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.pearl_preview." + name, InputConstants.Type.KEYBOARD, key, category));
    }

    private static boolean consumeClicks(KeyMapping key) {
        boolean clicked = false;
        while (key.consumeClick()) {
            clicked = true;
        }
        return clicked;
    }
}
