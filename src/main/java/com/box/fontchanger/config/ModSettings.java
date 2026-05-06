package com.box.fontchanger.config;

import com.box.fontchanger.Main;
import com.box.fontchanger.font.FontManager;
import com.box.fontchanger.hud.HudTextFeature;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

public final class ModSettings {
    private static final String KEY_GLOBAL_ENABLED = "globalEnabled";
    private static final String KEY_FONT_FAMILY = "fontFamily";
    private static final String KEY_FONT_SCALE = "fontScale";
    private static final String SETTINGS_FILENAME = "settings.properties";

    private ModSettings() {
    }

    public static void load() {
        File settingsFile = getSettingsFile();
        if (!settingsFile.exists()) {
            return;
        }

        Properties properties = new Properties();
        try (FileInputStream inputStream = new FileInputStream(settingsFile)) {
            properties.load(inputStream);
        } catch (IOException e) {
            Main.LOG.error("Failed to load settings from '{}'.", settingsFile.getAbsolutePath(), e);
            return;
        }

        String globalEnabled = properties.getProperty(KEY_GLOBAL_ENABLED);
        if (globalEnabled != null) {
            HudTextFeature.setGloballyEnabled(Boolean.parseBoolean(globalEnabled));
        }

        String fontFamily = properties.getProperty(KEY_FONT_FAMILY);
        if (fontFamily == null || fontFamily.trim().isEmpty()) {
            return;
        }

        String resolvedFont = FontManager.resolveHudFontName(fontFamily);
        if (resolvedFont == null) {
            Main.LOG.warn("Saved font '{}' was not found. Falling back to Minecraft.", fontFamily);
            HudTextFeature.FONT_FAMILY = "Minecraft";
        } else {
            HudTextFeature.FONT_FAMILY = resolvedFont;
        }

        String fontScale = properties.getProperty(KEY_FONT_SCALE);
        if (fontScale == null) {
            return;
        }

        try {
            HudTextFeature.FONT_SCALE = clampScale(Float.parseFloat(fontScale));
        } catch (NumberFormatException e) {
            Main.LOG.warn("Invalid saved font scale '{}'. Keeping default value.", fontScale);
        }
    }

    public static boolean save() {
        File settingsFile = getSettingsFile();
        File parent = settingsFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            Main.LOG.error("Failed to create settings directory '{}'.", parent.getAbsolutePath());
            return false;
        }

        Properties properties = new Properties();
        properties.setProperty(KEY_GLOBAL_ENABLED, Boolean.toString(HudTextFeature.isGloballyEnabled()));
        properties.setProperty(KEY_FONT_FAMILY, HudTextFeature.FONT_FAMILY == null ? "Minecraft" : HudTextFeature.FONT_FAMILY);
        properties.setProperty(KEY_FONT_SCALE, Float.toString(clampScale(HudTextFeature.FONT_SCALE)));

        try (FileOutputStream outputStream = new FileOutputStream(settingsFile)) {
            properties.store(outputStream, "FontChanger settings");
            return true;
        } catch (IOException e) {
            Main.LOG.error("Failed to save settings to '{}'.", settingsFile.getAbsolutePath(), e);
            return false;
        }
    }

    private static File getSettingsFile() {
        Minecraft minecraft = Minecraft.getMinecraft();
        File dataDir = minecraft != null && minecraft.mcDataDir != null ? minecraft.mcDataDir : new File(".");
        File modFolder = new File(dataDir, Main.DATA_FOLDER_NAME);
        return new File(modFolder, SETTINGS_FILENAME);
    }

    private static float clampScale(float value) {
        return Math.max(0.5f, Math.min(2.0f, value));
    }
}
