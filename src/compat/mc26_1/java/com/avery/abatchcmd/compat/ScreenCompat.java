package com.avery.abatchcmd.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Minecraft 26.1 畫面切換相容層：26.1 仍直接呼叫 Minecraft.setScreen。
 */
public final class ScreenCompat {
    private ScreenCompat() {
    }

    public static void setScreen(Minecraft client, Screen screen) {
        client.setScreen(screen);
    }
}
