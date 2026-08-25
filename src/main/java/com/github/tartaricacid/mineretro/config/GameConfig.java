package com.github.tartaricacid.mineretro.config;

import com.github.tartaricacid.mineretro.Mineretro;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GameConfig {
    public static final Path CONFIG_DIR_PATH = FMLPaths.CONFIGDIR.get().resolve(Mineretro.MOD_ID);
    public static final Path CORES_PATH = CONFIG_DIR_PATH.resolve("cores.json");
    public static final Path GAMES_PATH = CONFIG_DIR_PATH.resolve("games.json");
    public static final Path CORE_DIR_PATH = CONFIG_DIR_PATH.resolve("cores");
    public static final Path GAME_DIR_PATH = CONFIG_DIR_PATH.resolve("games");
    public static final Path SYSTEM_DIR_PATH = CORE_DIR_PATH;
    public static final Path SAVE_DIR_PATH = CONFIG_DIR_PATH.resolve("saves");
    public static final Path SHADERS_PATH = CONFIG_DIR_PATH.resolve("shaders.json");
    public static final Path SHADER_DIR_PATH = CONFIG_DIR_PATH.resolve("shaders");

    public static void init() {
        createDirectory(CONFIG_DIR_PATH);
        createDirectory(CORE_DIR_PATH);
        createDirectory(GAME_DIR_PATH);
        createDirectory(SAVE_DIR_PATH);
        createDirectory(SHADER_DIR_PATH);
        mergeDefaultDefinitions("/defaults/cores.json", CORES_PATH);
        mergeDefaultDefinitions("/defaults/games.json", GAMES_PATH);
        mergeDefaultDefinitions("/defaults/shaders.json", SHADERS_PATH);
        copyDefault("/defaults/shaders/scanlines.glsl", SHADER_DIR_PATH.resolve("scanlines.glsl"));
        copyDefault("/defaults/shaders/curved_corners.glsl", SHADER_DIR_PATH.resolve("curved_corners.glsl"));
        copyDefault("/defaults/shaders/dot_matrix.glsl", SHADER_DIR_PATH.resolve("dot_matrix.glsl"));
        copyDefault("/defaults/shaders/crt_phosphor.glsl", SHADER_DIR_PATH.resolve("crt_phosphor.glsl"));
        copyDefault("/defaults/shaders/lcd_grid.glsl", SHADER_DIR_PATH.resolve("lcd_grid.glsl"));
        copyDefault("/defaults/shaders/color_bleed.glsl", SHADER_DIR_PATH.resolve("color_bleed.glsl"));
    }

    public static void createDirectory(Path path) {
        if (!path.toFile().isDirectory()) {
            try {
                Files.createDirectories(path);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static Path resolvePath(String configuredPath, Path fallback) {
        if (configuredPath == null || configuredPath.isBlank()) {
            return fallback;
        }
        Path path = Paths.get(configuredPath);
        return path.isAbsolute() ? path.normalize() : CONFIG_DIR_PATH.resolve(path).normalize();
    }

    public static Path saveDirectory(UUID saveId) {
        Path directory = SAVE_DIR_PATH.resolve(saveId.toString());
        createDirectory(directory);
        return directory;
    }

    private static void copyDefault(String resource, Path target) {
        if (Files.exists(target)) return;
        try (var input = GameConfig.class.getResourceAsStream(resource)) {
            if (input != null) Files.copy(input, target);
        } catch (IOException exception) {
            Mineretro.LOGGER.error("Unable to install MineRetro default file {}", target, exception);
        }
    }

    private static void mergeDefaultDefinitions(String resource, Path target) {
        if (!Files.exists(target)) {
            copyDefault(resource, target);
            return;
        }
        try (var input = GameConfig.class.getResourceAsStream(resource)) {
            if (input == null) return;
            JsonArray current = JsonParser.parseString(Files.readString(target, StandardCharsets.UTF_8)).getAsJsonArray();
            JsonArray defaults = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray();
            Set<String> ids = new HashSet<>();
            for (JsonElement element : current) if (element.isJsonObject() && element.getAsJsonObject().has("id")) ids.add(element.getAsJsonObject().get("id").getAsString());
            boolean changed = false;
            for (JsonElement element : defaults) {
                String id = element.getAsJsonObject().get("id").getAsString();
                if (ids.add(id)) {
                    current.add(element);
                    changed = true;
                    continue;
                }
                for (JsonElement existing : current) {
                    JsonObject existingObject = existing.getAsJsonObject();
                    if (id.equals(existingObject.get("id").getAsString())) {
                        changed |= mergeMissingOptions(existingObject, element.getAsJsonObject());
                        break;
                    }
                }
            }
            if (changed) Files.writeString(target, new Gson().toJson(current) + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            Mineretro.LOGGER.error("Unable to merge MineRetro default definitions into {}", target, exception);
        }
    }

    private static boolean mergeMissingOptions(JsonObject current, JsonObject defaults) {
        if (!defaults.has("options") || !defaults.get("options").isJsonObject()) {
            return false;
        }
        JsonObject currentOptions = current.has("options") && current.get("options").isJsonObject()
                ? current.getAsJsonObject("options") : new JsonObject();
        boolean changed = false;
        for (var entry : defaults.getAsJsonObject("options").entrySet()) {
            if (!currentOptions.has(entry.getKey())) {
                currentOptions.add(entry.getKey(), entry.getValue());
                changed = true;
            }
        }
        if (changed && (!current.has("options") || current.get("options") != currentOptions)) {
            current.add("options", currentOptions);
        }
        return changed;
    }
}
