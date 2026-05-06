package com.box.fontchanger;

import com.box.fontchanger.command.FontChangeCommand;
import com.box.fontchanger.font.FontRendererOverrideInstaller;
import com.box.fontchanger.hud.HudOverlayListener;
import com.box.fontchanger.hud.HudTextFeature;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Main.MOD_ID, name = Main.MOD_NAME, version = Main.VERSION, clientSideOnly = true)
public class Main {
    public static final String MOD_ID = "fontchanger";
    public static final String MOD_NAME = "FontChanger";
    public static final String VERSION = "1.0.0";
    public static final String DATA_FOLDER_NAME = "FontChanger";
    public static final Logger LOG = LogManager.getLogger(MOD_NAME);
    public static volatile boolean guiRequested = false;

    @EventHandler
    public void init(FMLInitializationEvent event) {
        LOG.info("{} v{} initialized.", MOD_NAME, VERSION);
        HudTextFeature.initialize();
        FontRendererOverrideInstaller.install();
        MinecraftForge.EVENT_BUS.register(new HudOverlayListener());
        ClientCommandHandler.instance.registerCommand(new FontChangeCommand());
    }
}
