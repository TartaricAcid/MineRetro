package com.github.tartaricacid.mineretro.config;

import com.github.tartaricacid.mineretro.Mineretro;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GameCatalog {
    private static final Gson GSON = new Gson();
    private static final Map<String, CoreDefinition> CORES = new LinkedHashMap<>();
    private static final Map<String, GameDefinition> GAMES = new LinkedHashMap<>();

    private GameCatalog() {
    }

    public static synchronized void reload() {
        CORES.clear();
        GAMES.clear();
        readCores();
        readGames();
        Mineretro.LOGGER.info("Loaded {} core definitions and {} game definitions", CORES.size(), GAMES.size());
    }

    public static synchronized CoreDefinition core(String id) {
        return CORES.get(id);
    }

    public static synchronized GameDefinition game(String id) {
        return GAMES.get(id);
    }

    public static synchronized Collection<String> gameIds() {
        return List.copyOf(GAMES.keySet());
    }

    public static synchronized Collection<String> coreIds() { return List.copyOf(CORES.keySet()); }

    private static void readCores() {
        try (Reader reader = Files.newBufferedReader(GameConfig.CORES_PATH, StandardCharsets.UTF_8)) {
            CoreDefinition[] definitions = GSON.fromJson(reader, CoreDefinition[].class);
            if (definitions != null) for (CoreDefinition definition : definitions) if (definition != null && !definition.id.isBlank()) CORES.put(definition.id, definition);
        } catch (IOException | JsonParseException exception) { Mineretro.LOGGER.error("Unable to read MineRetro cores", exception); }
    }

    private static void readGames() {
        try (Reader reader = Files.newBufferedReader(GameConfig.GAMES_PATH, StandardCharsets.UTF_8)) {
            GameDefinition[] definitions = GSON.fromJson(reader, GameDefinition[].class);
            if (definitions != null) for (GameDefinition definition : definitions) if (definition != null && !definition.id.isBlank()) GAMES.put(definition.id, definition);
        } catch (IOException | JsonParseException exception) { Mineretro.LOGGER.error("Unable to read MineRetro games", exception); }
    }

    private static <T> void readDefinitions(Path directory, Class<T> type, Map<String, T> target) {
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (var files = Files.list(directory)) {
            files.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .forEach(path -> readDefinition(path, type, target));
        } catch (IOException e) {
            Mineretro.LOGGER.error("Unable to scan MineRetro definitions in {}", directory, e);
        }
    }

    private static <T> void readDefinition(Path path, Class<T> type, Map<String, T> target) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            T definition = GSON.fromJson(reader, type);
            if (definition instanceof CoreDefinition core) {
                if (core.id == null || core.id.isBlank()) {
                    core.id = stripExtension(path.getFileName().toString());
                }
                if (core.path == null) {
                    core.path = "";
                }
                if (core.options == null) {
                    core.options = new LinkedHashMap<>();
                }
                target.put(core.id, definition);
            } else if (definition instanceof GameDefinition game) {
                if (game.id == null || game.id.isBlank()) {
                    game.id = stripExtension(path.getFileName().toString());
                }
                if (game.title == null || game.title.isBlank()) {
                    game.title = game.id;
                }
                if (game.cores == null) game.cores = new java.util.ArrayList<>();
                if (game.rom == null) {
                    game.rom = "";
                }
                target.put(game.id, definition);
            }
        } catch (IOException | JsonParseException e) {
            Mineretro.LOGGER.error("Unable to read MineRetro definition {}", path, e);
        }
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }
}
