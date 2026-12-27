package com.avery.abatchcmd.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 負責將 BatchConfig 與常用範本讀寫至 config/abatchcmd.json。
 */
public final class PresetStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path configPath;

    public PresetStore(Path configDir) {
        this.configPath = configDir.resolve("abatchcmd.json");
    }

    public BatchConfig load() {
        if (!Files.exists(configPath)) {
            BatchConfig defaults = new BatchConfig();
            defaults.getPresets().add(new PresetEntry(
                "範例建築材料",
                "/give @s minecraft:deepslate_bricks 159\n/give @s minecraft:white_concrete 212\n/give @s minecraft:glass 160\n/give @s minecraft:sea_lantern 6"
            ));
            save(defaults);
            return defaults;
        }
        try {
            String json = Files.readString(configPath, StandardCharsets.UTF_8);
            BatchConfig loaded = GSON.fromJson(json, BatchConfig.class);
            if (loaded == null) {
                loaded = new BatchConfig();
            }
            loaded.sanitize();
            return loaded;
        } catch (IOException | RuntimeException ex) {
            return new BatchConfig();
        }
    }

    public void save(BatchConfig config) {
        if (config == null) {
            return;
        }
        config.sanitize();
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // 寫入失敗時避免中斷客戶端運作
        }
    }

    public Path getConfigPath() {
        return configPath;
    }
}
