package com.box.fontchanger.hud;

import com.box.fontchanger.config.ModSettings;
import com.box.fontchanger.font.FontManager;

import java.util.LinkedHashMap;
import java.util.Map;

public final class HudTextFeature {
    public static final String DEFAULT_PREFIX = "{f}";
    public static boolean GLOBALLY_ENABLED = true;
    public static String FONT_FAMILY = "Minecraft";
    public static float FONT_SCALE = 1.0f;
    private static final Map<String, String> PREFIX_FONT_MAP = new LinkedHashMap<String, String>();

    static {
        PREFIX_FONT_MAP.put(DEFAULT_PREFIX, FONT_FAMILY);
    }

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

    public static synchronized Map<String, String> getPrefixFontMappings() {
        return new LinkedHashMap<String, String>(PREFIX_FONT_MAP);
    }

    public static synchronized void setPrefixFontMappings(Map<String, String> mappings) {
        PREFIX_FONT_MAP.clear();
        if (mappings != null) {
            for (Map.Entry<String, String> entry : mappings.entrySet()) {
                String prefix = normalizePrefix(entry.getKey());
                if (prefix == null) {
                    continue;
                }
                PREFIX_FONT_MAP.put(prefix, normalizeFont(entry.getValue()));
            }
        }

        if (PREFIX_FONT_MAP.isEmpty()) {
            PREFIX_FONT_MAP.put(DEFAULT_PREFIX, normalizeFont(FONT_FAMILY));
        }

        FONT_FAMILY = PREFIX_FONT_MAP.get(DEFAULT_PREFIX) == null ? normalizeFont(FONT_FAMILY) : PREFIX_FONT_MAP.get(DEFAULT_PREFIX);
        if (!PREFIX_FONT_MAP.containsKey(DEFAULT_PREFIX)) {
            PREFIX_FONT_MAP.put(DEFAULT_PREFIX, FONT_FAMILY);
        }
    }

    public static synchronized void setFontForPrefix(String prefix, String fontFamily) {
        String normalizedPrefix = normalizePrefix(prefix);
        if (normalizedPrefix == null) {
            return;
        }
        PREFIX_FONT_MAP.put(normalizedPrefix, normalizeFont(fontFamily));
        if (DEFAULT_PREFIX.equals(normalizedPrefix)) {
            FONT_FAMILY = PREFIX_FONT_MAP.get(normalizedPrefix);
        }
    }

    public static synchronized FontPrefixMatch findPrefixMatch(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }

        String bestPrefix = null;
        String bestFont = null;
        for (Map.Entry<String, String> entry : PREFIX_FONT_MAP.entrySet()) {
            String prefix = entry.getKey();
            if (text.startsWith(prefix) && (bestPrefix == null || prefix.length() > bestPrefix.length())) {
                bestPrefix = prefix;
                bestFont = entry.getValue();
            }
        }

        if (bestPrefix == null) {
            return null;
        }
        return new FontPrefixMatch(bestPrefix, bestFont, text.substring(bestPrefix.length()));
    }

    public static final class FontPrefixMatch {
        public final String prefix;
        public final String fontFamily;
        public final String strippedText;

        private FontPrefixMatch(String prefix, String fontFamily, String strippedText) {
            this.prefix = prefix;
            this.fontFamily = fontFamily;
            this.strippedText = strippedText;
        }
    }

    private static String normalizePrefix(String prefix) {
        if (prefix == null) {
            return null;
        }
        String trimmed = prefix.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalizeFont(String fontFamily) {
        return fontFamily == null || fontFamily.trim().isEmpty() ? "Minecraft" : fontFamily;
    }
}
