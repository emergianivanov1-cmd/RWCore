package com.myclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class Effect extends Module {
    public enum Type { JUMP, TRAIL, AURA, HEAD, WINGS, KILL, SOUND, BLOCK }

    private record Burst(Vec3 pos, long time, boolean landing) {}

    public final Type type;
    private final List<Burst> bursts = new ArrayList<>();
    private boolean ground = true;
    private double angle = 0.3, lastAngle = 0.3, speed;
    private int ticks;
    private VertexConsumer buf;
    private PoseStack.Pose pose;

    public Effect(String name, String desc, Type type) {
        super(name, desc, Category.VISUAL);
        this.type = type;
        styles = switch (type) {
            case JUMP -> new String[]{"Круги", "Волна", "Молнии", "Квадраты", "Звезда", "Спираль", "Лучи"};
            case TRAIL -> new String[]{"Лента", "Две линии", "Кольца", "ДНК"};
            case AURA -> new String[]{"Орбита", "Кольца"};
            case HEAD -> new String[]{"Шляпа", "Нимб", "Корона"};
            case KILL -> new String[]{"Молнии", "Круги", "Спираль", "Лучи"};
            case SOUND -> new String[]{"Уровень", "Опыт", "Гром", "Наковальня"};
            default -> new String[]{};
        };
    }

    @Override
    public void onDisable(Minecraft mc) {
        bursts.clear();
    }

    @Override
    public void onTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        bursts.removeIf(b -> now - b.time > (type == Type.TRAIL ? 700 : 1200));
        boolean on = mc.player.onGround();
        Vec3 v = mc.player.getDeltaMovement();
        if (type == Type.TRAIL) bursts.add(new Burst(mc.player.position(), now, false));
        if (type == Type.JUMP) {
            if (ground && !on && v.y > 0) bursts.add(new Burst(mc.player.position(), now, false));
            if (!ground && on) bursts.add(new Burst(mc.player.position(), now, true));
        }
        if (type == Type.WINGS) {
            ticks++;
            lastAngle = angle;
            double move = Math.sqrt(v.horizontalDistanceSqr());
            double target = 0.35 + Math.sin(ticks * (on ? 0.12 : 0.6)) * (on ? 0.1 : 0.45)
                    + move * 1.6 - (on ? 0 : v.y * 0.8);
            speed = (speed + (target - angle) * 0.18) * 0.75;
            angle += speed;
        }
        ground = on;
    }

    public void kill(Minecraft mc, Vec3 pos) {
        if (type == Type.KILL) bursts.add(new Burst(pos, System.currentTimeMillis(), false));
        if (type == Type.SOUND) {
            SoundEvent s = switch (style % 4) {
                case 1 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
                case 2 -> SoundEvents.LIGHTNING_BOLT_THUNDER;
                case 3 -> SoundEvents.ANVIL_LAND;
                default -> SoundEvents.PLAYER_LEVELUP;
            };
            mc.player.playSound(s, 1f, 1f);
        }
    }

    private int fade(double a) {
        int alpha = (int) (Math.max(0, Math.min(1, a)) * 230);
        return (alpha << 24) | (rgb() & 0xFFFFFF);
    }

    private void vertex(Vec3 v, int c) {
        buf.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(c);
    }

    private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        vertex(a, color);
        vertex(b, color);
        vertex(c, color);
        vertex(d, color);
    }

    private void line(Vec3 a, Vec3 b, double w, int c) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-6) return;
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(w * size);
        Vec3 up = side.cross(dir).normalize().scale(w * size);
        quad(a.add(side), b.add(side), b.subtract(side), a.subtract(side), c);
        quad(a.add(up), b.add(up), b.subtract(up), a.subtract(up), c);
    }

    private static Vec3 around(Vec3 p, double r, double a, double y) {
        return p.add(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private void shape(Vec3 p, double r, double y, int sides, double rot, double w, int c) {
        for (int i = 0; i < sides; i++) {
            line(around(p, r, rot + Math.PI * 2 * i / sides, y),
                    around(p, r, rot + Math.PI * 2 * (i + 1) / sides, y), w, c);
        }
    }
        // 0 круги, 1 волна, 2 молнии, 3 квадраты, 4 звезда, 5 спираль, 6 лучи
    private void burst(int kind, Vec3 o, double t, long now) {
        double ease = 1 - Math.pow(1 - t, 3);
        double r = ease * size;
        int c = fade(1 - t);
        switch (kind) {
            case 0 -> {
                shape(o, 1.6 * r, 0, 40, 0, 0.03, c);
                shape(o, 0.8 * r, 0, 32, 0, 0.02, c);
            }
            case 1 -> {
                for (int k = 0; k < 4; k++) {
                    double e = ease - k * 0.18;
                    if (e > 0) shape(o, 2.2 * e * size, Math.sin(e * Math.PI) * 0.35, 40, 0, 0.025, c);
                }
            }
            case 2 -> {
                for (int i = 0; i < 5; i++) {
                    double a = Math.PI * 2 * i / 5;
                    Vec3 last = around(o, 1.2 * size, a, 2.6);
                    for (int s = 1; s <= 7; s++) {
                        double j = Math.sin(s * 91.7 + i * 13.3 + now / 60) * 0.22;
                        Vec3 next = around(o, 1.2 * size + j, a + j, 2.6 - s * 2.6 / 7);
                        line(last, next, 0.02, c);
                        last = next;
                    }
                }
            }
            case 3 -> {
                shape(o, 1.5 * r, 0, 4, t * 4, 0.03, c);
                shape(o, 0.9 * r, 0, 4, -t * 4, 0.025, c);
            }
            case 4 -> {
                for (int i = 0; i < 5; i++) {
                    double a = t * 3 + Math.PI * 2 * i / 5;
                    line(around(o, 1.5 * r, a, 0), around(o, 1.5 * r, a + Math.PI * 4 / 5, 0), 0.025, c);
                }
            }
            case 5 -> {
                for (int k = 0; k < 2; k++) {
                    for (int i = 0; i < 30 * ease; i++) {
                        double a = t * 6 + k * Math.PI + i * 0.3;
                        line(around(o, 0.8 * size, a, i * 0.07), around(o, 0.8 * size, a + 0.3, (i + 1) * 0.07), 0.025, c);
                    }
                }
            }
            default -> {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    line(around(o, 2 * r, a, 0), around(o, (2 * ease + 0.7 * (1 - t)) * size, a, 0.1), 0.03, c);
                }
            }
        }
    }

    public void draw(Minecraft mc, PoseStack.Pose pose, VertexConsumer buf, float pt) {
        this.pose = pose;
        this.buf = buf;
        boolean first = mc.options.getCameraType().isFirstPerson();
        if (!visible(mc)) return;
        if ((type == Type.HEAD || type == Type.WINGS) && first && view != 1) return;

        long now = System.currentTimeMillis();
        double time = (now % 1000000) / 1000.0;
        Vec3 p = mc.player.getPosition(pt);
        double h = mc.player.getBbHeight();

        switch (type) {
            case JUMP -> {
                for (Burst b : bursts) {
                    double t = (now - b.time) / 1200.0;
                    // при приземлении - только маленький круг
                    if (t <= 1) burst(b.landing ? 0 : style % 7, b.pos.add(0, 0.05, 0), t, now);
                }
            }
            case KILL -> {
                int[] kinds = {2, 0, 5, 6};
                for (Burst b : bursts) {
                    double t = (now - b.time) / 1200.0;
                    if (t <= 1) burst(kinds[style % 4], b.pos.add(0, 0.05, 0), t, now);
                }
            }
            case TRAIL -> trail(p, time);
            case AURA -> {
                if (style % 2 == 0) {
                    for (int i = 0; i < 3; i++) {
                        for (int s = 0; s < 8; s++) {
                            double a = time * 3 + Math.PI * 2 * i / 3 - s * 0.13;
                            line(around(p, 0.9, a, 1 + Math.sin(a * 2) * 0.3),
                                    around(p, 0.9, a - 0.13, 1 + Math.sin((a - 0.13) * 2) * 0.3), 0.04, fade(1 - s / 8.0));
                        }
                    }
                } else {
                    for (int i = 0; i < 2; i++) {
                        shape(p, 0.7 * size, (Math.sin(time * 2 + i * Math.PI) + 1) * h / 2, 36, 0, 0.02, fade(0.8));
                    }
                }
            }
            case HEAD -> head(p, h, time);
            case WINGS -> wings(mc, p, pt);
            case BLOCK -> {
                if (mc.hitResult instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) box(hit.getBlockPos());
            }
            default -> {}
        }
    }

    private void trail(Vec3 p, double time) {
        for (int i = 1; i < bursts.size(); i++) {
            Vec3 a = bursts.get(i - 1).pos;
            Vec3 b = i == bursts.size() - 1 ? p : bursts.get(i).pos;
            int c = fade((double) i / bursts.size() * 0.8);
            switch (style % 4) {
                case 0 -> quad(a.add(0, 0.1, 0), b.add(0, 0.1, 0), b.add(0, 0.1 + 0.9 * size, 0), a.add(0, 0.1 + 0.9 * size, 0), c);
                case 1 -> {
                    line(a.add(0, 0.3, 0), b.add(0, 0.3, 0), 0.03, c);
                    line(a.add(0, 1.3, 0), b.add(0, 1.3, 0), 0.03, c);
                }
                case 2 -> {
                    if (i % 3 == 0 && a.distanceToSqr(b) > 0.001) shape(b, 0.4 * size, 0.1, 20, 0, 0.015, c);
                }
                default -> {
                    double ph = i * 0.6 + time * 4;
                    for (int s = 0; s < 2; s++) {
                        double k = ph + s * Math.PI;
                        line(around(a, 0.4 * size, k - 0.6, 0.9 + Math.sin(k - 0.6) * 0.4),
                                around(b, 0.4 * size, k, 0.9 + Math.sin(k) * 0.4), 0.025, c);
                    }
                }
            }
        }
    }

    private void head(Vec3 p, double h, double time) {
        if (style % 3 == 0) {
            Vec3 top = p.add(0, h + 0.35, 0);
            for (int i = 0; i < 32; i++) {
                Vec3 a = around(p, 0.6 * size, Math.PI * 2 * i / 32, h + 0.05);
                Vec3 b = around(p, 0.6 * size, Math.PI * 2 * (i + 1) / 32, h + 0.05);
                quad(a, b, top, top, fade(0.55));
                line(a, b, 0.012, fade(1));
            }
        } else if (style % 3 == 1) {
            shape(p, 0.35 * size, h + 0.3 + Math.sin(time * 2) * 0.05, 32, 0, 0.025, fade(1));
        } else {
            double y = h + 0.1;
            shape(p, 0.3 * size, y, 16, 0, 0.025, fade(1));
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8;
                Vec3 tip = around(p, 0.33 * size, a, y + 0.25 * size);
                line(around(p, 0.3 * size, a - 0.3, y), tip, 0.015, fade(1));
                line(tip, around(p, 0.3 * size, a + 0.3, y), 0.015, fade(1));
            }
        }
    }
    private void wings(Minecraft mc, Vec3 p, float pt) {
        double yaw = Math.toRadians(mc.player.getPreciseBodyRotation(pt));
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 root = p.add(back.scale(0.18)).add(0, mc.player.isCrouching() ? 1.05 : 1.3, 0);
        double flap = lastAngle + (angle - lastAngle) * pt;
        int base = color == 0 ? 0xFFFFFF : color & 0xFFFFFF;

        // три слоя перьев: длинные, средние, короткие
        double[] length = {1.0, 0.65, 0.38};
        double[] shade = {0.82, 0.91, 1.0};
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = right.scale(side * Math.cos(flap)).add(back.scale(Math.sin(flap)));
            for (int layer = 0; layer < 3; layer++) {
                for (int i = 0; i < 14; i++) {
                    double s = i / 13.0;
                    double u = 0.08 + 1.15 * s;
                    double v = 0.42 * Math.sin(s * 2.2);
                    double du = s * s;
                    double dv = -(1 - 0.65 * s * s);
                    double n = Math.sqrt(du * du + dv * dv);
                    du /= n;
                    dv /= n;
                    double len = (0.4 + 0.45 * s) * length[layer];
                    double depth = layer * 0.015 + i * 0.001;
                    Vec3 a = point(root, out, back, u, v, depth);
                    Vec3 end = point(root, out, back, u + du * len, v + dv * len, depth);
                    Vec3 m1 = point(root, out, back, u + du * len * 0.75 - dv * 0.07, v + dv * len * 0.75 + du * 0.07, depth);
                    Vec3 m2 = point(root, out, back, u + du * len * 0.75 + dv * 0.07, v + dv * len * 0.75 - du * 0.07, depth);
                    double k = shade[layer] * (i % 2 == 0 ? 1 : 0.95);
                    int r = (int) ((base >> 16 & 255) * k);
                    int g = (int) ((base >> 8 & 255) * k);
                    int bl = (int) ((base & 255) * k);
                    quad(a, m1, end, m2, 0xFF000000 | r << 16 | g << 8 | bl);
                }
            }
        }
    }

    private Vec3 point(Vec3 root, Vec3 out, Vec3 back, double u, double v, double depth) {
        return root.add(out.scale(u * size)).add(0, v * size, 0).add(back.scale(depth));
    }

    private void box(BlockPos b) {
        Vec3 o = new Vec3(b.getX() - 0.003, b.getY() - 0.003, b.getZ() - 0.003);
        double s = 1.006;
        int c = fade(1);
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                line(o.add(0, i * s, j * s), o.add(s, i * s, j * s), 0.008, c);
                line(o.add(i * s, 0, j * s), o.add(i * s, s, j * s), 0.008, c);
                line(o.add(i * s, j * s, 0), o.add(i * s, j * s, s), 0.008, c);
            }
        }
    }
}
