package com.github.tartaricacid.mineretro.config;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class CoreDefinition {
    public String id = "";
    public String path = "";
    public boolean supportsNoGame;
    public Map<String, String> options = new LinkedHashMap<>();

    public Path resolvedPath() {
        return GameConfig.resolvePath(path, GameConfig.CORE_DIR_PATH.resolve(id));
    }
}
