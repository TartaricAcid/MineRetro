package com.github.tartaricacid.mineretro.config;

import com.github.tartaricacid.mineretro.Mineretro;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ScreenShaderCatalog {
    private static final int MAX_FRAGMENT_SIZE = 65_536;
    private static final Gson GSON = new Gson();
    private static final Map<String, ScreenShaderDefinition> SHADERS = new LinkedHashMap<>();

    private ScreenShaderCatalog() {
    }

    public static synchronized void reload() {
        SHADERS.clear();
        try {
            ScreenShaderDefinition[] definitions = GSON.fromJson(Files.readString(GameConfig.SHADERS_PATH, StandardCharsets.UTF_8), ScreenShaderDefinition[].class);
            if (definitions != null) for (ScreenShaderDefinition definition : definitions) {
                if (definition != null && definition.id != null && !definition.id.isBlank()) SHADERS.put(definition.id, definition);
            }
        } catch (IOException | JsonParseException exception) {
            Mineretro.LOGGER.error("Unable to read MineRetro screen shader definitions", exception);
        }
    }

    public static synchronized Collection<String> ids() {
        return List.copyOf(SHADERS.keySet());
    }

    public static synchronized String fragment(String id) {
        ScreenShaderDefinition definition = SHADERS.get(id);
        if (definition == null) return null;
        try {
            String source = Files.readString(definition.resolvedFragmentPath(), StandardCharsets.UTF_8);
            return source.length() <= MAX_FRAGMENT_SIZE ? source : null;
        } catch (IOException exception) {
            Mineretro.LOGGER.error("Unable to read MineRetro screen shader {}", id, exception);
            return null;
        }
    }
}
