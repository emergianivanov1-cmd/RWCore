package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class Module {
    public final String name;
    public final String desc;
    public final Category category;
    public boolean enabled;
    public boolean held;
    public int key = -1;

    protected Module(String name, String desc, Category category) {
        this.name = name;
        this.desc = desc;
        this.category = category;
    }

    public void toggle() {
        enabled = !enabled;
        if (!enabled) onDisable(Minecraft.getInstance());
    }

    public void onTick(Minecraft mc) {}

    public void onDisable(Minecraft mc) {}

    public void onHud(Minecraft mc, GuiGraphics g) {}
}
