package com.myclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class Effect extends Module {
    public enum Type { CIRCLE, WAVE, THUNDER, SQUARE, STAR, SPIRAL, LANDING, TRAIL, HAT, HALO, ORBIT, RINGS, WINGS, BLOCK }

    private record Burst(Vec3 pos, long time) {}

    private final Type type;
    private final List<Burst> bursts = new ArrayList<>();
    private boolean ground = true;
    private VertexConsumer buf;
    private PoseStack.Pose pose;

    public Effect(String name, String desc, Type type) {
        super(name, desc, Category.VISUAL);
        this.type = type;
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
        if (type == Type.TRAIL) {
            bursts.add(new Burst(mc.player.position(), now));
        } else {
            boolean jumped = ground && !on && mc.player.getDeltaMovement().y > 0;
            boolean landed = !ground && on;
            if (type == Type.LANDING ? landed : jumped) bursts.add(new Burst(mc.player.position(), now));
        }
        ground = on;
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

    // линия из двух скрещенных лент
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

    private static Vec3 around(Vec3 p, double r, double angle, double y) {
        return p.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }

    private void shape(Vec3 p, double r, double y, int sides, double rot, double w, int c) {
        for (int i = 0; i < sides; i++) {
            line(around(p, r, rot + Math.PI * 2 * i / sides, y),
                    around(p, r, rot + Math.PI * 2 * (i + 1) / sides, y), w, c);
        }
    }

    public void draw(Minecraft mc, PoseStack.Pose pose, VertexConsumer buf, float pt) {
        this.pose = pose;
        this.buf = buf;
        long now = System.currentTimeMillis();
        double time = (now % 1000000) / 1000.0;
        Vec3 p = mc.player.getPosition(pt);
        double h = mc.player.getBbHeight();

        if (type == Type.TRAIL) {
            for (int i = 1; i < bursts.size(); i++) {
                Vec3 a = bursts.get(i - 1).pos;
                Vec3 b = i == bursts.size() - 1 ? p : bursts.get(i).pos;
                int c = fade((double) i / bursts.size() * 0.7);
                quad(a.add(0, 0.1, 0), b.add(0, 0.1, 0), b.add(0, 0.1 + 0.9 * size, 0), a.add(0, 0.1 + 0.9 * size, 0), c);
            }
            return;
        }
        if (type == Type.BLOCK) {
            if (mc.hitResult instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) box(hit.getBlockPos());
            return;
        }

        for (Burst burst : bursts) {
            double t = (now - burst.time) / 1200.0;
            if (t > 1) continue;
            double ease = 1 - Math.pow(1 - t, 3);
            Vec3 o = burst.pos.add(0, 0.05, 0);
            int c = fade(1 - t);
            switch (type) {
                case CIRCLE -> {
                    shape(o, 1.6 * ease * size, 0, 40, 0, 0.03, c);
                    shape(o, 0.8 * ease * size, 0, 32, 0, 0.02, c);
                }
                case WAVE -> {
                    for (int k = 0; k < 4; k++) {
                        double e = ease - k * 0.18;
                        if (e > 0) shape(o, 2.2 * e * size, Math.sin(e * Math.PI) * 0.35, 40, 0, 0.025, c);
                    }
                }
                case SQUARE -> {
                    shape(o, 1.5 * ease * size, 0, 4, t * 4, 0.03, c);
                    shape(o, 0.9 * ease * size, 0, 4, -t * 4, 0.025, c);
                }
                case STAR -> {
                    for (int i = 0; i < 5; i++) {
                        double a = t * 3 + Math.PI * 2 * i / 5;
                        line(around(o, 1.5 * ease * size, a, 0),
                                around(o, 1.5 * ease * size, a + Math.PI * 4 / 5, 0), 0.025, c);
                    }
                }
                case SPIRAL -> {
                    for (int k = 0; k < 2; k++) {
                        for (int i = 0; i < 30 * ease; i++) {
                            double a = t * 6 + k * Math.PI + i * 0.3;
                            line(around(o, 0.8 * size, a, i * 0.07),
                                    around(o, 0.8 * size, a + 0.3, (i + 1) * 0.07), 0.025, c);
                        }
                    }
                }
                case THUNDER -> {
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
                case LANDING -> {
                    for (int i = 0; i < 12; i++) {
                        double a = Math.PI * 2 * i / 12;
                        line(around(o, 2 * ease * size, a, 0),
                                around(o, (2 * ease + 0.7 * (1 - t)) * size, a, 0.1), 0.03, c);
                    }
                }
                default -> {}
            }
        }

        boolean hidden = mc.options.getCameraType().isFirstPerson();
        if (type == Type.HAT && !hidden) {
            Vec3 top = p.add(0, h + 0.35, 0);
            for (int i = 0; i < 32; i++) {
                Vec3 a = around(p, 0.6 * size, Math.PI * 2 * i / 32, h + 0.05);
                Vec3 b = around(p, 0.6 * size, Math.PI * 2 * (i + 1) / 32, h + 0.05);
                quad(a, b, top, top, fade(0.55));
                line(a, b, 0.012, fade(1));
            }
        }
        if (type == Type.HALO && !hidden) {
            shape(p, 0.35 * size, h + 0.3 + Math.sin(time * 2) * 0.05, 32, 0, 0.025, fade(1));
        }
        if (type == Type.ORBIT) {
            for (int i = 0; i < 3; i++) {
                for (int s = 0; s < 8; s++) {
                    double a = time * 3 + Math.PI * 2 * i / 3 - s * 0.13;
                    line(around(p, 0.9, a, 1 + Math.sin(a * 2) * 0.3),
                            around(p, 0.9, a - 0.13, 1 + Math.sin((a - 0.13) * 2) * 0.3), 0.04, fade(1 - s / 8.0));
                }
            }
        }
        if (type == Type.RINGS) {
            for (int i = 0; i < 2; i++) {
                double y = (Math.sin(time * 2 + i * Math.PI) + 1) * h / 2;
                shape(p, 0.7 * size, y, 36, 0, 0.02, fade(0.8));
            }
        }
        if (type == Type.WINGS && !hidden) {
            double yaw = Math.toRadians(mc.player.getPreciseBodyRotation(pt));
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
            Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            Vec3 root = p.add(back.scale(0.2)).add(0, 1.25, 0);
            double flap = 0.3 + Math.sin(time * 4) * 0.25;
            for (int s = -1; s <= 1; s += 2) {
                Vec3 out = right.scale(s).add(back.scale(flap)).normalize().scale(size);
                Vec3 top = root.add(out.scale(0.8)).add(0, 0.6, 0);
                Vec3 tip = root.add(out.scale(1.5)).add(0, 0.15, 0);
                Vec3 low = root.add(out.scale(0.7)).add(0, -0.55, 0);
                quad(root, top, tip, low, fade(0.4));
                line(root, top, 0.02, fade(1));
                line(top, tip, 0.02, fade(1));
                line(tip, low, 0.02, fade(1));
                line(low, root, 0.02, fade(1));
            }
        }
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
