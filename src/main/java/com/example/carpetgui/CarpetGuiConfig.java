package com.example.carpetgui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public class CarpetGuiConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("carpetgui_favorites.json");

    private static final Set<String> FAVORITES = new LinkedHashSet<>();

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) return;
        try {
            String json = Files.readString(CONFIG_PATH);
            Type type = new TypeToken<LinkedHashSet<String>>() {}.getType();
            Set<String> loaded = GSON.fromJson(json, type);
            if (loaded != null) {
                FAVORITES.clear();
                FAVORITES.addAll(loaded);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(FAVORITES));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean isFavorite(String ruleName) {
        return FAVORITES.contains(ruleName);
    }

    public static void toggleFavorite(String ruleName) {
        if (FAVORITES.contains(ruleName)) {
            FAVORITES.remove(ruleName);
        } else {
            FAVORITES.add(ruleName);
        }
        save();
    }

    public static Set<String> getFavorites() {
        return FAVORITES;
    }
}
