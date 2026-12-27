package dev.nova;

import java.awt.Color;

public final class Theme {
    public static int rainbow(int offset) {
        int theme = Modules.THEME == null ? 0 : (int) Math.round(Modules.THEME.settings.get(0).value);
        if (theme > 0) {
            // two-color wave: ocean, sunset, toxic, candy
            int[][] pairs = {{0x22D3EE, 0x6366F1}, {0xFB923C, 0xEC4899}, {0xA3E635, 0x10B981}, {0xF9A8D4, 0xA78BFA}};
            int[] p = pairs[theme - 1];
            float t = (float) (Math.sin(System.currentTimeMillis() / 600.0 + offset * 0.5) + 1) / 2;
            int out = 0xFF000000;
            for (int shift = 0; shift <= 16; shift += 8) {
                int a = p[0] >> shift & 255, b = p[1] >> shift & 255;
                out |= (int) (a + (b - a) * t) << shift;
            }
            return out;
        }
        float hue = ((System.currentTimeMillis() + offset * 120L) % 6000L) / 6000f;
        return 0xFF000000 | Color.HSBtoRGB(hue, 0.55f, 1f);
    }

    /** Frame-rate independent easing towards a target. */
    public static float ease(float current, float target, float seconds) {
        return current + (target - current) * (1f - (float) Math.exp(-14f * seconds));
    }

    public static int alpha(int color, float a) {
        return ((int) (Math.clamp(a, 0f, 1f) * 255) << 24) | (color & 0xFFFFFF);
    }
}
