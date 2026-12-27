package dev.nova;

import dev.nova.Module.Category;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    public static final KillAura KILL_AURA = add(new KillAura());
    public static final Esp ESP = add(new Esp());
    public static final Zoom ZOOM = add(new Zoom());
    public static final Module ARRAY_LIST = add(new Module("ModuleList", Category.RENDER));
    public static final Module INFO = add(new Module("InfoHUD", Category.RENDER));
    public static final Module TARGET_HUD = add(new Module("TargetHUD", Category.RENDER));
    public static final Module RADAR = add(new Module("Radar", Category.RENDER));

    public static Module THEME;

    static {
        add(new AutoTotem());
        add(new Flight());
        add(new Speed());
        add(new Sprint());
        add(new Step());
        add(new Spider());
        add(new AirJump());
        add(new NoFall());
        add(new AutoEat());
        add(new AutoTool());
        add(new FullBright());
        Extras.register();
        Widgets.register();
        THEME = add(new Module("Colors", Category.RENDER));
        THEME.setting("Theme", 0, 0, 4);
    }

    private static <T extends Module> T add(T m) { ALL.add(m); return m; }

    public static class KillAura extends Module {
        final Setting range = setting("Range", 3.0, 2.0, 4.5);
        final Setting players = setting("Players (0/1)", 0, 0, 1);
        public LivingEntity target;
        KillAura() { super("KillAura", Category.COMBAT); }

        @Override public void onTick() {
            target = null;
            double best = range.value * range.value;
            for (Entity e : mc.world.getEntities()) {
                boolean valid = e instanceof Monster || (players.value >= 0.5 && e instanceof PlayerEntity);
                if (e == mc.player || !valid || !(e instanceof LivingEntity l) || !l.isAlive()) continue;
                double d = mc.player.squaredDistanceTo(e);
                if (d <= best && mc.player.canSee(e)) { best = d; target = l; }
            }
            if (target != null && mc.currentScreen == null && mc.player.getAttackCooldownProgress(0.5f) >= 1f) {
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
        @Override public void onDisable() { target = null; }
    }

    public static class AutoTotem extends Module {
        AutoTotem() { super("AutoTotem", Category.COMBAT); }
        @Override public void onTick() {
            if (mc.currentScreen != null || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++) {
                if (!mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                int slot = i < 9 ? i + 36 : i;
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, mc.player);
                return;
            }
        }
    }

    public static class Flight extends Module {
        final Setting speed = setting("Speed", 0.05, 0.02, 0.3);
        Flight() { super("Flight", Category.MOVEMENT); }
        @Override public void onTick() {
            mc.player.getAbilities().allowFlying = true;
            mc.player.getAbilities().flying = true;
            mc.player.getAbilities().setFlySpeed((float) speed.value);
        }
        @Override public void onDisable() {
            boolean creative = mc.player.isCreative() || mc.player.isSpectator();
            mc.player.getAbilities().allowFlying = creative;
            mc.player.getAbilities().flying = false;
            mc.player.getAbilities().setFlySpeed(0.05f);
        }
    }

    public static class Speed extends Module {
        final Setting speed = setting("Speed", 0.4, 0.2, 1.0);
        Speed() { super("Speed", Category.MOVEMENT); }
        @Override public void onTick() {
            if (!mc.player.isOnGround() || !mc.options.forwardKey.isPressed()) return;
            double yaw = Math.toRadians(mc.player.getYaw());
            Vec3d v = mc.player.getVelocity();
            mc.player.setVelocity(-Math.sin(yaw) * speed.value, v.y, Math.cos(yaw) * speed.value);
        }
    }

    public static class Sprint extends Module {
        Sprint() { super("AutoSprint", Category.MOVEMENT); }
        @Override public void onTick() {
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && !mc.player.horizontalCollision)
                mc.player.setSprinting(true);
        }
    }

    public static class Step extends Module {
        final Setting height = setting("Height", 1.0, 0.6, 2.5);
        Step() { super("Step", Category.MOVEMENT); }
        private void apply(double v) {
            EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(v);
        }
        @Override public void onTick() { apply(height.value); }
        @Override public void onDisable() { apply(0.6); }
    }

    public static class Spider extends Module {
        Spider() { super("Spider", Category.MOVEMENT); }
        @Override public void onTick() {
            if (!mc.player.horizontalCollision) return;
            Vec3d v = mc.player.getVelocity();
            mc.player.setVelocity(v.x, 0.2, v.z);
        }
    }

    public static class AirJump extends Module {
        private boolean was;
        AirJump() { super("AirJump", Category.MOVEMENT); }
        @Override public void onTick() {
            boolean now = mc.options.jumpKey.isPressed() && mc.currentScreen == null;
            if (now && !was && !mc.player.isOnGround()) {
                Vec3d v = mc.player.getVelocity();
                mc.player.setVelocity(v.x, 0.42, v.z);
            }
            was = now;
        }
    }

    public static class NoFall extends Module {
        NoFall() { super("NoFall", Category.PLAYER); }
        @Override public void onTick() {
            if (mc.player.fallDistance > 2.5)
                mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, mc.player.horizontalCollision));
        }
    }

    public static class AutoEat extends Module {
        final Setting hunger = setting("Hunger", 14, 1, 19);
        private int previous = -1;
        AutoEat() { super("AutoEat", Category.PLAYER); }
        @Override public void onTick() {
            var inv = mc.player.getInventory();
            if (previous != -1) {
                boolean done = mc.player.getHungerManager().getFoodLevel() > hunger.value
                        || !inv.getStack(inv.getSelectedSlot()).contains(DataComponentTypes.FOOD);
                if (done) stop(); else mc.options.useKey.setPressed(true);
                return;
            }
            if (mc.currentScreen != null || mc.player.getHungerManager().getFoodLevel() > hunger.value) return;
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).contains(DataComponentTypes.FOOD)) {
                    previous = inv.getSelectedSlot();
                    inv.setSelectedSlot(i);
                    return;
                }
            }
        }
        private void stop() {
            if (previous == -1) return;
            mc.options.useKey.setPressed(false);
            mc.player.getInventory().setSelectedSlot(previous);
            previous = -1;
        }
        @Override public void onDisable() { stop(); }
    }

    public static class AutoTool extends Module {
        AutoTool() { super("AutoTool", Category.PLAYER); }
        @Override public void onTick() {
            if (!mc.options.attackKey.isPressed() || !(mc.crosshairTarget instanceof BlockHitResult hit)
                    || hit.getType() != HitResult.Type.BLOCK) return;
            BlockState state = mc.world.getBlockState(hit.getBlockPos());
            var inv = mc.player.getInventory();
            int best = inv.getSelectedSlot();
            float speed = inv.getStack(best).getMiningSpeedMultiplier(state);
            for (int i = 0; i < 9; i++) {
                float s = inv.getStack(i).getMiningSpeedMultiplier(state);
                if (s > speed) { speed = s; best = i; }
            }
            inv.setSelectedSlot(best);
        }
    }

    public static class Esp extends Module {
        Esp() { super("ESP", Category.RENDER); }
    }

    public static class Zoom extends Module {
        public final Setting factor = setting("Factor", 4, 2, 10);
        public float progress;
        Zoom() { super("Zoom", Category.RENDER); }
    }

    public static class FullBright extends Module {
        FullBright() { super("FullBright", Category.RENDER); }
        @Override public void onTick() {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }
        @Override public void onDisable() { mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION); }
    }
}
