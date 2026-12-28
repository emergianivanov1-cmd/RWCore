package com.myclient;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class Client implements ClientModInitializer {
    private static final Module CROSSHAIR = new Crosshair();
    public static final List<Module> MODULES = create();

    private final boolean[] macroHeld = new boolean[3];
    private LivingEntity target;
    private long hitTime;

    private static List<Module> create() {
        List<Module> list = new ArrayList<>(List.of(
                new FpsModule(),
                new Modules.Coords(),
                new Modules.Clock(),
                new Modules.Sprint(),
                new ShiftTap(),
                CROSSHAIR,
                new Effect("Jump Circle", "Эффекты прыжка", Effect.Type.JUMP),
                new Effect("Trail", "След", Effect.Type.TRAIL),
                new Effect("Aura", "Вокруг тебя", Effect.Type.AURA),
                new Effect("Head", "На голове", Effect.Type.HEAD),
                new Effect("Wings", "Крылья", Effect.Type.WINGS),
                new Effect("Kill Effect", "Эффект убийства", Effect.Type.KILL),
                new Effect("Kill Sound", "Звук убийства", Effect.Type.SOUND),
                new Effect("Block Glow", "Обводка блока", Effect.Type.BLOCK)));
        list.addAll(Extra.all());
        list.addAll(Pack.all());
        list.addAll(Deco.all());
        for (int i = 0; i < list.size(); i++) list.get(i).y = 5 + (i % 20) * 12;
        return list;
    }

    @Override
    public void onInitializeClient() {
        Config.load(1);

        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.myclient.menu", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity living) {
                target = living;
                hitTime = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) mc.setScreen(new Menu());
            if (mc.player == null || mc.level == null) return;

            if (target != null) {
                if (target.isDeadOrDying()) {
                    for (Module m : MODULES) {
                        if (m.enabled && m instanceof Effect e) e.kill(mc, target.position());
                    }
                    target = null;
                } else if (System.currentTimeMillis() - hitTime > 5000) {
                    target = null;
                }
            }

            for (Module m : MODULES) {
                boolean down = pressed(mc, m.key);
                if (down && !m.held) m.toggle();
                m.held = down;
                if (m.enabled) m.onTick(mc);
            }

            for (int i = 0; i < 3; i++) {
                boolean down = pressed(mc, Config.macroKey[i]);
                if (down && !macroHeld[i]) send(mc, Config.macroText[i]);
                macroHeld[i] = down;
            }
        });

        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            Vec3 cam = context.worldState().cameraRenderState.pos;
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            context.matrices().pushPose();
            context.matrices().translate(-cam.x, -cam.y, -cam.z);
            VertexConsumer buf = context.consumers().getBuffer(RenderTypes.debugQuads());
            for (Module m : MODULES) {
                if (!m.enabled) continue;
                if (m instanceof Effect e) e.draw(mc, context.matrices().last(), buf, pt);
                if (m instanceof Pack p) p.draw(mc, context.matrices().last(), buf, pt);
                if (m instanceof Deco d) d.draw(mc, context.matrices().last(), buf, pt);
            }
            context.matrices().popPose();
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!CROSSHAIR.enabled || !CROSSHAIR.visible(mc)) vanilla.render(g, delta);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("myclient", "hud"),
                (g, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    for (Module m : MODULES) if (m.enabled) m.onHud(mc, g);
                });
    }

    private static boolean pressed(Minecraft mc, int key) {
        return key >= 0 && mc.screen == null && InputConstants.isKeyDown(mc.getWindow(), key);
    }

    private static void send(Minecraft mc, String text) {
        if (text.isBlank() || mc.player == null) return;
        if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
        else mc.player.connection.sendChat(text);
    }
}
