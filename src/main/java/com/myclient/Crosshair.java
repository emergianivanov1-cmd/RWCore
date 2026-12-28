package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class Crosshair extends Module {
    public Crosshair() {
        super("Crosshair", "Свой прицел", Category.VISUAL);
        styles = new String[]{"Крест", "Точка", "С разрывом", "Квадрат", "Круг"};
    }

    @Override
    public void onHud(Minecraft mc, GuiGraphics g) {
        if (!visible(mc)) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        int s = Math.max(2, Math.round(4 * size)), c = rgb();
        switch (style % 5) {
            case 0 -> {
                g.fill(x - s, y, x + s + 1, y + 1, c);
                g.fill(x, y - s, x + 1, y + s + 1, c);
            }
            case 1 -> g.fill(x - s / 3, y - s / 3, x + s / 3 + 1, y + s / 3 + 1, c);
            case 2 -> {
                g.fill(x - s - 2, y, x - 2, y + 1, c);
                g.fill(x + 3, y, x + s + 3, y + 1, c);
                g.fill(x, y - s - 2, x + 1, y - 2, c);
                g.fill(x, y + 3, x + 1, y + s + 3, c);
            }
            case 3 -> {
                g.fill(x - s, y - s, x + s + 1, y - s + 1, c);
                g.fill(x - s, y + s, x + s + 1, y + s + 1, c);
                g.fill(x - s, y - s, x - s + 1, y + s + 1, c);
                g.fill(x + s, y - s, x + s + 1, y + s + 1, c);
            }
            default -> {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    int px = x + (int) Math.round(Math.cos(a) * s), py = y + (int) Math.round(Math.sin(a) * s);
                    g.fill(px, py, px + 1, py + 1, c);
                }
            }
        }
    }
}
