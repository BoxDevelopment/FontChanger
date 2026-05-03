package com.box.fontchanger.hud;

import com.box.fontchanger.config.ModSettings;
import com.box.fontchanger.font.FontManager;

public final class HudTextFeature {
    public static boolean GLOBALLY_ENABLED = true;
    public static String FONT_FAMILY = "Minecraft";
    public static float FONT_SCALE = 1.0f;

    private HudTextFeature() {
    }

    public static void initialize() {
        FontManager.initialize();
        ModSettings.load();
    }

    public static boolean isGloballyEnabled() {
        return GLOBALLY_ENABLED;
    }

    public static void setGloballyEnabled(boolean enabled) {
        GLOBALLY_ENABLED = enabled;
    }
}
