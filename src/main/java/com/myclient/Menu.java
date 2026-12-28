package com.myclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    public Menu() {
        super(Component.literal("RWCore client"));
    }

    private int columnX(Category c) {
        return width / 2 - 154 + c.ordinal() * 104;
    }

    @Override
    protected void init() {
        for (Category c : Category.values()) {
            int y = 50;
            for (Module m : Client.MODULES) {
                if (m.category != c) continue;
                addRenderableWidget(Button.builder(label(m), b -> {
                    m.enabled = !m.enabled;
                    b.setMessage(label(m));
                }).bounds(columnX(c), y, 100, 20).build());
                y += 22;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 15, 0xFFFFFFFF);
        for (Category c : Category.values()) {
            g.drawCenteredString(font, c.title, columnX(c) + 50, 36, 0xFFFFFFFF);
        }
    }

    private static Component label(Module m) {
        return Component.literal(m.name + (m.enabled ? ": ВКЛ" : ": ВЫКЛ"));
    }
}
