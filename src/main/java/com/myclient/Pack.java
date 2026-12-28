package com.myclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class Pack extends Module {
    public enum Type { SNOW, FIREFLY, METEOR, AURORA, BUBBLE, HEART, RAIN, PULSE, TARGET, TIME, CLEAR, COMBO, DIST, HUDAIM }

    private final Type type;
    private int combo;
    private long lastHit;
    private double distance;
    private VertexConsumer buf;
    private PoseStack.Pose pose;

    private Pack(String name, String desc, Category c, Type type) {
        super(name, desc, c);
        this.type = type;
        if (type == Type.TARGET) styles = new String[]{"Кольцо", "Квадраты", "Орбита", "Корона"};
        if (type == Type.TIME) styles = new String[]{"День", "Закат", "Ночь", "Рассвет"};
        if (type == Type.COMBO || type == Type.DIST) {
            AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
                if (level.isClientSide() && entity instanceof LivingEntity) {
                    long now = System.currentTimeMillis();
                    combo = now - lastHit < 2000 ? combo + 1 : 1;
                    lastHit = now;
                    distance = player.getEyePosition().distanceTo(entity.getBoundingBox().getCenter());
                }
                return InteractionResult.PASS;
            });
        }
    }

    public static List<Module> all() {
        Category w = Category.WORLD, c = Category.COMBAT;
        return List.of(
                new Pack("Snow", "Снег", w, Type.SNOW),
                new Pack("Fireflies", "Светлячки", w, Type.FIREFLY),
                new Pack("Meteors", "Метеоры", w, Type.METEOR),
                new Pack("Aurora", "Северное сияние", w, Type.AURORA),
                new Pack("Bubbles", "Пузыри", w, Type.BUBBLE),
                new Pack("Hearts", "Сердечки", w, Type.HEART),
                new Pack("Neon Rain", "Неоновый дождь", w, Type.RAIN),
                new Pack("Ground Pulse", "Волны по земле", w, Type.PULSE),
                new Pack("Time", "Время суток", w, Type.TIME),
                new Pack("No Rain", "Без дождя", w, Type.CLEAR),
                new Pack("Target ESP", "Эффект на цели", c, Type.TARGET),
                new Pack("Combo", "Счётчик комбо", c, Type.COMBO),
                new Pack("Hit Distance", "Дистанция удара", c, Type.DIST),
                new Pack("Aim Info", "HP и тотемы у прицела", c, Type.HUDAIM));
    }

    @Override
    public void onTick(Minecraft mc) {
        if (type == Type.TIME) {
            long[] times = {6000, 12500, 18000, 23500};
            mc.level.setTimeFromServer(mc.level.getGameTime(), times[style % 4], false);
        }
        if (type == Type.CLEAR) mc.level.setRainLevel(0);
    }

    @Override
    public String text(Minecraft mc) {
        if (type == Type.COMBO) return "Combo: " + (System.currentTimeMillis() - lastHit < 2000 ? combo : 0);
        if (type == Type.DIST) return String.format("Hit: %.2f", distance);
        return null;
    }

    @Override
    public void onHud(Minecraft mc, GuiGraphics g) {
        if (type != Type.HUDAIM) {
            super.onHud(mc, g);
        } else if (mc.player != null) {
            String s = String.format("%.0f HP | %d T", mc.player.getHealth() + mc.player.getAbsorptionAmount(),
                    mc.player.getInventory().countItem(Items.TOTEM_OF_UNDYING));
            g.drawCenteredString(mc.font, s, g.guiWidth() / 2, g.guiHeight() / 2 + 10, rgb());
        }
    }

    private int fade(double a) {
        return ((int) (Math.max(0, Math.min(1, a)) * 220) << 24) | (rgb() & 0xFFFFFF);
    }

    private void vertex(Vec3 v, int c) {
        buf.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(c);
    }

    private void line(Vec3 a, Vec3 b, double w, int c) {
        Vec3 side = b.subtract(a).cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(w * size);
        Vec3 up = side.cross(b.subtract(a)).normalize().scale(w * size);
        for (Vec3 s : new Vec3[]{side, up}) {
            vertex(a.add(s), c);
            vertex(b.add(s), c);
            vertex(b.subtract(s), c);
            vertex(a.subtract(s), c);
        }
    }

    private void ring(Vec3 p, double r, double y, int sides, double rot, double w, int c) {
        for (int i = 0; i < sides; i++) {
            double a = rot + Math.PI * 2 * i / sides, b = rot + Math.PI * 2 * (i + 1) / sides;
            line(p.add(Math.cos(a) * r, y, Math.sin(a) * r), p.add(Math.cos(b) * r, y, Math.sin(b) * r), w, c);
        }
    }

    // псевдослучайное число 0..1
    private static double rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return v - Math.floor(v);
    }

    // держит точки в мире, а не на игроке
    private static double wrap(double seed, double center) {
        double d = (seed - center) % 24;
        if (d < 0) d += 24;
        return center + d - 12;
    }

    public void draw(Minecraft mc, PoseStack.Pose pose, VertexConsumer buf, float pt) {
        this.pose = pose;
        this.buf = buf;
        if (mc.level == null) return;
        double t = (System.currentTimeMillis() % 1000000) / 1000.0;
        Vec3 p = mc.player.getPosition(pt);

        if (type == Type.TARGET) {
            if (mc.crosshairPickEntity instanceof LivingEntity e) target(e.getPosition(pt), e.getBbHeight(), t);
            return;
        }
        if (type == Type.PULSE) {
            for (int i = 0; i < 3; i++) {
                double k = (t * 0.6 + i / 3.0) % 1;
                ring(p, 0.3 + k * 3, 0.05, 40, 0, 0.02, fade(1 - k));
            }
            return;
        }
        if (type == Type.AURORA) {
            for (int band = 0; band < 3; band++) {
                for (int i = -30; i < 30; i++) {
                    double y = 30 + band * 4;
                    Vec3 a = p.add(i * 2, y + Math.sin(i * 0.25 + t + band) * 3, -30 + band * 12);
                    Vec3 b = p.add(i * 2 + 2, y + Math.sin((i + 1) * 0.25 + t + band) * 3, -30 + band * 12);
                    line(a, b, 0.6, fade(0.35));
                }
            }
            return;
        }
        if (type == Type.METEOR) {
            for (int i = 0; i < 8; i++) {
                double k = (t * 0.35 + rnd(i, 1)) % 1;
                Vec3 a = p.add(rnd(i, 2) * 60 - 30 + k * 20, 40 - k * 25, rnd(i, 3) * 60 - 30);
                line(a, a.add(-2.5, 3, 0), 0.08, fade(Math.sin(k * Math.PI)));
            }
            return;
        }
        if (type == Type.TIME || type == Type.CLEAR || type == Type.COMBO || type == Type.DIST || type == Type.HUDAIM) return;

        for (int i = 0; i < 60; i++) {
            double speed = switch (type) {
                case SNOW -> -0.8;
                case RAIN -> -9;
                case BUBBLE, HEART -> 0.6;
                default -> 0;
            };
            double k = (rnd(i, 1) * 10 + t * speed) % 10;
            if (k < 0) k += 10;
            Vec3 o = new Vec3(wrap(rnd(i, 2) * 24, p.x) + Math.sin(t + i) * 0.3, p.y - 1 + k,
                    wrap(rnd(i, 3) * 24, p.z) + Math.cos(t * 0.8 + i) * 0.3);
            int c = fade(Math.min(1, Math.min(k, 10 - k) / 2));
            switch (type) {
                case SNOW -> {
                    line(o.add(-0.05, 0, 0), o.add(0.05, 0, 0), 0.01, c);
                    line(o.add(0, -0.05, 0), o.add(0, 0.05, 0), 0.01, c);
                }
                case RAIN -> line(o, o.add(0, 0.7, 0), 0.01, c);
                case BUBBLE -> ring(o, 0.09, 0, 10, t, 0.008, c);
                case HEART -> {
                    line(o, o.add(-0.1, 0.1, 0), 0.02, c);
                    line(o.add(-0.1, 0.1, 0), o.add(0, 0.14, 0), 0.02, c);
                    line(o.add(0, 0.14, 0), o.add(0.1, 0.1, 0), 0.02, c);
                    line(o.add(0.1, 0.1, 0), o, 0.02, c);
                }
                default -> line(o, o.add(0, 0.05, 0), 0.025, fade(0.5 + Math.sin(t * 3 + i) * 0.5));
            }
        }
    }

    private void target(Vec3 p, double h, double t) {
        switch (style % 4) {
            case 0 -> ring(p, 0.7, (Math.sin(t * 2.5) + 1) * h / 2, 36, 0, 0.025, fade(1));
            case 1 -> {
                ring(p, 0.8, h * 0.3, 4, t * 2, 0.025, fade(1));
                ring(p, 0.8, h * 0.7, 4, -t * 2, 0.025, fade(1));
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) {
                    ring(p.add(Math.cos(t * 3 + i * 2.1) * 0.8, h / 2 + Math.sin(t * 2 + i) * 0.5,
                            Math.sin(t * 3 + i * 2.1) * 0.8), 0.08, 0, 8, t, 0.02, fade(1));
                }
            }
            default -> ring(p, 0.4, h + 0.3, 5, t * 1.5, 0.03, fade(1));
        }
    }
}
