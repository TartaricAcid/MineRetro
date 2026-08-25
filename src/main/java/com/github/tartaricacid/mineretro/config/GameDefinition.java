package com.github.tartaricacid.mineretro.config;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GameDefinition {
    public String id = "";
    public String title = "";
    public List<String> cores = new ArrayList<>();
    public String rom = "";
    public int players = 1;
    public int coinKey;
    public int coinButton = -1;

    public Path resolvedRomPath() {
        return GameConfig.resolvePath(rom, GameConfig.GAME_DIR_PATH.resolve(id));
    }

    public boolean hasRom() {
        return rom != null && !rom.isBlank();
    }

    public int playerCount() {
        return Math.max(1, Math.min(players, 8));
    }

    public boolean supportsCore(String coreId) {
        return cores == null || cores.isEmpty() || cores.contains(coreId);
    }

    public boolean supportsCoinInput() {
        return (coinKey > 0 && coinKey <= 511) || (coinButton >= 0 && coinButton <= 30);
    }
}
