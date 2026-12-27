package dev.nova;

import dev.nova.Module.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

/** Extra on-screen widgets. */
public final class Widgets {
    static Module armor, keys, potions, world, death, crosshair, entities;
    private static String lastDeath;

    static void register() {
        armor = add("ArmorHUD");
        keys = add("Keystrokes");
        potions = add("PotionHUD");
        world = add("WorldInfo");
        death = add("DeathPoint");
        crosshair = add("Crosshair");
        entities = add("EntityCount");
    }

    private static Module add(String name) {
        Module m = new Module(name, Category.RENDER);
        Modules.ALL.add(m);
        return m;
    }

    static void render(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        var font = mc.textRenderer;

        if (armor.enabled) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = mc.player.getEquippedStack(slots[i]);
                if (s.isEmpty()) continue;
                int x = w / 2 + 10 + i * 18;
                ctx.drawItem(s, x, h - 58);
                ctx.drawStackOverlay(font, s, x, h - 58);
            }
        }
        if (keys.enabled) {
            key(ctx, mc, "W", mc.options.forwardKey, 28, h - 70, 20);
            key(ctx, mc, "A", mc.options.leftKey, 6, h - 48, 20);
            key(ctx, mc, "S", mc.options.backKey, 28, h - 48, 20);
            key(ctx, mc, "D", mc.options.rightKey, 50, h - 48, 20);
            key(ctx, mc, "SPACE", mc.options.jumpKey, 6, h - 26, 64);
        }
        if (potions.enabled) {
            int y = h / 2 - 30;
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String time = e.isInfinite() ? "--" : e.getDuration() / 1200 + ":" + String.format("%02d", e.getDuration() / 20 % 60);
                String text = e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time;
                ctx.drawTextWithShadow(font, text, w - font.getWidth(text) - 6, y += 10, Theme.rainbow(y / 10));
            }
        }
        int line = 140;
        if (world.enabled) {
            long t = mc.world.getTimeOfDay() % 24000;
            String clock = String.format("Time %02d:%02d", (t / 1000 + 6) % 24, (t % 1000) * 60 / 1000);
            ctx.drawTextWithShadow(font, clock, 6, line, 0xFFE0E0E0);
            boolean nether = mc.world.getRegistryKey() == net.minecraft.world.World.NETHER;
            double k = nether ? 8 : 0.125;
            ctx.drawTextWithShadow(font, String.format("%s XZ %.0f %.0f", nether ? "Overworld" : "Nether",
                    mc.player.getX() * k, mc.player.getZ() * k), 6, line + 10, 0xFFE0E0E0);
            line += 20;
        }
        if (entities.enabled) {
            int count = 0;
            for (var ignored : mc.world.getEntities()) count++;
            ctx.drawTextWithShadow(font, "Entities " + count, 6, line, 0xFFE0E0E0);
            line += 10;
        }
        if (mc.player.isDead())
            lastDeath = String.format("%.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
        if (death.enabled && lastDeath != null)
            ctx.drawTextWithShadow(font, "Died at " + lastDeath, 6, line, 0xFFFF7788);

        if (crosshair.enabled) {
            int cx = w / 2, cy = h / 2, c = Theme.rainbow(0);
            int gap = 3 + (int) (4 * (1 - mc.player.getAttackCooldownProgress(0)));
            ctx.fill(cx - gap - 4, cy, cx - gap, cy + 1, c);
            ctx.fill(cx + gap + 1, cy, cx + gap + 5, cy + 1, c);
            ctx.fill(cx, cy - gap - 4, cx + 1, cy - gap, c);
            ctx.fill(cx, cy + gap + 1, cx + 1, cy + gap + 5, c);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String label, KeyBinding k, int x, int y, int width) {
        ctx.fill(x, y, x + width, y + 20, k.isPressed() ? Theme.alpha(Theme.rainbow(0), 0.8f) : 0x90101018);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
