package com.box.fontchanger.command;

import com.box.fontchanger.Main;
import com.box.fontchanger.config.ModSettings;
import com.box.fontchanger.font.FontManager;
import com.box.fontchanger.hud.HudTextFeature;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class FontChangeCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "fontchange";
    }

    @Override
    public List<String> getCommandAliases() {
        return Collections.singletonList("fontname");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/fontchange [open|list|change <font>|toggle|save|status]";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            openGui(sender);
            return;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if ("open".equals(action) || "gui".equals(action)) {
            openGui(sender);
            return;
        }

        if ("list".equals(action)) {
            handleList(sender);
            return;
        }

        if ("change".equals(action)) {
            handleChange(sender, args);
            return;
        }

        if ("toggle".equals(action)) {
            handleToggle(sender);
            return;
        }

        if ("save".equals(action)) {
            handleSave(sender);
            return;
        }

        if ("status".equals(action)) {
            handleStatus(sender);
            return;
        }

        sendHelp(sender, EnumChatFormatting.RED + "Unknown subcommand: " + args[0]);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "open", "gui", "list", "change", "toggle", "save", "status");
        }

        if (args.length >= 2 && "change".equalsIgnoreCase(args[0])) {
            String[] fonts = FontManager.getHudFontOptions();
            if (args.length == 2) {
                return getListOfStringsMatchingLastWord(args, fonts);
            }

            String typed = joinArgs(args, 1).toLowerCase(Locale.ROOT);
            return Arrays.stream(fonts)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                    .collect(java.util.stream.Collectors.toList());
        }

        return null;
    }

    private static void handleList(ICommandSender sender) {
        String[] fonts = FontManager.getHudFontOptions();
        sendMessage(sender, EnumChatFormatting.GREEN + "Available fonts (" + fonts.length + "): "
                + EnumChatFormatting.WHITE + String.join(EnumChatFormatting.GRAY + ", " + EnumChatFormatting.WHITE, fonts));
    }

    private static void handleChange(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sendHelp(sender, EnumChatFormatting.YELLOW + "Missing font name for /fontchange change.");
            return;
        }

        String requestedFont = joinArgs(args, 1);
        String matched = FontManager.resolveHudFontName(requestedFont);

        if (matched == null) {
            sendMessage(sender, EnumChatFormatting.RED + "Font not found: " + requestedFont);
            return;
        }

        HudTextFeature.FONT_FAMILY = matched;
        HudTextFeature.setFontForPrefix(HudTextFeature.DEFAULT_PREFIX, matched);
        if (!ModSettings.save()) {
            sendMessage(sender, EnumChatFormatting.RED + "HUD font changed, but saving failed.");
            return;
        }
        sendMessage(sender, EnumChatFormatting.GREEN + "HUD font changed to " + EnumChatFormatting.WHITE + matched
                + EnumChatFormatting.GREEN + " and saved.");
    }

    private static void handleToggle(ICommandSender sender) {
        boolean enabled = !HudTextFeature.isGloballyEnabled();
        HudTextFeature.setGloballyEnabled(enabled);
        if (!ModSettings.save()) {
            sendMessage(sender, EnumChatFormatting.RED + "Global toggle changed, but saving failed.");
            return;
        }
        sendMessage(sender, EnumChatFormatting.GREEN + "Global font override is now "
                + (enabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF")
                + EnumChatFormatting.GREEN + " and saved.");
    }

    private static void handleSave(ICommandSender sender) {
        if (!ModSettings.save()) {
            sendMessage(sender, EnumChatFormatting.RED + "Failed to save settings.");
            return;
        }
        sendMessage(sender, EnumChatFormatting.GREEN + "Saved: "
                + EnumChatFormatting.WHITE + "enabled=" + HudTextFeature.isGloballyEnabled()
                + EnumChatFormatting.GRAY + ", "
                + EnumChatFormatting.WHITE + "font=" + HudTextFeature.FONT_FAMILY
                + EnumChatFormatting.GRAY + ", "
                + EnumChatFormatting.WHITE + "scale=" + HudTextFeature.FONT_SCALE);
    }

    private static void handleStatus(ICommandSender sender) {
        sendMessage(sender, EnumChatFormatting.GREEN + "Current settings: "
                + EnumChatFormatting.WHITE + "enabled=" + HudTextFeature.isGloballyEnabled()
                + EnumChatFormatting.GRAY + ", "
                + EnumChatFormatting.WHITE + "font=" + HudTextFeature.FONT_FAMILY
                + EnumChatFormatting.GRAY + ", "
                + EnumChatFormatting.WHITE + "scale=" + HudTextFeature.FONT_SCALE);
    }

    private static void openGui(ICommandSender sender) {
        Main.guiRequested = true;
    }

    private static String joinArgs(String[] args, int start) {
        StringBuilder builder = new StringBuilder();
        for (int i = start; i < args.length; i++) {
            if (i > start) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }

    private static void sendMessage(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    private static void sendHelp(ICommandSender sender, String reason) {
        sendMessage(sender, reason);
        sendMessage(sender, EnumChatFormatting.GOLD + "========== FontChange Help ==========");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange" + EnumChatFormatting.GRAY + " - Open the config UI");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange open" + EnumChatFormatting.GRAY + " - Open the config UI");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange list" + EnumChatFormatting.GRAY + " - List available fonts");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange change <font>" + EnumChatFormatting.GRAY + " - Change active font");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange toggle" + EnumChatFormatting.GRAY + " - Enable/disable mod globally");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange save" + EnumChatFormatting.GRAY + " - Save current toggle + font + scale");
        sendMessage(sender, EnumChatFormatting.AQUA + "/fontchange status" + EnumChatFormatting.GRAY + " - Show current settings");
        sendMessage(sender, EnumChatFormatting.DARK_GRAY + "Aliases: /fontname ...");
        sendMessage(sender, EnumChatFormatting.DARK_GRAY + "Example: /fontchange change Minecraft");
    }
}
