package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Modules {
    public static class Coords extends Module {
        public Coords() {
            super("Coords", "Твои координаты", Category.HUD);
        }

        @Override
        public void onHud(Minecraft mc, GuiGraphics g) {
            if (mc.player == null) return;
            String s = "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            g.drawString(mc.font, s, 5, 17, Config.accent, true);
        }
    }

    public static class Clock extends Module {
        public Clock() {
            super("Clock", "Реальное время", Category.MISC);
        }

        @Override
        public void onHud(Minecraft mc, GuiGraphics g) {
            String s = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            g.drawString(mc.font, s, 5, 29, Config.accent, true);
        }
    }

    public static class Dot extends Module {
        public Dot() {
            super("Crosshair Dot", "Цветная точка в прицеле", Category.VISUAL);
        }

        @Override
        public void onHud(Minecraft mc, GuiGraphics g) {
            int x = g.guiWidth() / 2;
            int y = g.guiHeight() / 2;
            g.fill(x - 1, y - 1, x + 1, y + 1, Config.accent);
        }
    }

    public static class Sprint extends Module {
        public Sprint() {
            super("AutoSprint", "Всегда бежать", Category.MOVEMENT);
        }

        @Override
        public void onTick(Minecraft mc) {
            mc.options.keySprint.setDown(true);
        }

        @Override
        public void onDisable(Minecraft mc) {
            mc.options.keySprint.setDown(false);
        }
    }
}
