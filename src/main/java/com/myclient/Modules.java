package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Modules {
    public static class Coords extends Module {
        public Coords() {
            super("Coords", "Твои координаты", Category.HUD);
            y = 17;
        }

        @Override
        public String text(Minecraft mc) {
            if (mc.player == null) return null;
            return "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
        }
    }

    public static class Clock extends Module {
        public Clock() {
            super("Clock", "Реальное время", Category.MISC);
            y = 29;
        }

        @Override
        public String text(Minecraft mc) {
            return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        }
    }

    public static class Crosshair extends Module {
        public Crosshair() {
            super("Crosshair", "Свой прицел", Category.VISUAL);
        }

        @Override
        public void onHud(Minecraft mc, GuiGraphics g) {
            if (!mc.options.getCameraType().isFirstPerson()) return;
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            int s = Math.round(4 * size);
            g.fill(cx - s, cy, cx + s + 1, cy + 1, rgb());
            g.fill(cx, cy - s, cx + 1, cy + s + 1, rgb());
        }
    }

    public static class Trail extends Module {
        public Trail() {
            super("Trail", "След за тобой", Category.VISUAL);
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.player.getDeltaMovement().horizontalDistanceSqr() < 0.001) return;
            mc.level.addParticle(new DustParticleOptions(rgb() & 0xFFFFFF, size),
                    mc.player.getX(), mc.player.getY() + 0.2, mc.player.getZ(), 0, 0, 0);
        }
    }

    public static class JumpCircle extends Module {
        private boolean ground = true;

        public JumpCircle() {
            super("Jump Circle", "Круг при прыжке", Category.VISUAL);
        }

        @Override
        public void onTick(Minecraft mc) {
            if (ground && !mc.player.onGround() && mc.player.getDeltaMovement().y > 0) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    mc.level.addParticle(new DustParticleOptions(rgb() & 0xFFFFFF, size),
                            mc.player.getX() + Math.cos(a) * 0.8, mc.player.getY(),
                            mc.player.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
                }
            }
            ground = mc.player.onGround();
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
