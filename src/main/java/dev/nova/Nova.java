package dev.nova;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Nova implements ClientModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private boolean guiKeyDown;
    private Object lastPlayer;

    static class Saved { boolean enabled; int key; Map<String, Double> settings = new HashMap<>(); }
    static class Config { Map<String, Saved> modules = new HashMap<>(); }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nova.json"); }

    @Override public void onInitializeClient() {
        load();
        HudElementRegistry.addLast(Identifier.of("nova", "hud"), Hud::render);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) { lastPlayer = null; return; }
        if (lastPlayer != mc.player) {
            lastPlayer = mc.player;
            for (Module m : Modules.ALL) if (m.enabled) m.onEnable();
        }
        boolean gui = InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (gui && !guiKeyDown && mc.currentScreen == null) mc.setScreen(new ClickGui());
        guiKeyDown = gui;

        for (Module m : Modules.ALL) {
            boolean down = m.key > 0 && InputUtil.isKeyPressed(mc.getWindow(), m.key);
            if (down && !m.keyDown && mc.currentScreen == null) { m.toggle(); save(); }
            m.keyDown = down;
            if (m.enabled) m.onTick();
        }
    }

    public static void save() {
        Config c = new Config();
        for (Module m : Modules.ALL) {
            Saved s = new Saved();
            s.enabled = m.enabled;
            s.key = m.key;
            for (Module.Setting v : m.settings) s.settings.put(v.name, v.value);
            c.modules.put(m.name, s);
        }
        try { Files.writeString(file(), GSON.toJson(c)); }
        catch (Exception e) { System.err.println("Nova: could not save config: " + e); }
    }

    private static void load() {
        Modules.ARRAY_LIST.enabled = true;
        Modules.INFO.enabled = true;
        Modules.TARGET_HUD.enabled = true;
        if (!Files.exists(file())) return;
        try {
            Config c = GSON.fromJson(Files.readString(file()), Config.class);
            for (Module m : Modules.ALL) {
                Saved s = c.modules.get(m.name);
                if (s == null) continue;
                m.enabled = s.enabled;
                m.key = s.key;
                for (Module.Setting v : m.settings)
                    v.value = Math.clamp(s.settings.getOrDefault(v.name, v.value), v.min, v.max);
            }
        } catch (Exception e) { System.err.println("Nova: could not load config: " + e); }
    }
}
