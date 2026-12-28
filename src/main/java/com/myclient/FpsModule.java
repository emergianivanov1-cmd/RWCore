package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class FpsModule extends Module {
    public FpsModule() {
        super("FPS", "Показывает FPS", Category.HUD);
    }

    @Override
    public void onHud(Minecraft mc, GuiGraphics g) {
        g.drawString(mc.font, "FPS: " + mc.getFps(), 5, 5, Config.accent, true);
    }
}
