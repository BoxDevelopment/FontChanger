package com.box.fontchanger.font;

public final class FontRenderContextState {
    private static volatile boolean chatHudRendering;

    private FontRenderContextState() {
    }

    public static boolean isChatHudRendering() {
        return chatHudRendering;
    }

    public static void setChatHudRendering(boolean rendering) {
        chatHudRendering = rendering;
    }
}
