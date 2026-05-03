package com.box.fontchanger.hud;

import com.box.fontchanger.font.FontRenderContextState;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class HudOverlayListener {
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
