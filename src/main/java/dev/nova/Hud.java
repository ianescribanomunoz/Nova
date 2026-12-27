package dev.nova;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Hud {
    private record Note(String text, long time) {}
    private static final List<Note> NOTES = new ArrayList<>();
    private static long last = System.nanoTime();
    private static float healthAnim;

    public static void notify(String text) {
        NOTES.add(new Note(text, System.currentTimeMillis()));
        if (NOTES.size() > 5) NOTES.remove(0);
    }

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.1f);
        last = now;

        Modules.Zoom zoom = Modules.ZOOM;
        zoom.progress = Theme.ease(zoom.progress, zoom.enabled ? 1 : 0, dt);
        if (mc.player == null || mc.options.hudHidden) return;

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        var font = mc.textRenderer;
        ctx.drawTextWithShadow(font, "NOVA", 6, 6, Theme.rainbow(0));

        if (Modules.INFO.enabled) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            String[] lines = {
                "FPS " + mc.getCurrentFps(),
                "Ping " + (entry == null ? 0 : entry.getLatency()) + " ms",
                String.format("XYZ %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()),
                "Facing " + mc.player.getHorizontalFacing().asString()
            };
            for (int i = 0; i < lines.length; i++)
                ctx.drawTextWithShadow(font, lines[i], 6, 20 + i * 10, 0xFFE0E0E0);
        }

        List<Module> sorted = new ArrayList<>(Modules.ALL);
        sorted.sort(Comparator.comparingInt((Module m) -> font.getWidth(m.name)).reversed());
        float y = 4;
        int index = 0;
        for (Module m : sorted) {
            m.hudAnim = Theme.ease(m.hudAnim, m.enabled && Modules.ARRAY_LIST.enabled ? 1 : 0, dt);
            if (m.hudAnim < 0.02f) continue;
            int tw = font.getWidth(m.name);
            int x = w - (int) ((tw + 8) * m.hudAnim);
            int color = Theme.rainbow(index++);
            ctx.fill(x - 3, (int) y, w, (int) y + 11, 0x90101018);
            ctx.fill(w - 2, (int) y, w, (int) y + 11, color);
            ctx.drawTextWithShadow(font, m.name, x, (int) y + 2, color);
            y += 11 * m.hudAnim;
        }

        Widgets.render(ctx, mc);

        LivingEntity t = Modules.KILL_AURA.target;
        if (Modules.TARGET_HUD.enabled && t != null && t.isAlive()) {
            float ratio = Math.clamp(t.getHealth() / t.getMaxHealth(), 0f, 1f);
            healthAnim = Theme.ease(healthAnim, ratio, dt);
            int x = w / 2 + 16, ty = h / 2 + 16;
            ctx.fill(x, ty, x + 120, ty + 30, 0xC0101018);
            ctx.drawTextWithShadow(font, t.getName().getString(), x + 6, ty + 6, 0xFFFFFFFF);
            ctx.fill(x + 6, ty + 20, x + 114, ty + 24, 0xFF303040);
            ctx.fill(x + 6, ty + 20, x + 6 + (int) (108 * healthAnim), ty + 24, Theme.rainbow(0));
        }

        if (Modules.RADAR.enabled) radar(ctx, mc, 6, 66, 70);

        long time = System.currentTimeMillis();
        NOTES.removeIf(n -> time - n.time() > 2000);
        int ny = h - 40;
        for (Note n : NOTES) {
            long age = time - n.time();
            float slide = Math.min(1f, Math.min(age / 200f, (2000 - age) / 200f));
            int nw = font.getWidth(n.text()) + 14;
            int x = w - (int) (nw * slide);
            ctx.fill(x, ny, x + nw, ny + 16, 0xC0101018);
            ctx.fill(x, ny, x + 2, ny + 16, Theme.rainbow(0));
            ctx.drawTextWithShadow(font, n.text(), x + 8, ny + 4, 0xFFFFFFFF);
            ny -= 19;
        }
    }

    private static void radar(DrawContext ctx, MinecraftClient mc, int x, int y, int size) {
        int cx = x + size / 2, cy = y + size / 2;
        ctx.fill(x, y, x + size, y + size, 0xA0101018);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        double yaw = Math.toRadians(mc.player.getYaw());
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof Monster || e instanceof PlayerEntity)) continue;
            double dx = e.getX() - mc.player.getX(), dz = e.getZ() - mc.player.getZ();
            double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
            double front = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
            if (Math.abs(right) > 32 || Math.abs(front) > 32) continue;
            int px = cx + (int) (right / 32 * (size / 2 - 3));
            int py = cy - (int) (front / 32 * (size / 2 - 3));
            ctx.fill(px - 1, py - 1, px + 2, py + 2, e instanceof PlayerEntity ? 0xFF55CCFF : 0xFFFF5566);
        }
    }
}
