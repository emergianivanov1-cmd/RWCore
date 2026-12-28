package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class Module {
    public final String name;
    public final Category category;
    public boolean enabled;

    protected Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    public void onTick(Minecraft mc) {}

    public void onHud(Minecraft mc, GuiGraphics g) {}
}
