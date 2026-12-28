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

    public int x = 5;
    public int y = 5;
    public float size = 1f;
    public int color = 0; // 0 = цвет клиента
    public String[] styles = {};
    public int style = 0;
    public int view = 0; // 0 = оба, 1 = от 1 лица, 2 = от 3 лица

    protected Module(String name, String desc, Category category) {
        this.name = name;
        this.desc = desc;
        this.category = category;
    }

    public int rgb() {
        return color == 0 ? Config.accent : color;
    }

    public boolean visible(Minecraft mc) {
        boolean first = mc.options.getCameraType().isFirstPerson();
        return view == 0 || (view == 1) == first;
    }

    public void toggle() {
        enabled = !enabled;
        if (!enabled) onDisable(Minecraft.getInstance());
    }

    public String text(Minecraft mc) {
        return null;
    }

    public void onTick(Minecraft mc) {}

    public void onDisable(Minecraft mc) {}

    public void onHud(Minecraft mc, GuiGraphics g) {
        String s = text(mc);
        if (s == null) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        g.drawString(mc.font, s, 0, 0, rgb(), true);
        g.pose().popMatrix();
    }
}
