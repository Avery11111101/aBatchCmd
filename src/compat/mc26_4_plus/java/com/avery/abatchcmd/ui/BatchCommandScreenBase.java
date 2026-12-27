package com.avery.abatchcmd.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Minecraft 26.4+ 畫面繪製基底類別：對應單參數 extractRenderState 簽章。
 */
public abstract class BatchCommandScreenBase extends Screen {
    protected BatchCommandScreenBase(Component title) {
        super(title);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        this.renderBatchOverlay(graphics);
    }

    protected abstract void renderBatchOverlay(GuiGraphicsExtractor graphics);
}
