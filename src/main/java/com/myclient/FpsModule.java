package com.myclient;

import net.minecraft.client.Minecraft;

public class FpsModule extends Module {
    public FpsModule() {
        super("FPS", "Показывает FPS", Category.HUD);
    }

    @Override
    public String text(Minecraft mc) {
        return "FPS: " + mc.getFps();
    }
}
