package com.box.fontchanger.font;

import com.box.fontchanger.hud.HudTextFeature;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;

public final class HookedFontRenderer extends FontRenderer {
    private static final ThreadLocal<Boolean> RENDERING_CUSTOM_TEXT = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };

    private final FontRenderer vanillaRenderer;

    public HookedFontRenderer(GameSettings gameSettings, ResourceLocation location, TextureManager textureManager, boolean unicode, FontRenderer vanillaRenderer) {
        super(gameSettings, location, textureManager, unicode);
        this.vanillaRenderer = vanillaRenderer;
    }

    @Override
    public int drawString(String text, float x, float y, int color, boolean dropShadow) {
        if (text == null || text.isEmpty()) {
            return drawVanilla(text, x, y, color, dropShadow);
        }

        if (!shouldUseCustomFont(text)) {
            return drawVanilla(text, x, y, color, dropShadow);
        }

        HudTextFeature.FontPrefixMatch match = HudTextFeature.findPrefixMatch(text);
        if (match == null || FontManager.isMinecraftFont(match.fontFamily)) {
            return drawVanilla(text, x, y, color, dropShadow);
        }

        RENDERING_CUSTOM_TEXT.set(Boolean.TRUE);
        try {
            RavenFontRenderer renderer = FontManager.getHudRenderer(match.fontFamily, HudTextFeature.FONT_SCALE);
            return renderer.drawString(match.strippedText, x, y, color, dropShadow);
        } finally {
            RENDERING_CUSTOM_TEXT.set(Boolean.FALSE);
        }
    }

    @Override
    public int drawString(String text, int x, int y, int color) {
        return drawString(text, (float) x, (float) y, color, false);
    }

    @Override
    public int drawStringWithShadow(String text, float x, float y, int color) {
        return drawString(text, x, y, color, true);
    }

    @Override
    public int getStringWidth(String text) {
        if (text == null || text.isEmpty()) {
            return drawVanillaWidth(text);
        }

        if (shouldUseCustomFont(text)) {
            HudTextFeature.FontPrefixMatch match = HudTextFeature.findPrefixMatch(text);
            if (match != null && !FontManager.isMinecraftFont(match.fontFamily)) {
                RavenFontRenderer renderer = FontManager.getHudRenderer(match.fontFamily, HudTextFeature.FONT_SCALE);
                return renderer.getStringWidth(match.strippedText);
            }
        }

        return drawVanillaWidth(text);
    }

    private int drawVanilla(String text, float x, float y, int color, boolean dropShadow) {
        if (vanillaRenderer != null) {
            return vanillaRenderer.drawString(text, x, y, color, dropShadow);
        }
        return super.drawString(text, x, y, color, dropShadow);
    }

    private int drawVanillaWidth(String text) {
        if (vanillaRenderer != null) {
            return vanillaRenderer.getStringWidth(text);
        }
        return super.getStringWidth(text);
    }

    private static boolean shouldUseCustomFont(String text) {
        HudTextFeature.FontPrefixMatch match = HudTextFeature.findPrefixMatch(text);
        return HudTextFeature.isGloballyEnabled()
                && !RENDERING_CUSTOM_TEXT.get()
                && match != null
                && !FontManager.isMinecraftFont(match.fontFamily);
    }
}
