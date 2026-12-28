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
    private static final String[] VIEWS = {"1 и 3 лицо", "1 лицо", "3 лицо"};

    private record Hit(int x, int y, int w, int h, Runnable action, Runnable right) {}

    private final List<Hit> hits = new ArrayList<>();
    private Category tab = Category.HUD;
    private Module selected;
    private IntConsumer binding;
    private int typing = -1;
    private float scale = 1, left, top;

    public Menu() {
        super(Component.literal("RWCore client"));
    }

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
        hits.add(new Hit(x, y, w, 16, action, null));
    }

    private void dots(GuiGraphics g, int x, int y, int current, IntConsumer pick) {
        for (int color : COLORS) {
            if (color == current) box(g, x - 2, y - 2, 14, 14, GRAY);
            box(g, x, y, 10, 10, color);
            hits.add(new Hit(x, y - 2, 14, 14, () -> pick.accept(color), null));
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
            box(g, 8, y, 96, 17, c == tab ? Config.accent : PANEL);
            text(g, c.title, 20, y + 5, WHITE);
            hits.add(new Hit(8, y, 96, 17, () -> {
                tab = c;
                selected = null;
            }, null));
            y += 18;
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
        int i = 0;
        for (Module m : Client.MODULES) {
            Category category = m instanceof ShiftTap ? Category.COMBAT : m.category;
            if (category != tab) continue;
            int x = 118 + (i % 2) * 146;
            int y = 58 + (i / 2) * 16;
            box(g, x, y, 124, 14, m.enabled ? Config.accent : BG);
            text(g, m.name, x + 5, y + 3, WHITE);
            hits.add(new Hit(x, y, 124, 14, m::toggle, () -> selected = m));
            box(g, x + 126, y, 16, 14, BG);
            text(g, "...", x + 130, y + 2, GRAY);
            hits.add(new Hit(x + 126, y, 16, 14, () -> selected = m, null));
            i++;
        }
    }

    private void drawSettings(GuiGraphics g) {
        Module m = selected;
        text(g, m.desc, 120, 58, GRAY);
        dots(g, 120, 76, m.color, c -> m.color = c);
        button(g, "Как у клиента", 120, 94, 90, m.color == 0 ? Config.accent : BG, () -> m.color = 0);
        text(g, "Размер: " + m.size, 120, 122, GRAY);
        button(g, "-", 200, 118, 20, BG, () -> m.size = Math.max(0.5f, m.size - 0.25f));
        button(g, "+", 224, 118, 20, BG, () -> m.size = Math.min(3f, m.size + 0.25f));
        text(g, "Бинд", 120, 144, GRAY);
        button(g, keyName(m.key), 200, 140, 44, BG, () -> binding = k -> m.key = k);
        if (m.styles.length > 0) {
            button(g, "< " + m.styles[m.style % m.styles.length] + " >", 260, 118, 140, BG,
                    () -> m.style = (m.style + 1) % m.styles.length);
        }
        if (m.category == Category.VISUAL) {
            button(g, VIEWS[m.view % 3], 260, 140, 140, BG, () -> m.view = (m.view + 1) % 3);
        }
        button(g, "Назад", 120, 164, 60, BG, () -> selected = null);
    }

    private void drawMacros(GuiGraphics g) {
        text(g, "Нажми на поле и введи текст или /команду", 120, 60, GRAY);
        for (int i = 0; i < 3; i++) {
            int n = i;
            int y = 76 + i * 26;
            box(g, 118, y, 242, 18, typing == i ? 0xFF2E2745 : BG);
            String s = font.plainSubstrByWidth(Config.macroText[i], 225);
            text(g, typing == i ? s + "_" : s, 124, y + 5, WHITE);
            hits.add(new Hit(118, y, 242, 18, () -> typing = n, null));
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
        for (Hit h : hits) {
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                if (event.button() == 1 && h.right != null) h.right.run();
                else h.action.run();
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
