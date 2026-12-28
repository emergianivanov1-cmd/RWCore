package com.myclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class Menu extends Screen {
    private static final int W = 420, H = 236;
    private static final int BG = 0xF00E0A1A, PANEL = 0xFF171127, GRAY = 0xFF9A90B8, WHITE = 0xFFFFFFFF;
    private static final int[] COLORS = {
            0xFF7B2FF7, 0xFFFFFFFF, 0xFFD63AC8, 0xFF4A4AF0, 0xFF3DB8F5,
            0xFF3CE0C8, 0xFF9BE64A, 0xFFF5CF30, 0xFFE8813A, 0xFFE0204C};

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();
    private Category tab = Category.HUD;
    private Module selected;
    private IntConsumer binding;
    private int typing = -1;
    private float scale = 1, left, top;

    public Menu() {
        super(Component.literal("RWCore client"));
    }

    // без размытия, чтобы не падал FPS
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    private void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void button(GuiGraphics g, String s, int x, int y, int w, int color, Runnable action) {
        box(g, x, y, w, 16, color);
        g.drawCenteredString(font, s, x + w / 2, y + 4, WHITE);
        hits.add(new Hit(x, y, w, 16, action));
    }

    private void dots(GuiGraphics g, int x, int y, int current, IntConsumer pick) {
        for (int color : COLORS) {
            if (color == current) box(g, x - 2, y - 2, 14, 14, GRAY);
            box(g, x, y, 10, 10, color);
            hits.add(new Hit(x, y - 2, 14, 14, () -> pick.accept(color)));
            x += 16;
        }
    }

    private String keyName(int key) {
        if (key < 0) return "-";
        return font.plainSubstrByWidth(InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString(), 30);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        scale = Math.min(width / 430f, height / 240f) * 0.65f;
        left = (width - W * scale) / 2f;
        top = (height - H * scale) / 2f;
        g.pose().pushMatrix();
        g.pose().translate(left, top);
        g.pose().scale(scale, scale);

        box(g, -1, -1, W + 2, H + 2, Config.accent);
        box(g, 0, 0, W, H, BG);
        text(g, "RW", 14, 10, WHITE);
        text(g, "Core", 14 + font.width("RW"), 10, Config.accent);
        text(g, "Custom Minecraft Client", 14, 23, GRAY);
        button(g, "X", 396, 8, 16, PANEL, this::onClose);

        int y = 40;
        for (Category c : Category.values()) {
            box(g, 8, y, 96, 20, c == tab ? Config.accent : PANEL);
            text(g, c.title, 20, y + 6, WHITE);
            hits.add(new Hit(8, y, 96, 20, () -> {
                tab = c;
                selected = null;
            }));
            y += 24;
        }

        box(g, 112, 40, 300, 148, PANEL);
        text(g, selected != null ? selected.name : tab.title, 120, 46, WHITE);
        if (selected != null) drawSettings(g);
        else if (tab == Category.MACROS) drawMacros(g);
        else if (tab == Category.CFG) drawConfigs(g);
        else drawModules(g);

        text(g, "Colors", 14, 196, GRAY);
        dots(g, 14, 210, Config.accent, c -> Config.accent = c);
        text(g, "CFG " + Config.slot, 182, 211, GRAY);
        button(g, "Move HUD", 218, 207, 70, PANEL, () -> minecraft.setScreen(new HudEditor()));
        button(g, "Reset", 294, 207, 46, PANEL, Config::reset);
        button(g, "Save", 346, 207, 66, Config.accent, Config::save);
        g.pose().popMatrix();
    }
        private void drawModules(GuiGraphics g) {
        int y = 58;
        for (Module m : Client.MODULES) {
            if (m.category != tab) continue;
            box(g, 118, y, 288, 28, BG);
            text(g, m.name, 126, y + 5, WHITE);
            text(g, m.desc, 126, y + 17, GRAY);
            button(g, "...", 300, y + 6, 22, PANEL, () -> selected = m);
            box(g, 330, y + 8, 26, 12, m.enabled ? Config.accent : 0xFF2E2745);
            box(g, m.enabled ? 345 : 331, y + 9, 10, 10, WHITE);
            hits.add(new Hit(330, y + 6, 26, 16, m::toggle));
            button(g, keyName(m.key), 366, y + 6, 34, PANEL, () -> binding = k -> m.key = k);
            y += 32;
        }
    }

    private void drawSettings(GuiGraphics g) {
        Module m = selected;
        text(g, "Цвет", 120, 66, GRAY);
        dots(g, 120, 80, m.color, c -> m.color = c);
        button(g, "Как у клиента", 120, 96, 90, m.color == 0 ? Config.accent : BG, () -> m.color = 0);
        text(g, "Размер: " + m.size, 120, 124, GRAY);
        button(g, "-", 200, 120, 20, BG, () -> m.size = Math.max(0.5f, m.size - 0.25f));
        button(g, "+", 224, 120, 20, BG, () -> m.size = Math.min(3f, m.size + 0.25f));
        button(g, "Назад", 120, 160, 60, BG, () -> selected = null);
    }

    private void drawMacros(GuiGraphics g) {
        text(g, "Нажми на поле и введи текст или /команду", 120, 60, GRAY);
        for (int i = 0; i < 3; i++) {
            int n = i;
            int y = 76 + i * 26;
            box(g, 118, y, 242, 18, typing == i ? 0xFF2E2745 : BG);
            String s = font.plainSubstrByWidth(Config.macroText[i], 225);
            text(g, typing == i ? s + "_" : s, 124, y + 5, WHITE);
            hits.add(new Hit(118, y, 242, 18, () -> typing = n));
            button(g, keyName(Config.macroKey[i]), 366, y + 1, 34, BG, () -> binding = k -> Config.macroKey[n] = k);
        }
    }

    private void drawConfigs(GuiGraphics g) {
        for (int i = 1; i <= 3; i++) {
            int n = i;
            int y = 36 + i * 26;
            box(g, 118, y, 288, 20, BG);
            text(g, "Config " + i, 126, y + 6, Config.slot == i ? Config.accent : WHITE);
            button(g, "Load", 310, y + 2, 42, PANEL, () -> Config.load(n));
            button(g, "Save", 358, y + 2, 42, Config.accent, () -> {
                Config.slot = n;
                Config.save();
            });
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = (event.x() - left) / scale;
        double my = (event.y() - top) / scale;
        typing = -1;
        binding = null;
        // правая кнопка по функции открывает настройки
        if (event.button() == 1 && selected == null) {
            int y = 58;
            for (Module m : Client.MODULES) {
                if (m.category != tab) continue;
                if (mx >= 118 && mx < 406 && my >= y && my < y + 28) {
                    selected = m;
                    return true;
                }
                y += 32;
            }
        }
        for (Hit h : hits) {
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                h.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (binding != null) {
            binding.accept(key == 256 || key == 344 ? -1 : key);
            binding = null;
            return true;
        }
        if (typing >= 0) {
            String s = Config.macroText[typing];
            if (key == 259 && !s.isEmpty()) Config.macroText[typing] = s.substring(0, s.length() - 1);
            if (key == 256 || key == 257) typing = -1;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (typing < 0) return false;
        if (Config.macroText[typing].length() < 200) Config.macroText[typing] += event.codepointAsString();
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
