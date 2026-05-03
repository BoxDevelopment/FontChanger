package com.box.fontchanger.font;

import com.box.fontchanger.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;

public final class FontRendererOverrideInstaller {
    private static final ResourceLocation DEFAULT_FONT_TEXTURE = new ResourceLocation("textures/font/ascii.png");
    private static boolean installed;

    private FontRendererOverrideInstaller() {
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.fontRendererObj == null || minecraft.gameSettings == null || minecraft.getTextureManager() == null) {
            Main.LOG.error("Unable to install global font renderer override: Minecraft is not fully initialized.");
            return;
        }

        FontRenderer current = minecraft.fontRendererObj;
        if (current instanceof HookedFontRenderer) {
            installed = true;
            return;
        }

        HookedFontRenderer hooked = new HookedFontRenderer(
                minecraft.gameSettings,
                DEFAULT_FONT_TEXTURE,
                minecraft.getTextureManager(),
                minecraft.isUnicode(),
                current
        );
        hooked.onResourceManagerReload(minecraft.getResourceManager());
        hooked.setUnicodeFlag(minecraft.isUnicode());
        if (minecraft.getLanguageManager() != null) {
            hooked.setBidiFlag(minecraft.getLanguageManager().isCurrentLanguageBidirectional());
        }

        minecraft.fontRendererObj = hooked;
        installed = true;
        Main.LOG.info("Installed global font renderer override.");
    }
}
