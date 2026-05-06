package com.box.fontchanger.gui;

import com.box.fontchanger.config.ModSettings;
import com.box.fontchanger.font.FontManager;
import com.box.fontchanger.font.RavenFontRenderer;
import com.box.fontchanger.hud.HudTextFeature;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.util.EnumChatFormatting;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class FontChangeConfigScreen extends GuiScreen {
    private static final float MIN_SCALE = 0.5f;
    private static final float MAX_SCALE = 2.0f;
    private static final float SCALE_STEP = 0.05f;

    private FontSelectionList fontSelectionList;
    private GuiButton toggleButton;
    private GuiButton scaleDownButton;
    private GuiButton scaleUpButton;
    private GuiButton saveButton;
    private GuiButton cancelButton;

    private boolean globalEnabled;
    private String selectedFont;
    private float fontScale;
    private String statusMessage;
    private int statusColor = 0xFF5555;

    @Override
    public void initGui() {
        this.globalEnabled = HudTextFeature.isGloballyEnabled();
        this.fontScale = clampScale(HudTextFeature.FONT_SCALE);
        this.selectedFont = resolveOrDefault(HudTextFeature.FONT_FAMILY);

        this.fontSelectionList = new FontSelectionList(this.mc, this.width, this.height, 64, this.height - 70, 22);
        this.fontSelectionList.setEntries(Arrays.asList(FontManager.getHudFontOptions()));
        this.fontSelectionList.setSelectedFont(this.selectedFont);

        this.buttonList.clear();
        int left = this.width / 2 - 155;
        int right = this.width / 2 + 5;
        int y = this.height - 60;

        this.toggleButton = new GuiButton(1, left, y, 150, 20, "");
        this.scaleDownButton = new GuiButton(2, right, y, 35, 20, "-");
        this.scaleUpButton = new GuiButton(3, right + 115, y, 35, 20, "+");
        this.saveButton = new GuiButton(4, left, y + 24, 150, 20, "Save");
        this.cancelButton = new GuiButton(5, right, y + 24, 150, 20, "Cancel");

        this.buttonList.add(this.toggleButton);
        this.buttonList.add(this.scaleDownButton);
        this.buttonList.add(this.scaleUpButton);
        this.buttonList.add(this.saveButton);
        this.buttonList.add(this.cancelButton);

        updateButtonLabels();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (!button.enabled) {
            return;
        }

        if (button.id == 1) {
            this.globalEnabled = !this.globalEnabled;
            updateButtonLabels();
            return;
        }

        if (button.id == 2) {
            this.fontScale = clampScale(this.fontScale - SCALE_STEP);
            updateButtonLabels();
            return;
        }

        if (button.id == 3) {
            this.fontScale = clampScale(this.fontScale + SCALE_STEP);
            updateButtonLabels();
            return;
        }

        if (button.id == 4) {
            HudTextFeature.setGloballyEnabled(this.globalEnabled);
            HudTextFeature.FONT_FAMILY = resolveOrDefault(this.selectedFont);
            HudTextFeature.FONT_SCALE = clampScale(this.fontScale);

            if (!ModSettings.save()) {
                this.statusMessage = EnumChatFormatting.RED + "Failed to save settings.";
                this.statusColor = 0xFF5555;
                return;
            }
            this.mc.displayGuiScreen(null);
            return;
        }

        if (button.id == 5) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        if (this.fontSelectionList != null) {
            this.fontSelectionList.handleMouseInput();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.fontSelectionList.drawScreen(mouseX, mouseY, partialTicks);
        this.drawCenteredString(this.fontRendererObj, "FontChanger Configuration", this.width / 2, 14, 0xFFFFFF);
        this.drawCenteredString(this.fontRendererObj, "Select a font from .minecraft\\FontChanger\\fonts", this.width / 2, 28, 0xAAAAAA);

        String selectedLabel = "Selected Font: " + (this.selectedFont == null ? "Minecraft" : this.selectedFont);
        this.drawString(this.fontRendererObj, selectedLabel, this.width / 2 - 155, this.height - 82, 0xE0E0E0);
        String scaleLabel = String.format(Locale.ROOT, "Scale: %.2f", this.fontScale);
        this.drawString(this.fontRendererObj, scaleLabel, this.width / 2 + 45, this.height - 54, 0xE0E0E0);

        if (this.statusMessage != null) {
            this.drawCenteredString(this.fontRendererObj, this.statusMessage, this.width / 2, this.height - 92, this.statusColor);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void updateButtonLabels() {
        if (this.toggleButton != null) {
            this.toggleButton.displayString = "Enabled: " + (this.globalEnabled ? "ON" : "OFF");
        }

        if (this.scaleDownButton != null) {
            this.scaleDownButton.enabled = this.fontScale > MIN_SCALE;
        }

        if (this.scaleUpButton != null) {
            this.scaleUpButton.enabled = this.fontScale < MAX_SCALE;
        }
    }

    private static float clampScale(float value) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
    }

    private static String resolveOrDefault(String requestedFont) {
        String resolved = FontManager.resolveHudFontName(requestedFont);
        return resolved == null ? "Minecraft" : resolved;
    }

    private final class FontSelectionList extends GuiSlot {
        private List<String> entries = Collections.emptyList();
        private int selectedIndex = 0;

        private FontSelectionList(net.minecraft.client.Minecraft minecraft, int width, int height, int topIn, int bottomIn, int slotHeightIn) {
            super(minecraft, width, height, topIn, bottomIn, slotHeightIn);
        }

        private void setEntries(List<String> newEntries) {
            this.entries = newEntries == null ? Collections.<String>emptyList() : newEntries;
            this.selectedIndex = 0;
        }

        private void setSelectedFont(String fontName) {
            if (fontName == null) {
                this.selectedIndex = 0;
                selectedFont = "Minecraft";
                return;
            }

            for (int i = 0; i < this.entries.size(); i++) {
                if (this.entries.get(i).equalsIgnoreCase(fontName)) {
                    this.selectedIndex = i;
                    selectedFont = this.entries.get(i);
                    return;
                }
            }
            this.selectedIndex = 0;
            selectedFont = this.entries.isEmpty() ? "Minecraft" : this.entries.get(0);
        }

        @Override
        protected int getSize() {
            return this.entries.size();
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) {
                return;
            }
            this.selectedIndex = slotIndex;
            selectedFont = this.entries.get(slotIndex);
        }

        @Override
        protected boolean isSelected(int slotIndex) {
            return slotIndex == this.selectedIndex;
        }

        @Override
        protected void drawBackground() {
        }

        @Override
        protected int getContentHeight() {
            return Math.max(super.getContentHeight(), this.height - 120);
        }

        @Override
        protected void drawSlot(int slotIndex, int x, int y, int slotHeight, int mouseXIn, int mouseYIn) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) {
                return;
            }

            String fontName = this.entries.get(slotIndex);
            int color = slotIndex == this.selectedIndex ? 0xFFFFFF : 0xCCCCCC;
            String sample = fontName + " - The quick brown fox";

            if ("Minecraft".equalsIgnoreCase(fontName)) {
                FontChangeConfigScreen.this.fontRendererObj.drawString(sample, x + 2, y + 7, color);
                return;
            }

            RavenFontRenderer renderer = FontManager.getHudRendererIfLoaded(fontName, 1.0f);
            if (renderer == null) {
                FontChangeConfigScreen.this.fontRendererObj.drawString(sample, x + 2, y + 7, color);
                return;
            }

            renderer.drawString(sample, x + 2.0f, y + 6.0f, color, false);
        }
    }
}
