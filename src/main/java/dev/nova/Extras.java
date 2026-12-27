package dev.nova;

import dev.nova.Module.Category;
import dev.nova.mixin.ClientAccessor;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Extras {
    /** A module that only needs a tick function and an optional cleanup. */
    static class Simple extends Module {
        java.util.function.Consumer<Simple> tick = m -> {};
        Runnable off = () -> {};
        int timer;
        boolean held;
        Simple(String name, Category c) { super(name, c); }
        @Override public void onTick() { tick.accept(this); }
        @Override public void onDisable() { off.run(); held = false; timer = 0; }
        double get(int i) { return settings.get(i).value; }
        /** Presses a key for the module, releasing only what it pressed itself. */
        void hold(KeyBinding key, boolean want) {
            if (want) { key.setPressed(true); held = true; }
            else if (held) { key.setPressed(false); held = false; }
        }
    }

    private static Simple make(String name, Category c) {
        Simple m = new Simple(name, c);
        Modules.ALL.add(m);
        return m;
    }

    private static void velocity(double y) {
        Vec3d v = Module.mc.player.getVelocity();
        Module.mc.player.setVelocity(v.x, y, v.z);
    }

    private static void forward(double speed) {
        double yaw = Math.toRadians(Module.mc.player.getYaw());
        Module.mc.player.setVelocity(-Math.sin(yaw) * speed, Module.mc.player.getVelocity().y, Math.cos(yaw) * speed);
    }

    private static void hotbar(java.util.function.Predicate<net.minecraft.item.ItemStack> test) {
        var inv = Module.mc.player.getInventory();
        for (int i = 0; i < 9; i++) if (test.test(inv.getStack(i))) { inv.setSelectedSlot(i); return; }
    }

    private static void hit(net.minecraft.entity.Entity e) {
        Module.mc.interactionManager.attackEntity(Module.mc.player, e);
        Module.mc.player.swingHand(Hand.MAIN_HAND);
    }

    static void register() {
        var mc = Module.mc;

        // Combat
        make("TriggerBot", Category.COMBAT).tick = m -> {
            if (mc.currentScreen == null && mc.crosshairTarget instanceof EntityHitResult h
                    && h.getEntity() instanceof LivingEntity l && l.isAlive()
                    && mc.player.getAttackCooldownProgress(0.5f) >= 1f) hit(l);
        };
        make("AutoWeapon", Category.COMBAT).tick = m -> {
            if (mc.options.attackKey.isPressed() && mc.crosshairTarget instanceof EntityHitResult)
                hotbar(s -> s.isIn(ItemTags.SWORDS));
        };
        Simple clicker = make("AutoClicker", Category.COMBAT);
        clicker.setting("Ticks", 3, 1, 20);
        clicker.tick = m -> {
            if (mc.currentScreen != null || !mc.options.attackKey.isPressed() || ++m.timer < (int) m.get(0)) return;
            m.timer = 0;
            if (mc.crosshairTarget instanceof EntityHitResult h) hit(h.getEntity());
        };
        Simple bow = make("BowRelease", Category.COMBAT);
        bow.setting("Charge", 20, 5, 30);
        bow.tick = m -> {
            if (mc.player.isUsingItem() && mc.player.getActiveItem().isOf(Items.BOW)
                    && mc.player.getItemUseTime() >= (int) m.get(0))
                mc.interactionManager.stopUsingItem(mc.player);
        };

        // Movement
        make("BunnyHop", Category.MOVEMENT).tick = m -> {
            if (mc.player.isOnGround() && mc.options.forwardKey.isPressed()) mc.player.jump();
        };
        Simple high = make("HighJump", Category.MOVEMENT);
        high.setting("Power", 0.7, 0.45, 1.5);
        high.tick = m -> {
            if (mc.player.isOnGround() && mc.currentScreen == null && mc.options.jumpKey.isPressed()) velocity(m.get(0));
        };
        Simple leap = make("LongJump", Category.MOVEMENT);
        leap.setting("Boost", 0.7, 0.3, 1.5);
        leap.tick = m -> {
            if (mc.player.isOnGround() && mc.options.jumpKey.isPressed() && mc.options.forwardKey.isPressed()) {
                mc.player.jump();
                forward(m.get(0));
            }
        };
        make("Glide", Category.MOVEMENT).tick = m -> {
            if (!mc.player.isOnGround() && mc.player.getVelocity().y < -0.08 && !mc.player.isGliding()) velocity(-0.08);
        };
        make("FastFall", Category.MOVEMENT).tick = m -> {
            var v = mc.player.getVelocity();
            if (!mc.player.isOnGround() && v.y < 0 && v.y > -1 && !mc.player.isTouchingWater()) velocity(-1);
        };
        make("Jesus", Category.MOVEMENT).tick = m -> {
            if (mc.player.isTouchingWater() && !mc.player.isSneaking()) velocity(0.1);
        };
        Simple swim = make("FastSwim", Category.MOVEMENT);
        swim.setting("Speed", 0.3, 0.15, 0.8);
        swim.tick = m -> {
            if (mc.player.isTouchingWater() && mc.options.forwardKey.isPressed()) forward(m.get(0));
        };
        Simple elytra = make("ElytraBoost", Category.MOVEMENT);
        elytra.setting("Power", 0.05, 0.01, 0.15);
        elytra.tick = m -> {
            if (mc.player.isGliding() && mc.options.forwardKey.isPressed())
                mc.player.setVelocity(mc.player.getVelocity().add(mc.player.getRotationVector().multiply(m.get(0))));
        };
        Simple walk = make("AutoWalk", Category.MOVEMENT);
        walk.tick = m -> m.hold(mc.options.forwardKey, true);
        walk.off = () -> walk.hold(mc.options.forwardKey, false);
        Simple sneak = make("AutoSneak", Category.MOVEMENT);
        sneak.tick = m -> m.hold(mc.options.sneakKey, true);
        sneak.off = () -> sneak.hold(mc.options.sneakKey, false);
        make("Parkour", Category.MOVEMENT).tick = m -> {
            if (mc.player.isOnGround() && !mc.player.isSneaking() && mc.world.getBlockState(
                    BlockPos.ofFloored(mc.player.getX(), mc.player.getY() - 0.5, mc.player.getZ())).isAir())
                mc.player.jump();
        };
        Simple safe = make("SafeWalk", Category.MOVEMENT);
        safe.tick = m -> {
            var v = mc.player.getVelocity();
            boolean edge = mc.player.isOnGround() && mc.world.getBlockState(BlockPos.ofFloored(
                    mc.player.getX() + v.x * 3, mc.player.getY() - 0.5, mc.player.getZ() + v.z * 3)).isAir();
            m.hold(mc.options.sneakKey, edge);
        };
        safe.off = () -> safe.hold(mc.options.sneakKey, false);

        // Player
        make("AutoRespawn", Category.PLAYER).tick = m -> {
            if (mc.currentScreen instanceof DeathScreen) { mc.player.requestRespawn(); mc.setScreen(null); }
        };
        make("AutoFish", Category.PLAYER).tick = m -> {
            if (!mc.player.getMainHandStack().isOf(Items.FISHING_ROD)) return;
            if (m.timer > 0) {
                if (--m.timer == 0 && mc.player.fishHook == null)
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                return;
            }
            var hook = mc.player.fishHook;
            if (hook != null && hook.isTouchingWater() && hook.getVelocity().y < -0.15) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                m.timer = 20;
            }
        };
        make("ChestStealer", Category.PLAYER).tick = m -> {
            if (!(mc.player.currentScreenHandler instanceof GenericContainerScreenHandler h) || ++m.timer < 3) return;
            m.timer = 0;
            for (int i = 0; i < h.getRows() * 9; i++) {
                if (h.getSlot(i).getStack().isEmpty()) continue;
                mc.interactionManager.clickSlot(h.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                return;
            }
        };
        Simple afk = make("AntiAFK", Category.PLAYER);
        afk.tick = m -> {
            if (++m.timer < 200) return;
            m.timer = 0;
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.player.setYaw(mc.player.getYaw() + 15);
        };

        // World
        Simple mine = make("AutoMine", Category.WORLD);
        mine.tick = m -> m.hold(mc.options.attackKey, mc.currentScreen == null);
        mine.off = () -> mine.hold(mc.options.attackKey, false);
        make("FastPlace", Category.WORLD).tick = m -> ((ClientAccessor) mc).nova$setItemUseCooldown(0);
        make("Scaffold", Category.WORLD).tick = m -> {
            BlockPos below = BlockPos.ofFloored(mc.player.getX(), mc.player.getY() - 0.5, mc.player.getZ());
            if (mc.currentScreen != null || !mc.world.getBlockState(below).isReplaceable()) return;
            if (!(mc.player.getMainHandStack().getItem() instanceof BlockItem)) {
                hotbar(s -> s.getItem() instanceof BlockItem);
                return;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = below.offset(d);
                if (mc.world.getBlockState(n).isReplaceable()) continue;
                var target = new BlockHitResult(Vec3d.ofCenter(n), d.getOpposite(), n, false);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, target);
                mc.player.swingHand(Hand.MAIN_HAND);
                return;
            }
        };
    }
}
