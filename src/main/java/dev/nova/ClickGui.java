package dev.nova;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGui extends Screen {
    private static final int W = 88, ROW = 14, HEAD = 18;
    private static final int[][] pos = new int[Module.Category.values().length][];
    private static final boolean[] closed = new boolean[Module.Category.values().length];
    private static int scroll;

    private float open;
    private long last = System.nanoTime();
    private Module expanded, binding;
    private Module.Setting dragging;
    private int dragX, panel = -1, offX, offY;
    private String search = "";

    public ClickGui() { super(Text.literal("Nova")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    @Override protected void init() {
        scroll = 0;
        int n = pos.length, start = Math.max(2, (width - (n * W + (n - 1) * 4)) / 2);
        for (int i = 0; i < n; i++)
            if (pos[i] == null) pos[i] = new int[]{start + i * (W + 4), 24};
            else pos[i][0] = Math.clamp(pos[i][0], 0, Math.max(0, width - W));
    }

    private List<Module> list(Module.Category c) {
        return Modules.ALL.stream()
                .filter(m -> m.category == c && m.name.toLowerCase().contains(search)).toList();
    }

    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.1f);
        last = now;
        open = Theme.ease(open, 1, dt);
        ctx.fill(0, 0, width, height, Theme.alpha(0x000000, open * 0.55f));

        // drifting particles
        for (int i = 0; i < 60; i++) {
            int px = (int) ((i * 97 + Math.sin(now / 2e9 + i) * 20 + width) % width);
            int py = (int) ((i * 53 + now / 40_000_000L * (1 + i % 3) / 2) % height);
            ctx.fill(px, py, px + 2, py + 2, Theme.alpha(Theme.rainbow(i), 0.5f * open));
        }

        if (panel >= 0) { pos[panel][0] = mx - offX; pos[panel][1] = my - offY + scroll; }

        for (Module.Category c : Module.Category.values()) {
            int n = c.ordinal(), x = pos[n][0];
            int y = pos[n][1] - scroll - (int) ((1 - open) * (60 + n * 30));
            ctx.fill(x, y, x + W, y + HEAD, 0xF0181824);
            ctx.fill(x, y + HEAD - 2, x + W, y + HEAD, Theme.rainbow(n * 3));
            ctx.drawCenteredTextWithShadow(textRenderer, c.name(), x + W / 2, y + 5, 0xFFFFFFFF);
            y += HEAD;
            if (closed[n]) continue;
            int i = 0;
            for (Module m : list(c)) {
                boolean hover = mx >= x && mx < x + W && my >= y && my < y + ROW;
                m.anim = Theme.ease(m.anim, m.enabled ? 1 : hover ? 0.3f : 0, dt);
                ctx.fill(x, y, x + W, y + ROW, 0xE0101018);
                ctx.fill(x, y, x + (int) (W * m.anim), y + ROW, Theme.alpha(Theme.rainbow(i++), 0.45f));
                String label = binding == m ? "Press a key..." : m.name;
                ctx.drawTextWithShadow(textRenderer, label, x + 5, y + 3, m.enabled ? 0xFFFFFFFF : 0xFFAAAAB8);
                if (!m.settings.isEmpty())
                    ctx.drawTextWithShadow(textRenderer, expanded == m ? "-" : "+", x + W - 8, y + 3, 0xFF888899);
                y += ROW;
                if (expanded != m) continue;
                for (Module.Setting s : m.settings) {
                    if (dragging == s) {
                        double p = Math.clamp((mx - dragX) / (double) W, 0, 1);
                        s.value = s.min + p * (s.max - s.min);
                    }
                    ctx.fill(x, y, x + W, y + ROW, 0xF0080810);
                    int bar = (int) (W * (s.value - s.min) / (s.max - s.min));
                    ctx.fill(x, y + ROW - 2, x + bar, y + ROW, Theme.rainbow(i));
                    ctx.drawTextWithShadow(textRenderer, s.name + " " + String.format("%.2f", s.value), x + 3, y + 3, 0xFFCCCCDD);
                    y += ROW;
                }
            }
        }
        ctx.drawCenteredTextWithShadow(textRenderer, search.isEmpty() ? "Type to search" : "Search: " + search,
                width / 2, 8, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Left: toggle  Right: settings  Middle: bind  Scroll: move",
                width / 2, height - 12, 0xFF9999AA);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        for (Module.Category c : Module.Category.values()) {
            int n = c.ordinal(), x = pos[n][0], y = pos[n][1] - scroll;
            boolean inside = mx >= x && mx < x + W;
            if (inside && my >= y && my < y + HEAD) {
                if (click.button() == 1) closed[n] = !closed[n];
                else { panel = n; offX = (int) mx - x; offY = (int) my - y; }
                return true;
            }
            y += HEAD;
            if (closed[n]) continue;
            for (Module m : list(c)) {
                if (inside && my >= y && my < y + ROW) {
                    if (click.button() == 0) m.toggle();
                    else if (click.button() == 1) expanded = expanded == m ? null : m;
                    else if (click.button() == 2) binding = m;
                    return true;
                }
                y += ROW;
                if (expanded != m) continue;
                for (Module.Setting s : m.settings) {
                    if (inside && my >= y && my < y + ROW) { dragging = s; dragX = x; return true; }
                    y += ROW;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override public boolean mouseReleased(Click click) {
        dragging = null;
        panel = -1;
        return super.mouseReleased(click);
    }

    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.clamp(scroll - (int) (vertical * 16), 0, 300);
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        int k = input.key();
        if (binding != null) {
            binding.key = k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_DELETE ? -1 : k;
            binding.keyDown = true;
            binding = null;
            return true;
        }
        if (k >= GLFW.GLFW_KEY_A && k <= GLFW.GLFW_KEY_Z) { search += (char) ('a' + k - GLFW.GLFW_KEY_A); return true; }
        if (k == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(input);
    }

    @Override public void removed() { Nova.save(); }
}
