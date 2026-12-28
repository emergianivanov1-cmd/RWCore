package com.myclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class Client implements ClientModInitializer {
    // новые функции добавляй сюда
    public static final List<Module> MODULES = List.of(
            new FpsModule()
    );

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.myclient.menu", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) mc.setScreen(new Menu());
            if (mc.player == null) return;
            for (Module m : MODULES) if (m.enabled) m.onTick(mc);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("myclient", "hud"),
                (g, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    for (Module m : MODULES) if (m.enabled) m.onHud(mc, g);
                });
    }
}
