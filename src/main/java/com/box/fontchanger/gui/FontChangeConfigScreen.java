package com.box.fontchanger.gui;

import com.box.fontchanger.config.ModSettings;
import com.box.fontchanger.font.FontManager;
import com.box.fontchanger.font.RavenFontRenderer;
import com.box.fontchanger.hud.HudTextFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.EnumChatFormatting;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FontChangeConfigScreen extends GuiScreen {
    // -------------------------------------------------------------------------
    // Constants
    // -------------------------------------------------------------------------
    private static final float MIN_SCALE   = 0.5f;
    private static final float MAX_SCALE   = 2.0f;
    private static final float SCALE_STEP  = 0.05f;

    /** Horizontal padding from each side of the screen. */
    private static final int SIDE_PAD      = 16;
    /** Vertical gap above the lists (title + column headers). */
    private static final int LIST_TOP      = 52;
    /** Height reserved at the bottom for controls. */
    private static final int FOOTER_H      = 80;
    /** Gap between the two list panels. */
    private static final int PANEL_GAP     = 8;
    /** Height of every button. */
    private static final int BTN_H         = 20;
    /** Standard button width for action buttons. */
    private static final int BTN_W         = 90;
    /** Width of the small scale +/- buttons. */
    private static final int SCALE_BTN_W   = 20;

    // -------------------------------------------------------------------------
    // UI components
    // -------------------------------------------------------------------------
    private PrefixSelectionList prefixSelectionList;
    private FontSelectionList   fontSelectionList;
    private GuiTextField        prefixInput;

    private GuiButton toggleButton;
    private GuiButton scaleDownButton;
    private GuiButton scaleUpButton;
    private GuiButton addPrefixButton;
    private GuiButton renamePrefixButton;
    private GuiButton removePrefixButton;
    private GuiButton saveButton;
    private GuiButton cancelButton;

    // -------------------------------------------------------------------------
    // Working state
    // -------------------------------------------------------------------------
    private boolean globalEnabled;
    private float   fontScale;
    private String  selectedPrefix;
    private String  selectedFont;
    private boolean addingPrefix;
    private String  statusMessage;
    private int     statusColor = 0xFF5555;

    private final Map<String, String> workingPrefixMap = new LinkedHashMap<String, String>();
    private final List<String>        prefixEntries    = new ArrayList<String>();

    // =========================================================================
    // Initialisation
    // =========================================================================

    @Override
    public void initGui() {
        this.globalEnabled = HudTextFeature.isGloballyEnabled();
        this.fontScale      = clampScale(HudTextFeature.FONT_SCALE);

        this.workingPrefixMap.clear();
        this.workingPrefixMap.putAll(HudTextFeature.getPrefixFontMappings());
        if (this.workingPrefixMap.isEmpty()) {
            this.workingPrefixMap.put(HudTextFeature.DEFAULT_PREFIX, resolveOrDefault(HudTextFeature.FONT_FAMILY));
        }

        this.prefixEntries.clear();
        this.prefixEntries.addAll(this.workingPrefixMap.keySet());
        if (!this.prefixEntries.contains(HudTextFeature.DEFAULT_PREFIX)) {
            this.prefixEntries.add(0, HudTextFeature.DEFAULT_PREFIX);
            this.workingPrefixMap.put(HudTextFeature.DEFAULT_PREFIX, resolveOrDefault(HudTextFeature.FONT_FAMILY));
        }

        this.selectedPrefix = this.prefixEntries.get(0);
        this.selectedFont   = resolveOrDefault(this.workingPrefixMap.get(this.selectedPrefix));
        this.workingPrefixMap.put(this.selectedPrefix, this.selectedFont);

        this.addingPrefix = false;

        // ------------------------------------------------------------------
        // Compute layout geometry
        // ------------------------------------------------------------------
        int totalW    = this.width - SIDE_PAD * 2;            // usable width
        int panelW    = (totalW - PANEL_GAP) / 2;             // each column width
        int leftX     = SIDE_PAD;                             // left column x
        int rightX    = leftX + panelW + PANEL_GAP;           // right column x
        int listTop   = LIST_TOP;
        int listBot   = this.height - FOOTER_H;

        // ------------------------------------------------------------------
        // Lists
        // ------------------------------------------------------------------
        this.prefixSelectionList = new PrefixSelectionList(
                this.mc, panelW, this.height, listTop, listBot, 20, leftX);
        this.prefixSelectionList.setEntries(this.prefixEntries);
        this.prefixSelectionList.setSelectedPrefix(this.selectedPrefix);

        this.fontSelectionList = new FontSelectionList(
                this.mc, panelW, this.height, listTop, listBot, 22, rightX);
        this.fontSelectionList.setEntries(Arrays.asList(FontManager.getHudFontOptions()));
        this.fontSelectionList.setSelectedFont(this.selectedFont);

        // ------------------------------------------------------------------
        // Prefix text-input (shown only during add/rename)
        // ------------------------------------------------------------------
        this.prefixInput = new GuiTextField(
                201, this.fontRendererObj,
                this.width / 2 - 105, this.height / 2 - 10, 210, 20);
        this.prefixInput.setMaxStringLength(48);
        this.prefixInput.setFocused(false);

        // ------------------------------------------------------------------
        // Footer buttons — three rows inside the footer area
        //
        //  Row A  (y = listBot + 4):   [Rename]  [Remove]  [Add Prefix]
        //  Row B  (y = listBot + 28):  [Toggle]  [-] Scale: x.xx [+]
        //  Row C  (y = listBot + 52):  [Save]  [Cancel]
        // ------------------------------------------------------------------
        this.buttonList.clear();

        int rowA = listBot + 4;
        int rowB = listBot + 28;
        int rowC = listBot + 52;

        // Row A — prefix management (left-aligned under prefix panel)
        int prefixBtnW = (panelW - 8) / 3;  // three buttons sharing the panel width
        this.renamePrefixButton = new GuiButton(7, leftX,                           rowA, prefixBtnW, BTN_H, "Rename");
        this.removePrefixButton = new GuiButton(8, leftX + prefixBtnW + 4,          rowA, prefixBtnW, BTN_H, "Remove");
        this.addPrefixButton    = new GuiButton(4, leftX + (prefixBtnW + 4) * 2,    rowA, prefixBtnW, BTN_H, "Add Prefix");

        // Row B — global toggle + scale (left-aligned, compact)
        int scaleLabelX = leftX + 128 + 4;   // x where the scale label is drawn
        this.toggleButton   = new GuiButton(1, leftX,            rowB, 124,          BTN_H, "");
        this.scaleDownButton = new GuiButton(2, scaleLabelX,     rowB, SCALE_BTN_W,  BTN_H, "-");
        this.scaleUpButton   = new GuiButton(3, scaleLabelX + SCALE_BTN_W + 44, rowB, SCALE_BTN_W, BTN_H, "+");

        // Row C — save / cancel (right-aligned)
        this.saveButton   = new GuiButton(5, this.width - SIDE_PAD - BTN_W * 2 - 8, rowC, BTN_W, BTN_H, "Save");
        this.cancelButton = new GuiButton(6, this.width - SIDE_PAD - BTN_W,          rowC, BTN_W, BTN_H, "Cancel");

        this.buttonList.add(this.toggleButton);
        this.buttonList.add(this.scaleDownButton);
        this.buttonList.add(this.scaleUpButton);
        this.buttonList.add(this.addPrefixButton);
        this.buttonList.add(this.renamePrefixButton);
        this.buttonList.add(this.removePrefixButton);
        this.buttonList.add(this.saveButton);
        this.buttonList.add(this.cancelButton);

        updateButtonLabels();
    }

    // =========================================================================
    // Input handling
    // =========================================================================

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (!button.enabled) return;

        switch (button.id) {
            case 1:
                this.globalEnabled = !this.globalEnabled;
                updateButtonLabels();
                break;

            case 2:
                this.fontScale = clampScale(this.fontScale - SCALE_STEP);
                updateButtonLabels();
                break;

            case 3:
                this.fontScale = clampScale(this.fontScale + SCALE_STEP);
                updateButtonLabels();
                break;

            case 4:
                if (!this.addingPrefix) {
                    this.addingPrefix = true;
                    this.prefixInput.setText("");
                    this.prefixInput.setFocused(true);
                    setStatus(EnumChatFormatting.YELLOW + "Type a prefix and press Enter.", 0xFFFF55);
                } else {
                    addPrefixFromInput();
                }
                updateButtonLabels();
                break;

            case 7:
                renameSelectedPrefix();
                break;

            case 8:
                removeSelectedPrefix();
                break;

            case 5:
                saveAndClose();
                break;

            case 6:
                this.mc.displayGuiScreen(null);
                break;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        if (this.prefixSelectionList != null) this.prefixSelectionList.handleMouseInput();
        if (this.fontSelectionList   != null) this.fontSelectionList.handleMouseInput();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (this.addingPrefix) {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            this.prefixInput.mouseClicked(mouseX, mouseY, mouseButton);
            return;
        }
        if (mouseButton == 0) {
            if (this.prefixSelectionList != null && this.prefixSelectionList.handleClick(mouseX, mouseY)) return;
            if (this.fontSelectionList   != null && this.fontSelectionList.handleClick(mouseX, mouseY))   return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (this.addingPrefix && this.prefixInput.textboxKeyTyped(typedChar, keyCode)) {
            if (keyCode == 28 || keyCode == 156) addPrefixFromInput();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.addingPrefix) this.prefixInput.updateCursorCounter();
    }

    // =========================================================================
    // Rendering
    // =========================================================================

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        int leftX  = SIDE_PAD;
        int rightX = leftX + (this.width - SIDE_PAD * 2 - PANEL_GAP) / 2 + PANEL_GAP;
        int panelW = (this.width - SIDE_PAD * 2 - PANEL_GAP) / 2;
        int listBot = this.height - FOOTER_H;

        // --- Panel backgrounds ---
        drawRect(leftX  - 1, LIST_TOP - 1, leftX  + panelW + 1, listBot + 1, 0x50000000);
        drawRect(rightX - 1, LIST_TOP - 1, rightX + panelW + 1, listBot + 1, 0x50000000);

        // --- Horizontal divider above footer ---
        drawRect(leftX, listBot + 1, this.width - SIDE_PAD, listBot + 2, 0x44FFFFFF);

        // --- Lists ---
        this.prefixSelectionList.drawScreen(mouseX, mouseY, partialTicks);
        this.fontSelectionList.drawScreen(mouseX, mouseY, partialTicks);

        // --- Title ---
        drawCenteredString(this.fontRendererObj, EnumChatFormatting.BOLD + "FontChanger Configuration",
                this.width / 2, 8, 0xFFFFFF);

        // Thin underline beneath title
        int titleW = this.fontRendererObj.getStringWidth("FontChanger Configuration") + 2;
        drawRect(this.width / 2 - titleW / 2, 19, this.width / 2 + titleW / 2, 20, 0x88FFFFFF);

        // --- Column headers ---
        drawString(this.fontRendererObj, EnumChatFormatting.UNDERLINE + "Prefixes",
                leftX + 2, LIST_TOP - 14, 0xE0E0E0);
        drawString(this.fontRendererObj, EnumChatFormatting.UNDERLINE + "Fonts",
                rightX + 2, LIST_TOP - 14, 0xE0E0E0);

        // --- Scale label between the two scale buttons ---
        int rowB = listBot + 28;
        int scaleLabelX = leftX + 128 + 4 + SCALE_BTN_W + 2;
        drawCenteredString(this.fontRendererObj,
                String.format(Locale.ROOT, "%.2f", this.fontScale),
                scaleLabelX + 20, rowB + 6, 0xE0E0E0);

        // --- Selected info bar (sits just above the horizontal divider) ---
        int infoY = listBot - 14;
        String prefixLabel = "Prefix: " + EnumChatFormatting.WHITE
                + (this.selectedPrefix == null ? "-" : this.selectedPrefix);
        String fontLabel   = "Font: " + EnumChatFormatting.WHITE
                + (this.selectedFont == null ? "Minecraft" : this.selectedFont);
        drawString(this.fontRendererObj, prefixLabel, leftX  + 2, infoY, 0xAAAAAA);
        drawString(this.fontRendererObj, fontLabel,   rightX + 2, infoY, 0xAAAAAA);

        // --- Status message ---
        if (this.statusMessage != null) {
            drawCenteredString(this.fontRendererObj, this.statusMessage,
                    this.width / 2, this.height - 8, this.statusColor);
        }

        // --- Add-prefix overlay ---
        if (this.addingPrefix) {
            int ox = this.width / 2 - 130;
            int oy = this.height / 2 - 30;
            drawRect(ox, oy, ox + 260, oy + 50, 0xCC000000);
            drawRect(ox, oy, ox + 260, oy + 1,  0xFFAAAAAA);
            drawRect(ox, oy + 49, ox + 260, oy + 50, 0xFFAAAAAA);
            drawCenteredString(this.fontRendererObj,
                    EnumChatFormatting.YELLOW + "Enter new prefix",
                    this.width / 2, oy + 6, 0xFFFFFF);
            this.prefixInput.xPosition = this.width / 2 - 105;
            this.prefixInput.yPosition = oy + 22;
            this.prefixInput.drawTextBox();
            if (this.prefixInput.getText().isEmpty()) {
                drawString(this.fontRendererObj, "e.g. [VIP]",
                        this.prefixInput.xPosition + 4, this.prefixInput.yPosition + 6, 0x606060);
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // =========================================================================
    // Actions
    // =========================================================================

    private void addPrefixFromInput() {
        String raw       = this.prefixInput.getText();
        String candidate = raw == null ? "" : raw.trim();
        if (candidate.isEmpty()) {
            setStatus(EnumChatFormatting.RED + "Prefix cannot be empty.", 0xFF5555);
            return;
        }
        if (this.workingPrefixMap.containsKey(candidate)) {
            setStatus(EnumChatFormatting.RED + "Prefix already exists.", 0xFF5555);
            return;
        }
        this.workingPrefixMap.put(candidate, this.selectedFont == null ? "Minecraft" : this.selectedFont);
        this.prefixEntries.add(candidate);
        this.selectedPrefix = candidate;
        this.prefixSelectionList.setEntries(this.prefixEntries);
        this.prefixSelectionList.setSelectedPrefix(this.selectedPrefix);
        this.prefixInput.setText(this.selectedPrefix);
        this.addingPrefix = false;
        this.prefixInput.setFocused(false);
        updateButtonLabels();
        setStatus(EnumChatFormatting.GREEN + "Added prefix: " + candidate, 0x55FF55);
    }

    private void saveAndClose() {
        HudTextFeature.setGloballyEnabled(this.globalEnabled);
        HudTextFeature.FONT_SCALE = clampScale(this.fontScale);
        HudTextFeature.setPrefixFontMappings(this.workingPrefixMap);
        HudTextFeature.FONT_FAMILY = this.workingPrefixMap.containsKey(HudTextFeature.DEFAULT_PREFIX)
                ? this.workingPrefixMap.get(HudTextFeature.DEFAULT_PREFIX)
                : resolveOrDefault(HudTextFeature.FONT_FAMILY);
        if (!ModSettings.save()) {
            setStatus(EnumChatFormatting.RED + "Failed to save settings.", 0xFF5555);
            return;
        }
        this.mc.displayGuiScreen(null);
    }

    private void onPrefixSelected(String prefix) {
        if (prefix == null || !this.workingPrefixMap.containsKey(prefix)) return;
        this.selectedPrefix = prefix;
        this.selectedFont   = resolveOrDefault(this.workingPrefixMap.get(prefix));
        this.workingPrefixMap.put(prefix, this.selectedFont);
        this.fontSelectionList.setSelectedFont(this.selectedFont);
        this.prefixInput.setText(prefix);
        updateButtonLabels();
    }

    private void onFontSelected(String fontName) {
        this.selectedFont = resolveOrDefault(fontName);
        if (this.selectedPrefix != null) {
            this.workingPrefixMap.put(this.selectedPrefix, this.selectedFont);
        }
    }

    private void updateButtonLabels() {
        this.toggleButton.displayString  = "Enabled: " + (this.globalEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF");
        this.scaleDownButton.enabled      = this.fontScale > MIN_SCALE;
        this.scaleUpButton.enabled        = this.fontScale < MAX_SCALE;
        boolean canEdit = this.selectedPrefix != null;
        this.renamePrefixButton.enabled   = canEdit;
        this.removePrefixButton.enabled   = canEdit && !HudTextFeature.DEFAULT_PREFIX.equals(this.selectedPrefix);
        this.addPrefixButton.displayString = this.addingPrefix ? "Confirm" : "Add Prefix";
    }

    private void setStatus(String text, int color) {
        this.statusMessage = text;
        this.statusColor   = color;
    }

    private void renameSelectedPrefix() {
        if (this.selectedPrefix == null) return;
        String candidate = this.prefixInput.getText() == null ? "" : this.prefixInput.getText().trim();
        if (candidate.isEmpty()) {
            setStatus(EnumChatFormatting.RED + "Prefix cannot be empty.", 0xFF5555);
            return;
        }
        if (candidate.equals(this.selectedPrefix)) return;
        if (this.workingPrefixMap.containsKey(candidate)) {
            setStatus(EnumChatFormatting.RED + "Prefix already exists.", 0xFF5555);
            return;
        }
        if (HudTextFeature.DEFAULT_PREFIX.equals(this.selectedPrefix)) {
            setStatus(EnumChatFormatting.RED + "Default prefix cannot be renamed.", 0xFF5555);
            return;
        }
        String font = this.workingPrefixMap.remove(this.selectedPrefix);
        this.workingPrefixMap.put(candidate, font == null ? "Minecraft" : font);
        int index = this.prefixEntries.indexOf(this.selectedPrefix);
        if (index >= 0) this.prefixEntries.set(index, candidate);
        this.selectedPrefix = candidate;
        this.prefixSelectionList.setEntries(this.prefixEntries);
        this.prefixSelectionList.setSelectedPrefix(candidate);
        setStatus(EnumChatFormatting.GREEN + "Renamed prefix.", 0x55FF55);
    }

    private void removeSelectedPrefix() {
        if (this.selectedPrefix == null) return;
        if (HudTextFeature.DEFAULT_PREFIX.equals(this.selectedPrefix)) {
            setStatus(EnumChatFormatting.RED + "Default prefix cannot be removed.", 0xFF5555);
            return;
        }
        this.workingPrefixMap.remove(this.selectedPrefix);
        this.prefixEntries.remove(this.selectedPrefix);
        if (this.prefixEntries.isEmpty()) {
            this.prefixEntries.add(HudTextFeature.DEFAULT_PREFIX);
            this.workingPrefixMap.put(HudTextFeature.DEFAULT_PREFIX, resolveOrDefault(HudTextFeature.FONT_FAMILY));
        }
        this.selectedPrefix = this.prefixEntries.get(0);
        this.prefixSelectionList.setEntries(this.prefixEntries);
        this.prefixSelectionList.setSelectedPrefix(this.selectedPrefix);
        onPrefixSelected(this.selectedPrefix);
        updateButtonLabels();
        setStatus(EnumChatFormatting.GREEN + "Removed prefix.", 0x55FF55);
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static float clampScale(float value) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
    }

    private static String resolveOrDefault(String requestedFont) {
        String resolved = FontManager.resolveHudFontName(requestedFont);
        return resolved == null ? "Minecraft" : resolved;
    }

    // =========================================================================
    // Inner list classes
    // =========================================================================

    private final class PrefixSelectionList extends GuiSlot {
        private List<String> entries = Collections.emptyList();
        private int selectedIndex = 0;
        private final int listWidth;

        private PrefixSelectionList(Minecraft minecraft, int widthIn, int heightIn,
                                    int topIn, int bottomIn, int slotHeightIn, int leftIn) {
            super(minecraft, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
            this.listWidth = widthIn;
            this.left  = leftIn;
            this.right = leftIn + widthIn;
        }

        private void setEntries(List<String> newEntries) {
            this.entries = newEntries == null ? Collections.<String>emptyList() : new ArrayList<String>(newEntries);
            if (this.selectedIndex >= this.entries.size())
                this.selectedIndex = Math.max(0, this.entries.size() - 1);
        }

        private void setSelectedPrefix(String prefix) {
            for (int i = 0; i < this.entries.size(); i++) {
                if (this.entries.get(i).equals(prefix)) { this.selectedIndex = i; return; }
            }
            this.selectedIndex = 0;
        }

        @Override public int getListWidth()           { return this.listWidth; }
        @Override protected int getSize()             { return this.entries.size(); }
        @Override protected boolean isSelected(int i) { return i == this.selectedIndex; }
        @Override protected void drawBackground()     {}
        @Override protected int getScrollBarX()       { return this.right - 6; }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) return;
            this.selectedIndex = slotIndex;
            onPrefixSelected(this.entries.get(slotIndex));
        }

        @Override
        protected void drawSlot(int slotIndex, int x, int y, int slotHeight, int mouseXIn, int mouseYIn) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) return;
            String prefix = this.entries.get(slotIndex);
            String font   = workingPrefixMap.get(prefix);
            boolean sel   = slotIndex == this.selectedIndex;
            int color     = sel ? 0xFFFFFF : 0xAAAAAA;

            // Highlight bar for selected row
            if (sel) drawRect(x - 2, y, x + listWidth - 4, y + slotHeight, 0x30FFFFFF);

            FontChangeConfigScreen.this.fontRendererObj.drawString(
                    prefix + "  \u00BB  " + (font == null ? "Minecraft" : font),
                    x + 3, y + 6, color);
        }

        @Override protected int getContentHeight() { return Math.max(super.getContentHeight(), this.height - 140); }

        private boolean handleClick(int mouseX, int mouseY) {
            int index = this.getSlotIndexFromScreenCoords(mouseX, mouseY);
            if (index < 0 || index >= this.entries.size()) return false;
            this.elementClicked(index, false, mouseX, mouseY);
            return true;
        }
    }

    private final class FontSelectionList extends GuiSlot {
        private List<String> entries = Collections.emptyList();
        private int selectedIndex = 0;
        private final int listWidth;

        private FontSelectionList(Minecraft minecraft, int widthIn, int heightIn,
                                  int topIn, int bottomIn, int slotHeightIn, int leftIn) {
            super(minecraft, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
            this.listWidth = widthIn;
            this.left  = leftIn;
            this.right = leftIn + widthIn;
        }

        private void setEntries(List<String> newEntries) {
            this.entries = newEntries == null ? Collections.<String>emptyList() : new ArrayList<String>(newEntries);
            this.selectedIndex = 0;
        }

        private void setSelectedFont(String fontName) {
            for (int i = 0; i < this.entries.size(); i++) {
                if (this.entries.get(i).equalsIgnoreCase(fontName)) { this.selectedIndex = i; return; }
            }
            this.selectedIndex = 0;
        }

        @Override public int getListWidth()           { return this.listWidth; }
        @Override protected int getSize()             { return this.entries.size(); }
        @Override protected boolean isSelected(int i) { return i == this.selectedIndex; }
        @Override protected void drawBackground()     {}
        @Override protected int getScrollBarX()       { return this.right - 6; }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) return;
            this.selectedIndex = slotIndex;
            onFontSelected(this.entries.get(slotIndex));
        }

        @Override
        protected void drawSlot(int slotIndex, int x, int y, int slotHeight, int mouseXIn, int mouseYIn) {
            if (slotIndex < 0 || slotIndex >= this.entries.size()) return;

            String fontName = this.entries.get(slotIndex);
            boolean sel     = slotIndex == this.selectedIndex;
            int color       = sel ? 0xFFFFFF : 0xAAAAAA;
            String sample   = fontName + " \u2014 The quick brown fox";

            if (sel) drawRect(x - 2, y, x + listWidth - 4, y + slotHeight, 0x30FFFFFF);

            if ("Minecraft".equalsIgnoreCase(fontName)) {
                FontChangeConfigScreen.this.fontRendererObj.drawString(sample, x + 3, y + 7, color);
                return;
            }

            RavenFontRenderer renderer = FontManager.getHudRendererIfLoaded(fontName, 1.0f);
            if (renderer == null) {
                FontChangeConfigScreen.this.fontRendererObj.drawString(sample, x + 3, y + 7, color);
            } else {
                renderer.drawString(sample, (float) x + 3, y + 6.0f, color, false);
            }
        }

        @Override protected int getContentHeight() { return Math.max(super.getContentHeight(), this.height - 140); }

        private boolean handleClick(int mouseX, int mouseY) {
            int index = this.getSlotIndexFromScreenCoords(mouseX, mouseY);
            if (index < 0 || index >= this.entries.size()) return false;
            this.elementClicked(index, false, mouseX, mouseY);
            return true;
        }
    }
}