package io.github.pearlpreview.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads and saves {@link Settings}. */
public final class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Pearl Preview");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private Settings settings;

    public ModConfig(Path file) {
        this.file = file;
        this.settings = load();
    }

    public Settings settings() {
        return settings;
    }

    public boolean save(Settings changed) {
        Settings updated = changed.copy();
        updated.clamp();
        try {
            write(GSON.toJson(updated) + System.lineSeparator());
        } catch (IOException e) {
            LOGGER.error("Could not save {}", file, e);
            return false;
        }
        settings = updated;
        return true;
    }

    private Settings load() {
        if (Files.notExists(file)) {
            return new Settings();
        }
        try (var reader = Files.newBufferedReader(file)) {
            Settings loaded = GSON.fromJson(reader, Settings.class);
            if (loaded == null) {
                throw new JsonParseException("Expected a settings object");
            }
            loaded.clamp();
            return loaded;
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not read {}. Using default settings.", file, e);
            return new Settings();
        }
    }

    // Written to a temporary file first, so a crash can't leave a half-written config
    private void write(String json) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "pearl_preview-", ".tmp");
        try {
            Files.writeString(temporary, json);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            deleteLeftover(temporary);
        }
    }

    private static void deleteLeftover(Path temporary) {
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException e) {
            LOGGER.warn("Could not remove temporary settings {}", temporary, e);
        }
    }
}
