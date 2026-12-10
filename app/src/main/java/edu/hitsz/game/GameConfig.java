package edu.hitsz.game;

import android.content.res.AssetManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** 从 assets/config 加载通用和难度参数，在创建英雄机和工厂前完成初始化。 */
public final class GameConfig {
    private static volatile GameConfig instance;

    private final Properties general;
    private final Map<Difficulty, Properties> difficultySettings = new EnumMap<>(Difficulty.class);

    private GameConfig(AssetManager assets) {
        general = load(assets, "general");
        for (Difficulty difficulty : Difficulty.values()) {
            difficultySettings.put(difficulty, load(assets, difficulty.key));
        }
    }

    static synchronized void init(AssetManager assets) {
        if (instance == null) instance = new GameConfig(assets);
    }

    public static int getValue(String key) {
        return read(instance.general, key);
    }

    public static int getValue(Difficulty difficulty, String key) {
        return read(instance.difficultySettings.get(difficulty), key);
    }

    private static Properties load(AssetManager assets, String name) {
        String path = "config/" + name + ".properties";
        try (InputStream input = assets.open(path)) {
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read " + path, error);
        }
    }

    private static int read(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Missing config key: " + key);
        return Integer.parseInt(value.trim());
    }
}
