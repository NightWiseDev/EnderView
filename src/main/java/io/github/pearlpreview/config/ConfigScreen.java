package io.github.pearlpreview.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

public final class ConfigScreen extends Screen {
    private static final Pattern HEX_COLOR = Pattern.compile("#?[0-9A-Fa-f]{6}");

    private static final int MAX_COLUMN_WIDTH = 156;
    private static final int ROW_HEIGHT = 24;
    private static final int WIDGET_HEIGHT = 20;
    private static final int GAP = 8;
    private static final int COLOR_BOX_WIDTH = 70;

    private static final int TITLE_COLOR = 0xFFF4EEFF;
    private static final int LABEL_COLOR = 0xFFECE5F8;
    private static final int INPUT_COLOR = 0xFFE0D7F2;
    private static final int ERROR_COLOR = 0xFFFFA4A4;

    private final Screen parent;
    private final ModConfig config;
    private Settings draft;
    private EditBox colorBox;
    private Button applyButton;
    private Component error;

    private int columnWidth;
    private int left;
    private int right;
    private int top;

    public ConfigScreen(Screen parent, ModConfig config) {
        super(Component.translatable("pearl_preview.settings.title"));
        this.parent = parent;
        this.config = config;
        this.draft = config.settings().copy();
    }

    @Override
    protected void init() {
        columnWidth = Math.min(MAX_COLUMN_WIDTH, (width - 28) / 2);
        left = (width - columnWidth * 2 - GAP) / 2;
        right = left + columnWidth + GAP;
        top = Math.max(34, (height - 152) / 2);

        // Keep whatever was typed when the window is resized
        String colorText = colorBox == null ? String.format(Locale.ROOT, "#%06X", draft.color) : colorBox.getValue();

        addToggle("enabled", left, row(0), () -> draft.enabled, value -> draft.enabled = value);
        addToggle("hold", right, row(0), () -> draft.holdToShow, value -> draft.holdToShow = value);

        addColorBox(colorText);
        addSlider("opacity", right, row(1), Settings.MIN_OPACITY, Settings.MAX_OPACITY,
                draft.opacity, value -> draft.opacity = value);

        addSlider("thickness", left, row(2), Settings.MIN_THICKNESS, Settings.MAX_THICKNESS,
                draft.thickness, value -> draft.thickness = value);
        addSlider("range", right, row(2), Settings.MIN_RANGE, Settings.MAX_RANGE,
                draft.range, value -> draft.range = value);

        addToggle("impact", left, row(3), () -> draft.showImpact, value -> draft.showImpact = value);
        addToggle("distance", right, row(3), () -> draft.showDistance, value -> draft.showDistance = value);

        addToggle("time", left, row(4), () -> draft.showTime, value -> draft.showTime = value);
        addToggle("landing", right, row(4), () -> draft.showLanding, value -> draft.showLanding = value);

        addFooter(row(5) + 9);
        onColorChanged(colorText);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, top - 23, TITLE_COLOR);

        int labelY = row(1) + 6;
        graphics.fill(left + 2, labelY, left + 11, labelY + 9, 0xFF000000 | draft.color);
        graphics.text(font, label("color"), left + 16, labelY, LABEL_COLOR);

        if (error != null) {
            graphics.centeredText(font, error, width / 2, row(5) - 2, ERROR_COLOR);
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int row(int index) {
        return top + ROW_HEIGHT * index;
    }

    private void addColorBox(String text) {
        colorBox = new EditBox(font, left + columnWidth - COLOR_BOX_WIDTH, row(1),
                COLOR_BOX_WIDTH, WIDGET_HEIGHT, label("color"));
        colorBox.setMaxLength(7);
        colorBox.setTooltip(Tooltip.create(label("color_hint")));
        colorBox.setValue(text);
        colorBox.setResponder(this::onColorChanged);
        addRenderableWidget(colorBox);
    }

    private void addToggle(String name, int x, int y, BooleanSupplier getter, Consumer<Boolean> setter) {
        addRenderableWidget(Button.builder(toggleText(name, getter.getAsBoolean()), button -> {
            setter.accept(!getter.getAsBoolean());
            button.setMessage(toggleText(name, getter.getAsBoolean()));
        }).bounds(x, y, columnWidth, WIDGET_HEIGHT).build());
    }

    private void addSlider(String name, int x, int y, int min, int max, int value, IntConsumer setter) {
        addRenderableWidget(new IntSlider(x, y, columnWidth, name, min, max, value, setter));
    }

    private void addFooter(int y) {
        int buttonWidth = (columnWidth * 2 - GAP) / 3;
        addFooterButton(label("reset"), 0, y, buttonWidth, this::resetToDefaults);
        addFooterButton(Component.translatable("gui.cancel"), 1, y, buttonWidth, this::onClose);
        applyButton = addFooterButton(label("apply"), 2, y, buttonWidth, this::apply);
    }

    private Button addFooterButton(Component text, int index, int y, int buttonWidth, Runnable action) {
        return addRenderableWidget(Button.builder(text, button -> action.run())
                .bounds(left + (buttonWidth + GAP) * index, y, buttonWidth, WIDGET_HEIGHT)
                .build());
    }

    private void resetToDefaults() {
        draft = new Settings();
        error = null;
        colorBox = null;
        rebuildWidgets();
    }

    private void apply() {
        if (config.save(draft)) {
            onClose();
        } else {
            error = label("save_error");
        }
    }

    private void onColorChanged(String text) {
        boolean valid = HEX_COLOR.matcher(text).matches();
        colorBox.setTextColor(valid ? INPUT_COLOR : ERROR_COLOR);
        applyButton.active = valid;
        if (valid) {
            draft.color = Integer.parseInt(text.replace("#", ""), 16);
        }
    }

    private static Component label(String name) {
        return Component.translatable("pearl_preview.settings." + name);
    }

    private static Component toggleText(String name, boolean on) {
        return Component.translatable("pearl_preview.settings.toggle_value", label(name),
                Component.translatable(on ? "options.on" : "options.off"));
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String name;
        private final int min;
        private final int max;
        private final IntConsumer setter;

        IntSlider(int x, int y, int width, String name, int min, int max, int initial, IntConsumer setter) {
            super(x, y, width, WIDGET_HEIGHT, Component.empty(), (double) (initial - min) / (max - min));
            this.name = name;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private int intValue() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("pearl_preview.settings." + name, intValue()));
        }

        @Override
        protected void applyValue() {
            setter.accept(intValue());
        }
    }
}
