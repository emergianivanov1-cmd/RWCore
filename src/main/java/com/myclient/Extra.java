package com.myclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class Extra {
    private static final long START = System.currentTimeMillis();

    private static Module info(String name, String desc, Category c, Function<Minecraft, String> f) {
        return new Module(name, desc, c) {
            @Override
            public String text(Minecraft mc) {
                return mc.player == null || mc.level == null ? null : f.apply(mc);
            }
        };
    }

    private static Module action(String name, String desc, Category c, Consumer<Minecraft> tick, Consumer<Minecraft> off) {
        return new Module(name, desc, c) {
            @Override
            public void onTick(Minecraft mc) {
                tick.accept(mc);
            }

            @Override
            public void onDisable(Minecraft mc) {
                if (mc.player != null) off.accept(mc);
            }
        };
    }

    private static int count(Minecraft mc, Item item) {
        return mc.player.getInventory().countItem(item);
    }

    private static Module armor() {
        return new Module("Armor HUD", "Твоя броня", Category.HUD) {
            @Override
            public String text(Minecraft mc) {
                return "Armor HUD";
            }

            @Override
            public void onHud(Minecraft mc, GuiGraphics g) {
                if (mc.player == null) return;
                g.pose().pushMatrix();
                g.pose().translate(x, y);
                g.pose().scale(size, size);
                int dx = 0;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack stack = mc.player.getItemBySlot(slot);
                    g.renderItem(stack, dx, 0);
                    g.renderItemDecorations(mc.font, stack, dx, 0);
                    dx += 18;
                }
                g.pose().popMatrix();
            }
        };
    }
      public static List<Module> all() {
        return List.of(
                info("Ping", "Пинг", Category.HUD, mc -> {
                    var p = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                    return "Ping: " + (p == null ? 0 : p.getLatency()) + " ms";
                }),
                info("Speed", "Скорость", Category.HUD, mc -> String.format("BPS: %.1f",
                        Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20)),
                info("Direction", "Куда смотришь", Category.HUD, mc -> "Dir: " + mc.player.getDirection().getName()),
                info("Biome", "Биом", Category.HUD, mc -> mc.level.getBiome(mc.player.blockPosition())
                        .unwrapKey().map(k -> k.identifier().getPath()).orElse("?")),
                info("Light", "Освещение", Category.HUD,
                        mc -> "Light: " + mc.level.getMaxLocalRawBrightness(mc.player.blockPosition())),
                info("Day", "День в мире", Category.HUD, mc -> "Day: " + mc.level.getDayTime() / 24000),
                info("Health", "Здоровье", Category.HUD, mc -> String.format("HP: %.1f",
                        mc.player.getHealth() + mc.player.getAbsorptionAmount())),
                info("Food", "Сытость", Category.HUD, mc -> "Food: " + mc.player.getFoodData().getFoodLevel()),
                info("XP", "Уровень", Category.HUD, mc -> "Lvl: " + mc.player.experienceLevel),
                info("Totems", "Тотемы", Category.HUD, mc -> "Totems: " + count(mc, Items.TOTEM_OF_UNDYING)),
                info("Gapples", "Золотые яблоки", Category.HUD, mc -> "Gapples: " + count(mc, Items.GOLDEN_APPLE)),
                info("Arrows", "Стрелы", Category.HUD, mc -> "Arrows: " + count(mc, Items.ARROW)),
                armor(),
                info("Target HUD", "Кто под прицелом", Category.HUD, mc -> mc.crosshairPickEntity instanceof LivingEntity e
                        ? e.getName().getString() + String.format("  HP %.1f/%.0f", e.getHealth(), e.getMaxHealth())
                        : "Target: -"),
                info("Session", "Сколько играешь", Category.MISC,
                        mc -> "Session: " + (System.currentTimeMillis() - START) / 60000 + " min"),
                info("Memory", "Память", Category.MISC, mc -> "RAM: "
                        + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB"),
                info("Entities", "Сущности рядом", Category.MISC, mc -> "Entities: " + mc.level.getEntityCount()),
                info("Durability", "Прочность в руке", Category.MISC, mc -> {
                    ItemStack s = mc.player.getMainHandItem();
                    return s.isDamageableItem() ? "Dur: " + (s.getMaxDamage() - s.getDamageValue()) : "Dur: -";
                }),
                action("Fullbright", "Видно в темноте", Category.VISUAL,
                        mc -> mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false)),
                        mc -> mc.player.removeEffect(MobEffects.NIGHT_VISION)),
                action("No Hurt Cam", "Без тряски от урона", Category.VISUAL,
                        mc -> mc.options.damageTiltStrength().set(0.0),
                        mc -> mc.options.damageTiltStrength().set(1.0)),
                action("No Bobbing", "Без качания камеры", Category.VISUAL,
                        mc -> mc.options.bobView().set(false),
                        mc -> mc.options.bobView().set(true)),
                action("Static FOV", "FOV не прыгает", Category.MOVEMENT,
                        mc -> mc.options.fovEffectScale().set(0.0),
                        mc -> mc.options.fovEffectScale().set(1.0))
        );
    }
}
