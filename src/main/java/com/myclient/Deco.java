package com.myclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class Deco extends Module {
    public enum Type { SKY, FALL, BUTTERFLY, PILLAR, MAGIC, FIREWORK, DOG, STEPS, HIT, SATELLITE }

    private record Mark(Vec3 pos, long time) {}

    private final Type type;
    private final List<Mark> marks = new ArrayList<>();
    private Vec3 dog;
    private long lastFrame;
    private double dogYaw;
    private VertexConsumer buf;
    private PoseStack.Pose pose;

    private Deco(String name, String desc, Category c, Type type, String... styleNames) {
        super(name, desc, c);
        this.type = type;
        this.styles = styleNames;
        if (type == Type.HIT) {
            AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
                if (level.isClientSide() && enabled) {
                    marks.add(new Mark(entity.position().add(0, entity.getBbHeight() / 2, 0), System.currentTimeMillis()));
                }
                return InteractionResult.PASS;
            });
        }
    }

    public static List<Module> all() {
        Category w = Category.WORLD, v = Category.VISUAL;
        return List.of(
                new Deco("Sky Shapes", "Фигуры в небе", w, Type.SKY, "Кольца", "Луна", "Планета", "Созвездия"),
                new Deco("Falling", "Что-то падает", w, Type.FALL, "Листья", "Сакура", "Конфетти", "Пепел"),
                new Deco("Butterflies", "Бабочки", w, Type.BUTTERFLY),
                new Deco("Light Pillars", "Столбы света", w, Type.PILLAR, "Тихие", "Волна"),
                new Deco("Magic Circle", "Круг под тобой", w, Type.MAGIC, "Звезда", "Руны", "Соты"),
                new Deco("Fireworks", "Салюты", w, Type.FIREWORK),
                new Deco("Dog", "Твой пёсик", v, Type.DOG, "Рыжая", "Чёрная", "Белая", "Серая"),
                new Deco("Footprints", "Следы", v, Type.STEPS, "Лапки", "Кружки"),
                new Deco("Hit Burst", "Вспышка при ударе", v, Type.HIT, "Искры", "Кольцо", "Крест"),
                new Deco("Satellites", "Спутники", v, Type.SATELLITE, "Мечи", "Кристаллы", "Сфера"));
    }

    @Override
    public void onDisable(Minecraft mc) {
        marks.clear();
        dog = null;
    }

    @Override
    public void onTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        marks.removeIf(m -> now - m.time > (type == Type.STEPS ? 5000 : 500));
        if (type == Type.STEPS && mc.player.onGround()) {
            Vec3 p = mc.player.position();
            if (marks.isEmpty() || marks.get(marks.size() - 1).pos.distanceTo(p) > 0.8) marks.add(new Mark(p, now));
        }
    }

    private int argb(int rgb, double a) {
        return ((int) (Math.max(0, Math.min(1, a)) * 230) << 24) | (rgb & 0xFFFFFF);
    }

    private int fade(double a) {
        return argb(rgb(), a);
    }

    private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        for (Vec3 v : new Vec3[]{a, b, c, d}) {
            buf.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(color);
        }
    }

    private void line(Vec3 a, Vec3 b, double w, int c) {
        Vec3 side = b.subtract(a).cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(w);
        Vec3 up = side.cross(b.subtract(a)).normalize().scale(w);
        quad(a.add(side), b.add(side), b.subtract(side), a.subtract(side), c);
        quad(a.add(up), b.add(up), b.subtract(up), a.subtract(up), c);
    }

    private void ring(Vec3 p, double r, int sides, double rot, double w, int c) {
        for (int i = 0; i < sides; i++) {
            line(at(p, r, rot + Math.PI * 2 * i / sides), at(p, r, rot + Math.PI * 2 * (i + 1) / sides), w, c);
        }
    }

    private static Vec3 at(Vec3 p, double r, double a) {
        return p.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private static double rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return v - Math.floor(v);
    }
      public void draw(Minecraft mc, PoseStack.Pose pose, VertexConsumer buf, float pt) {
        this.pose = pose;
        this.buf = buf;
        if (!visible(mc)) return;
        long now = System.currentTimeMillis();
        double t = (now % 1000000) / 1000.0;
        Vec3 p = mc.player.getPosition(pt);

        switch (type) {
            case SKY -> sky(p.add(0, 35, -40), t);
            case FALL -> {
                int[] colors = {0x6FBF4A, 0xFFA9D0, rgb(), 0x777777};
                for (int i = 0; i < 70; i++) {
                    double k = 8 - (rnd(i, 1) * 8 + t * 0.7) % 8;
                    Vec3 o = p.add(rnd(i, 2) * 20 - 10 + Math.sin(t + i) * 0.5, k - 0.5, rnd(i, 3) * 20 - 10);
                    Vec3 x = new Vec3(Math.cos(t * 3 + i) * 0.08 * size, Math.sin(t * 2 + i) * 0.05, Math.sin(t * 3 + i) * 0.08 * size);
                    Vec3 z = new Vec3(-x.z, 0.03, x.x);
                    int col = style % 4 == 2 ? java.awt.Color.HSBtoRGB((float) rnd(i, 4), 0.8f, 1f) : colors[style % 4];
                    quad(o.add(x), o.add(z), o.subtract(x), o.subtract(z), argb(col, Math.min(1, k)));
                }
            }
            case BUTTERFLY -> {
                for (int i = 0; i < 8; i++) {
                    double a = t * (0.4 + rnd(i, 1) * 0.4) + i;
                    Vec3 o = at(p, 2 + rnd(i, 2) * 3, a).add(0, 1 + Math.sin(t * 2 + i) * 0.5, 0);
                    Vec3 fwd = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.1 * size);
                    double flap = Math.sin(t * 14 + i);
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 wing = new Vec3(Math.cos(a) * s * 0.18, flap * 0.12, Math.sin(a) * s * 0.18).scale(size);
                        quad(o, o.add(wing).add(fwd), o.add(wing.scale(0.8)).subtract(fwd), o.subtract(fwd.scale(0.3)), fade(0.85));
                    }
                }
            }
            case PILLAR -> {
                for (int i = 0; i < 8; i++) {
                    Vec3 o = at(p, 14, Math.PI * 2 * i / 8);
                    double a = style % 2 == 0 ? 0.3 : 0.15 + 0.35 * Math.max(0, Math.sin(t * 2 - i * 0.8));
                    line(o, o.add(0, 30, 0), 0.15 * size, fade(a));
                    line(o, o.add(0, 30, 0), 0.04 * size, fade(a * 2));
                }
            }
            case MAGIC -> {
                Vec3 o = p.add(0, 0.04, 0);
                double r = 1.6 * size;
                ring(o, r, 48, 0, 0.015, fade(0.9));
                ring(o, r * 0.85, 48, 0, 0.01, fade(0.6));
                if (style % 3 == 0) {
                    for (int i = 0; i < 5; i++) {
                        double a = t + Math.PI * 2 * i / 5;
                        line(at(o, r * 0.85, a), at(o, r * 0.85, a + Math.PI * 4 / 5), 0.012, fade(0.9));
                    }
                } else if (style % 3 == 1) {
                    for (int i = 0; i < 12; i++) {
                        ring(at(o, r * 1.2, -t * 0.7 + Math.PI * 2 * i / 12), 0.12 * size, 3 + i % 3, t * 2, 0.008, fade(0.9));
                    }
                } else {
                    ring(o, r * 0.3, 6, t, 0.012, fade(1));
                    for (int i = 0; i < 6; i++) ring(at(o, r * 0.52, t + Math.PI * i / 3), r * 0.3, 6, t, 0.01, fade(0.8));
                }
            }
            case FIREWORK -> {
                for (int i = 0; i < 4; i++) {
                    double cycle = t * 0.45 + i / 4.0;
                    double k = cycle % 1;
                    int seed = (int) cycle * 7 + i;
                    Vec3 o = p.add(rnd(seed, 1) * 40 - 20, 14 + rnd(seed, 2) * 8, rnd(seed, 3) * 40 - 20);
                    int col = java.awt.Color.HSBtoRGB((float) rnd(seed, 4), 0.8f, 1f);
                    for (int j = 0; j < 40; j++) {
                        double y = 1 - 2 * (j + 0.5) / 40, r = Math.sqrt(1 - y * y), a = j * 2.399;
                        Vec3 d = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r).scale(5 * size * (1 - Math.pow(1 - k, 3)));
                        line(o.add(d.scale(0.8)).add(0, -k * k * 2, 0), o.add(d).add(0, -k * k * 2, 0), 0.05, argb(col, 1 - k));
                    }
                }
            }
            case DOG -> dog(mc, p, t, now);
            case STEPS -> {
                for (int i = 0; i < marks.size(); i++) {
                    Mark m = marks.get(i);
                    Vec3 o = m.pos.add((i % 2 - 0.5) * 0.3, 0.02, 0);
                    int c = fade(1 - (now - m.time) / 5000.0);
                    ring(o, 0.1 * size, 10, 0, 0.03 * size, c);
                    if (style % 2 == 0) {
                        for (int j = -1; j <= 1; j++) ring(o.add(j * 0.11 * size, 0, -0.18 * size), 0.03 * size, 6, 0, 0.015, c);
                    }
                }
            }
            case HIT -> {
                for (Mark m : marks) {
                    double k = Math.min(1, (now - m.time) / 500.0);
                    if (style % 3 == 0) {
                        for (int j = 0; j < 14; j++) {
                            Vec3 d = new Vec3(rnd(j, 1) - 0.5, rnd(j, 2) - 0.5, rnd(j, 3) - 0.5).normalize().scale(size);
                            line(m.pos.add(d.scale(k)), m.pos.add(d.scale(k + 0.3 * (1 - k))), 0.02, fade(1 - k));
                        }
                    } else if (style % 3 == 1) {
                        ring(m.pos, (0.3 + k) * size, 32, 0, 0.03, fade(1 - k));
                    } else {
                        line(m.pos.add(-k, -k, 0), m.pos.add(k, k, 0), 0.03 * size, fade(1 - k));
                        line(m.pos.add(-k, k, 0), m.pos.add(k, -k, 0), 0.03 * size, fade(1 - k));
                    }
                }
            }
            case SATELLITE -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 o = at(p, 1.1, t * 1.8 + Math.PI * i / 2).add(0, 1 + Math.sin(t * 3 + i) * 0.15, 0);
                    if (style % 3 == 0) {
                        line(o.add(0, -0.3 * size, 0), o.add(0, 0.35 * size, 0), 0.03 * size, fade(1));
                        line(o.add(-0.12 * size, -0.12 * size, 0), o.add(0.12 * size, -0.12 * size, 0), 0.025 * size, fade(1));
                    } else if (style % 3 == 1) {
                        for (int j = 0; j < 4; j++) {
                            Vec3 side = at(o, 0.12 * size, t * 3 + Math.PI * j / 2);
                            line(side, o.add(0, 0.22 * size, 0), 0.012, fade(1));
                            line(side, o.add(0, -0.22 * size, 0), 0.012, fade(1));
                        }
                    } else {
                        ring(p.add(0, 0.25 + i * 0.45, 0), 0.9 * size * (i == 0 || i == 3 ? 0.65 : 1), 32, t, 0.012, fade(0.6));
                    }
                }
            }
        }
    }
      private void sky(Vec3 o, double t) {
        switch (style % 4) {
            case 0 -> {
                for (int i = 1; i <= 3; i++) ring(o, i * 5 * size, 48, t * 0.1 * i, 0.2, fade(0.7));
            }
            case 1 -> {
                for (int i = -6; i <= 6; i++) {
                    double y = i * size, half = Math.sqrt(36 - i * i) * size;
                    line(o.add(half * 0.3, y, 0), o.add(half, y, 0), 0.5 * size, fade(0.9));
                }
            }
            case 2 -> {
                for (int i = -5; i <= 5; i++) {
                    double half = Math.sqrt(30 - i * i) * size;
                    line(o.add(-half, i * size, 0), o.add(half, i * size, 0), 0.5 * size, fade(0.8));
                }
                ring(o, 10 * size, 48, 0, 0.3, fade(0.9));
            }
            default -> {
                for (int i = 0; i < 20; i++) {
                    Vec3 a = o.add(rnd(i, 1) * 40 - 20, rnd(i, 2) * 14 - 7, rnd(i, 3) * 20);
                    Vec3 b = o.add(rnd(i + 1, 1) * 40 - 20, rnd(i + 1, 2) * 14 - 7, rnd(i + 1, 3) * 20);
                    ring(a, 0.25 * size, 4, t, 0.1, fade(0.6 + 0.4 * Math.sin(t * 3 + i)));
                    if (i % 5 != 4) line(a, b, 0.03, fade(0.35));
                }
            }
        }
    }

    // пёсик из кубиков: бегает следом, садится, виляет хвостом
    private void dog(Minecraft mc, Vec3 p, double t, long now) {
        double yaw = Math.toRadians(mc.player.getYRot());
        Vec3 goal = p.add(Math.cos(yaw) * -1.3, 0, Math.sin(yaw) * -1.3);
        double dt = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        if (dog == null || dog.distanceTo(goal) > 10) dog = goal;
        Vec3 move = goal.subtract(dog);
        boolean run = move.horizontalDistance() > 0.15;
        dog = dog.add(move.scale(1 - Math.exp(-dt * 4)));
        dogYaw = run ? Math.atan2(move.z, move.x) : yaw + Math.PI / 2;

        Vec3 f = new Vec3(Math.cos(dogYaw), 0, Math.sin(dogYaw));
        Vec3 r = new Vec3(-f.z, 0, f.x);
        int[] coats = {0xC9772E, 0x2B2B2B, 0xEFEFEF, 0x8D8D8D};
        int coat = coats[style % 4];
        double sit = run ? 0 : -0.12;
        double swing = run ? Math.sin(t * 14) * 0.1 : 0;

        cube(f, r, 0, 0.42 + sit / 2, 0, 0.32, 0.16, 0.17, coat);
        cube(f, r, 0.42, 0.66, 0, 0.16, 0.16, 0.16, coat);
        cube(f, r, 0.62, 0.61, 0, 0.09, 0.07, 0.08, coat);
        cube(f, r, 0.72, 0.64, 0, 0.02, 0.03, 0.04, 0x111111);
        for (int s = -1; s <= 1; s += 2) {
            cube(f, r, 0.4, 0.87, s * 0.12, 0.05, 0.08, 0.04, coat);
            cube(f, r, 0.585, 0.7, s * 0.08, 0.01, 0.025, 0.025, 0x111111);
            cube(f, r, 0.22 + swing * s, 0.14, s * 0.11, 0.06, 0.14, 0.05, coat);
            cube(f, r, -0.22 - swing * s, 0.14 + sit / 2, s * 0.11, 0.06, 0.14 + sit / 2, 0.05, coat);
        }
        double wag = Math.sin(t * 12) * 0.14;
        Vec3 base = local(f, r, -0.3, 0.52 + sit, 0);
        line(base, local(f, r, -0.55, 0.74 + sit, wag), 0.04 * size, argb(coat, 1));
    }

    private Vec3 local(Vec3 f, Vec3 r, double x, double y, double z) {
        return dog.add(f.scale(x * size)).add(r.scale(z * size)).add(0, y * size, 0);
    }

    private void cube(Vec3 f, Vec3 r, double x, double y, double z, double hx, double hy, double hz, int rgb) {
        Vec3[] v = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            v[i] = local(f, r, x + ((i & 1) == 0 ? -hx : hx), y + ((i & 2) == 0 ? -hy : hy), z + ((i & 4) == 0 ? -hz : hz));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        double[] light = {0.85, 0.85, 0.6, 1.0, 0.72, 0.92};
        for (int i = 0; i < 6; i++) {
            int[] q = faces[i];
            int c = 0xFF000000 | (int) ((rgb >> 16 & 255) * light[i]) << 16
                    | (int) ((rgb >> 8 & 255) * light[i]) << 8 | (int) ((rgb & 255) * light[i]);
            quad(v[q[0]], v[q[1]], v[q[2]], v[q[3]], c);
        }
    }
}
