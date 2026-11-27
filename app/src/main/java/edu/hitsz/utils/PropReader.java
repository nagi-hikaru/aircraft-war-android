package edu.hitsz.utils;

import android.content.res.AssetManager;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class PropReader {
    private static Properties general;
    private static Properties easy;
    private static Properties medium;
    private static Properties hell;

    private PropReader() {}

    public static synchronized void init(AssetManager assets) {
        if (easy != null) return;
        general = load(assets, "config/general.properties");
        medium = load(assets, "config/medium.properties");
        hell = load(assets, "config/hell.properties");
        easy = load(assets, "config/easy.properties");
    }

    private static Properties load(AssetManager assets, String path) {
        try (InputStream input = assets.open(path)) {
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    public static int getValue(String key) {
        return read(general, key);
    }

    public static int getValue(String mode, String key) {
        switch (mode) {
            case "easy":
                return read(easy, key);
            case "medium":
                return read(medium, key);
            case "hell":
                return read(hell, key);
            default:
                throw new IllegalArgumentException("Unsupported mode: " + mode);
        }
    }

    private static int read(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing config key: " + key);
        }
        return Integer.parseInt(value.trim());
    }
}