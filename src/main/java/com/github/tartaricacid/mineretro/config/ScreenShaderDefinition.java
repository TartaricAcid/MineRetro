package com.github.tartaricacid.mineretro.config;

import java.nio.file.Path;

public class ScreenShaderDefinition {
    public String id = "";
    public String title = "";
    public String fragment = "";

    public Path resolvedFragmentPath() {
        return GameConfig.resolvePath(fragment, GameConfig.SHADER_DIR_PATH.resolve(id + ".glsl"));
    }
}
