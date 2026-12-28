package com.myclient;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ShiftTap extends Module {
    private int ticks;
    private boolean sneaking;

    public ShiftTap() {
        super("Shift Tap", "Авто-шифт при ударе", Category.MOVEMENT);
        String[] targets = {"Все", "Игроки", "Мобы"};
        styles = new String[15];
        for (int i = 0; i < 15; i++) {
            styles[i] = targets[i / 5] + " 0." + (i % 5 + 1) + "с";
        }

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (level.isClientSide() && enabled && entity instanceof LivingEntity) {
                int target = (style % 15) / 5;
                boolean isPlayer = entity instanceof Player;
                if (target == 0 || (target == 1) == isPlayer) {
                    ticks = (style % 5 + 1) * 2;
                }
            }
            return InteractionResult.PASS;
        });
    }

    @Override
    public void onTick(Minecraft mc) {
        if (ticks > 0) {
            ticks--;
            sneaking = true;
            mc.options.keyShift.setDown(true);
        } else if (sneaking) {
            sneaking = false;
            mc.options.keyShift.setDown(false);
        }
    }

    @Override
    public void onDisable(Minecraft mc) {
        ticks = 0;
        if (sneaking) mc.options.keyShift.setDown(false);
        sneaking = false;
    }
}
