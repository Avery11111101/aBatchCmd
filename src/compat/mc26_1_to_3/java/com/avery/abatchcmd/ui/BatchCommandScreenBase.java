package com.avery.abatchcmd.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Minecraft 26.1～26.3 畫面繪製基底類別：對應 4 參數 extractRenderState 簽章。
 */
public abstract class BatchCommandScreenBase extends Screen {
    protected BatchCommandScreenBase(Component title) {
        super(title);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.renderBatchOverlay(graphics);
    }

    protected abstract void renderBatchOverlay(GuiGraphicsExtractor graphics);
}
