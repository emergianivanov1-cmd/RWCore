package com.myclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditor extends Screen {
    private Module drag;
    private double offX, offY;

    public HudEditor() {
        super(Component.literal("HUD"));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    private int w(Module m) {
        String s = m.text(minecraft);
        return s == null ? 0 : (int) (font.width(s) * m.size);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.drawCenteredString(font, "Перетаскивай элементы. Esc - готово", width / 2, height / 3, 0xFFFFFFFF);
        for (Module m : Client.MODULES) {
            if (!m.enabled || w(m) == 0) continue;
            g.fill(m.x - 2, m.y - 2, m.x + w(m) + 2, m.y + (int) (9 * m.size) + 2, 0x60FFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (Module m : Client.MODULES) {
            if (m.enabled && w(m) > 0 && e.x() >= m.x - 2 && e.x() <= m.x + w(m) + 2
                    && e.y() >= m.y - 2 && e.y() <= m.y + 9 * m.size + 2) {
                drag = m;
                offX = e.x() - m.x;
                offY = e.y() - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min((int) (e.x() - offX), width - w(drag)));
        drag.y = Math.max(0, Math.min((int) (e.y() - offY), height - (int) (9 * drag.size)));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        drag = null;
        return true;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
