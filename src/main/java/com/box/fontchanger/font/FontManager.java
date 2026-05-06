package com.box.fontchanger.font;

import com.box.fontchanger.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

import java.awt.Font;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class FontManager {
    private static final String MINECRAFT = "Minecraft";
    private static final int MAX_CACHED_RENDERERS = 512;
    private static final float DEFAULT_HUD_FONT_SIZE = 10.0f;

    private static final Map<String, FontEntry> CUSTOM_FONT_MAP = new ConcurrentHashMap<String, FontEntry>();
    private static final Map<String, Font> BASE_FONT_CACHE = new ConcurrentHashMap<String, Font>();
    private static final Map<String, RavenFontRenderer> FONT_CACHE = new LinkedHashMap<String, RavenFontRenderer>(16, 0.75f, true);

    private FontManager() {
    }

    public static void initialize() {
        ensureFontFolderExists();
        refreshCustomFonts();
    }

    public static String[] getHudFontOptions() {
        ensureFontFolderExists();
        refreshCustomFonts();
        List<String> options = new ArrayList<String>(CUSTOM_FONT_MAP.size() + 1);
        options.add(MINECRAFT);
        options.addAll(new ArrayList<String>(CUSTOM_FONT_MAP.keySet()));
        Collections.sort(options.subList(1, options.size()), String.CASE_INSENSITIVE_ORDER);
        return options.toArray(new String[0]);
    }

    public static String resolveHudFontName(String requestedName) {
        if (requestedName == null) {
            return null;
        }
        String candidate = requestedName.trim();
        if (candidate.isEmpty()) {
            return null;
        }

        String[] options = getHudFontOptions();
        for (String option : options) {
            if (option.equalsIgnoreCase(candidate)) {
                return option;
            }
        }
        return null;
    }

    public static RavenFontRenderer getHudRenderer(String family, float scale) {
        float safeScale = Math.max(0.5f, Math.min(2.0f, scale));
        return getRenderer(family, DEFAULT_HUD_FONT_SIZE * safeScale);
    }

    public static boolean isMinecraftFont(String family) {
        return family == null || MINECRAFT.equalsIgnoreCase(family);
    }

    public static RavenFontRenderer getHudRendererIfLoaded(String family, float scale) {
        if (family == null || isMinecraftFont(family)) {
            return null;
        }

        FontEntry entry = findLoadedFontEntry(family);
        if (entry == null) {
            return null;
        }

        float safeScale = Math.max(0.5f, Math.min(2.0f, scale));
        float safeFontSize = Math.max(1.0f, DEFAULT_HUD_FONT_SIZE * safeScale);
        final FontEntry finalEntry = entry;
        String key = entry.displayName + "#" + quantizeForCacheKey(safeFontSize) + "#" + getUiScale();
        return getCachedRenderer(key, new Supplier<RavenFontRenderer>() {
            @Override
            public RavenFontRenderer get() {
                Font baseFont = BASE_FONT_CACHE.computeIfAbsent(finalEntry.file.getAbsolutePath(), FontManager::loadBaseFont);
                if (baseFont == null) {
                    Main.LOG.warn("Failed to load font '{}'.", finalEntry.file.getAbsolutePath());
                    return null;
                }
                return new GlyphFontRenderer(baseFont.deriveFont(safeFontSize), true);
            }
        });
    }

    public static synchronized void refreshCustomFonts() {
        ensureFontFolderExists();
        CUSTOM_FONT_MAP.clear();

        File[] files = getFontFolder().listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
                continue;
            }
            String display = name.substring(0, name.lastIndexOf('.'));
            CUSTOM_FONT_MAP.put(display, new FontEntry(display, file));
        }
    }

    private static RavenFontRenderer getRenderer(String family, float fontSize) {
        float safeFontSize = Math.max(1.0f, fontSize);
        if (family == null || isMinecraftFont(family)) {
            return getMinecraftRenderer(safeFontSize);
        }

        FontEntry entry = CUSTOM_FONT_MAP.get(family);
        if (entry == null) {
            refreshCustomFonts();
            entry = CUSTOM_FONT_MAP.get(family);
        }
        if (entry == null) {
            return getMinecraftRenderer(safeFontSize);
        }

        final FontEntry finalEntry = entry;
        String key = family + "#" + quantizeForCacheKey(safeFontSize) + "#" + getUiScale();
        return getCachedRenderer(key, new Supplier<RavenFontRenderer>() {
            @Override
            public RavenFontRenderer get() {
                Font baseFont = BASE_FONT_CACHE.computeIfAbsent(finalEntry.file.getAbsolutePath(), FontManager::loadBaseFont);
                if (baseFont == null) {
                    Main.LOG.warn("Failed to load font '{}', falling back to Minecraft font.", finalEntry.file.getAbsolutePath());
                    return getMinecraftRenderer(safeFontSize);
                }
                return new GlyphFontRenderer(baseFont.deriveFont(safeFontSize), true);
            }
        });
    }

    private static FontEntry findLoadedFontEntry(String family) {
        FontEntry direct = CUSTOM_FONT_MAP.get(family);
        if (direct != null) {
            return direct;
        }

        for (Map.Entry<String, FontEntry> entry : CUSTOM_FONT_MAP.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(family)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static RavenFontRenderer getMinecraftRenderer(float fontSize) {
        float vanillaHeight = Math.max(1.0f, Minecraft.getMinecraft().fontRendererObj.FONT_HEIGHT);
        float scale = Math.max(0.5f, Math.min(2.0f, fontSize / vanillaHeight));
        String key = MINECRAFT + "#" + quantizeForCacheKey(scale);
        return getCachedRenderer(key, new Supplier<RavenFontRenderer>() {
            @Override
            public RavenFontRenderer get() {
                return new MinecraftFontAdapter(Minecraft.getMinecraft().fontRendererObj, scale);
            }
        });
    }

    private static Font loadBaseFont(String absolutePath) {
        File fontFile = new File(absolutePath);
        try (FileInputStream inputStream = new FileInputStream(fontFile)) {
            return Font.createFont(Font.TRUETYPE_FONT, inputStream);
        } catch (Exception first) {
            try (FileInputStream inputStream = new FileInputStream(fontFile)) {
                return Font.createFont(Font.TYPE1_FONT, inputStream);
            } catch (Exception second) {
                Main.LOG.error("Unable to parse font file '{}'.", absolutePath, second);
                return null;
            }
        }
    }

    private static int getUiScale() {
        try {
            return Math.max(1, new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor());
        } catch (Exception ignored) {
            return 1;
        }
    }

    private static float quantizeForCacheKey(float value) {
        return Math.round(value * 100.0f) / 100.0f;
    }

    private static synchronized RavenFontRenderer getCachedRenderer(String key, Supplier<RavenFontRenderer> rendererSupplier) {
        RavenFontRenderer renderer = FONT_CACHE.get(key);
        if (renderer != null) {
            return renderer;
        }

        renderer = rendererSupplier.get();
        if (renderer == null) {
            return null;
        }
        FONT_CACHE.put(key, renderer);
        trimFontCache();
        return renderer;
    }

    private static void trimFontCache() {
        while (FONT_CACHE.size() > MAX_CACHED_RENDERERS) {
            Iterator<Map.Entry<String, RavenFontRenderer>> iterator = FONT_CACHE.entrySet().iterator();
            if (!iterator.hasNext()) {
                return;
            }

            Map.Entry<String, RavenFontRenderer> eldestEntry = iterator.next();
            iterator.remove();
            if (eldestEntry.getValue() != null) {
                eldestEntry.getValue().destroy();
            }
        }
    }

    private static void ensureFontFolderExists() {
        File fontFolder = getFontFolder();
        if (!fontFolder.exists() && !fontFolder.mkdirs()) {
            Main.LOG.error("Failed to create font folder: {}", fontFolder.getAbsolutePath());
        }
    }

    private static File getFontFolder() {
        Minecraft minecraft = Minecraft.getMinecraft();
        File dataDir = minecraft != null && minecraft.mcDataDir != null ? minecraft.mcDataDir : new File(".");
        return new File(dataDir, Main.DATA_FOLDER_NAME + File.separator + "fonts");
    }

    private static final class FontEntry {
        private final String displayName;
        private final File file;

        private FontEntry(String displayName, File file) {
            this.displayName = displayName;
            this.file = file;
        }
    }
}
