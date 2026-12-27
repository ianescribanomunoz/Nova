package dev.nova;

import net.minecraft.client.MinecraftClient;
import java.util.ArrayList;
import java.util.List;

public class Module {
    public enum Category { COMBAT, MOVEMENT, PLAYER, RENDER, WORLD }

    public static class Setting {
        public final String name;
        public final double min, max;
        public double value;
        Setting(String name, double value, double min, double max) {
            this.name = name; this.value = value; this.min = min; this.max = max;
        }
    }

    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    public final String name;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled;
    public int key = -1;
    public float anim, hudAnim;
    boolean keyDown;

    public Module(String name, Category category) { this.name = name; this.category = category; }

    protected Setting setting(String n, double v, double min, double max) {
        Setting s = new Setting(n, v, min, max);
        settings.add(s);
        return s;
    }

    public void toggle() {
        enabled = !enabled;
        if (mc.player != null) {
            if (enabled) onEnable(); else onDisable();
        }
        Hud.notify(name + (enabled ? " enabled" : " disabled"));
    }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
}
