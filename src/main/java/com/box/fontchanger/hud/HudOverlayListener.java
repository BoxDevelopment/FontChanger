package com.box.fontchanger.hud;

import com.box.fontchanger.Main;
import com.box.fontchanger.gui.FontChangeConfigScreen;
import com.box.fontchanger.font.FontRenderContextState;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class HudOverlayListener {
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Main.guiRequested) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.thePlayer == null || minecraft.theWorld == null) {
            return;
        }

        if (minecraft.currentScreen != null && !(minecraft.currentScreen instanceof net.minecraft.client.gui.GuiChat)) {
            return;
        }

        Main.guiRequested = false;
        minecraft.displayGuiScreen(new FontChangeConfigScreen());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CHAT && !event.isCanceled()) {
            FontRenderContextState.setChatHudRendering(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onOverlayPost(RenderGameOverlayEvent.Post event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CHAT) {
            FontRenderContextState.setChatHudRendering(false);
        }
    }
}
