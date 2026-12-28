package com.myclient;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class Client implements ClientModInitializer {
    private static final Module CROSSHAIR = new Modules.Crosshair();

    public static final List<Module> MODULES = List.of(
            new FpsModule(),
            new Modules.Coords(),
            new Modules.Clock(),
            new Modules.Sprint(),
            CROSSHAIR,
            new Effect("Jump Circle", "Круги", Effect.Type.CIRCLE),
            new Effect("Wave", "Волна", Effect.Type.WAVE),
            new Effect("Thunder", "Молнии", Effect.Type.THUNDER),
            new Effect("Square", "Квадраты", Effect.Type.SQUARE),
            new Effect("Star", "Звезда", Effect.Type.STAR),
            new Effect("Spiral", "Спираль", Effect.Type.SPIRAL),
            new Effect("Landing", "Приземление", Effect.Type.LANDING),
            new Effect("Trail", "След", Effect.Type.TRAIL),
            new Effect("China Hat", "Шляпа", Effect.Type.HAT),
            new Effect("Halo", "Нимб", Effect.Type.HALO),
            new Effect("Orbit", "Орбита", Effect.Type.ORBIT),
            new Effect("Rings", "Кольца", Effect.Type.RINGS),
            new Effect("Wings", "Крылья", Effect.Type.WINGS),
            new Effect("Block Glow", "Обводка блока", Effect.Type.BLOCK)
    );

    private final boolean[] macroHeld = new boolean[3];

    @Override
    public void onInitializeClient() {
        Config.load(1);

        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.myclient.menu", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) mc.setScreen(new Menu());
            if (mc.player == null || mc.level == null) return;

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
                if (m.enabled && m instanceof Effect e) e.draw(mc, context.matrices().last(), buf, pt);
            }
            context.matrices().popPose();
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (!CROSSHAIR.enabled) vanilla.render(g, delta);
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
