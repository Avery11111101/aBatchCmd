package com.avery.abatchcmd.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Minecraft 26.2+ 畫面切換相容層：26.2 起畫面切換移至 Minecraft.gui.setScreen。
 */
public final class ScreenCompat {
    private ScreenCompat() {
    }

    public static void setScreen(Minecraft client, Screen screen) {
        client.gui.setScreen(screen);
    }
}
