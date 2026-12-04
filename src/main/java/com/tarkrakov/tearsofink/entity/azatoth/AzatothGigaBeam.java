package com.tarkrakov.tearsofink.entity.azatoth;

import static com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning.*;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Phase-two ritual. The detached staff has visuals, with no item or damageable entity. */
public final class AzatothGigaBeam {
    private static final Vec3 CENTER = new Vec3(1.5, FLOOR, 86.5);
    public static final int PLANT = 31, PLANTED = 42, REACH = 193, GRIP = 205;
    private static final int FIRE = 103, EXTINGUISH = 135, RETURN = 144, END = 212;
    private static final int CHARGE = PLANTED + 19, AIM_LOCK = FIRE - 20;
    private static final double LINE_REACH = 38;

    private final AzatothEntity boss;
    private final AzatothCombat combat;
    private Vec3 corner, mark, from, to;
    private AzatothPose.Staff staff, released;
    private ServerPlayer target;
    private int started;
    private float yaw;
    private boolean firing;

    AzatothGigaBeam(AzatothEntity boss, AzatothCombat combat) {
        this.boss = boss;
        this.combat = combat;
    }

    Vec3 chooseCorner(List<ServerPlayer> players) {
        int first = boss.getRandom().nextInt(4);
        for (int i = 0; i < 4; i++) {
            int index = (i + first) % 4;
            Vec3 option = CENTER.add(index % 2 == 0 ? 21 : -21, LOW_HEIGHT, index < 2 ? 21 : -21);
            if (combat.flatArea(CENTER, .6) && combat.safeArrival(option, players)
                    && combat.safeArrival(plantSite(option), players)) return option;
        }
        return null;
    }

    private static Vec3 plantSite(Vec3 corner) {
        Vec3 direction = corner.subtract(CENTER).multiply(1, 0, 1).normalize();
        return CENTER.add(direction.scale(2.6)).add(0, LOW_HEIGHT, 0);
    }

    private float targetYaw(float fallback) {
        if (target == null) return fallback;
        double x = target.getX() - CENTER.x, z = target.getZ() - CENTER.z;
        if (x * x + z * z < .25) return fallback;
        return (float) Math.atan2(-x, z) * Mth.RAD_TO_DEG;
    }

    static float steerYaw(float yaw, float targetYaw, int age) {
        float tracking = AzatothPose.smooth((float) (AIM_LOCK - age) / (AIM_LOCK - CHARGE));
        float limit = 3f * tracking;
        float turn = Mth.wrapDegrees(targetYaw - yaw) * .22f * tracking;
        return yaw + Mth.clamp(turn, -limit, limit);
    }

    private void updateLine() {
        Vec3 direction = Vec3.directionFromRotation(0, yaw);
        to = combat.beamEnd(from, from.add(direction), LINE_REACH);
    }

    static AzatothPose.Staff plantedStaff(Vec3 corner) {
        float yaw = (float) Math.atan2(corner.x - CENTER.x, corner.z - CENTER.z);
        return new AzatothPose.Staff(CENTER.add(0, .04, 0), new Quaternionf().rotateY(yaw).rotateZ(-Mth.HALF_PI));
    }

    void start(Vec3 at) {
        corner = at;
        started = boss.tickCount;
        mark = plantSite(at);
        combat.openTeleport(mark);
    }

    boolean tick(List<ServerPlayer> players) {
        int age = boss.tickCount - started;
        if (age < AIM_LOCK) {
            if (target == null || !players.contains(target)) {
                target = players.isEmpty() ? null : players.get(boss.getRandom().nextInt(players.size()));
            }
            if (from != null) {
                yaw = steerYaw(yaw, targetYaw(yaw), age);
                updateLine();
            }
        }
        switch (age) {
            case 19 -> {
                if (!combat.safeArrival(mark, players)) { clear(); return true; }
                combat.teleport(mark);
                mark = null;
                boss.turn(CENTER, 180);
                boss.play("beam_start", 1.28f);
            }
            case PLANT -> {
                released = boss.pose(boss.seconds()).staffFrame(boss.position(), boss.getYRot());
                staff = plantedStaff(corner);
                boss.sound("zone_form", CENTER);
            }
            case PLANTED -> {
                boss.play("teleport");
                mark = corner;
                combat.openTeleport(mark);
            }
            case CHARGE -> {
                if (!combat.safeArrival(mark, players)) {
                    started = boss.tickCount - RETURN + 1;
                    mark = null;
                    return false;
                }
                combat.teleport(mark);
                mark = null;
                boss.turn(CENTER, 180);
                boss.play("beam_start", 1.12f);
                from = CENTER.add(0, 1.25, 0);
                yaw = targetYaw((float) Math.atan2(corner.x - CENTER.x, CENTER.z - corner.z) * Mth.RAD_TO_DEG);
                updateLine();
                boss.sound("beam_charge", CENTER.add(0, 3, 0));
            }
            case FIRE -> {
                firing = from != null && !players.isEmpty() && combat.escapes(players, null, from, to, GIGA_RADIUS);
                if (firing) {
                    boss.play("beam_loop");
                    combat.resetBeamContacts();
                    boss.sound("giga_beam", from);
                } else {
                    started = boss.tickCount - EXTINGUISH + 1;
                    return false;
                }
            }
            case EXTINGUISH -> {
                firing = false;
                from = to = null;
                boss.play("beam_end", 1.32f);
                boss.sound("beam_end", CENTER);
            }
            case RETURN -> {
                mark = returnSite(players);
                if (mark == null) { clear(); return true; }
                boss.play("teleport");
                combat.openTeleport(mark);
            }
            case RETURN + 19 -> {
                if (!boss.canStand(mark)) { clear(); return true; }
                combat.teleport(mark);
                mark = null;
                boss.turn(CENTER, 180);
                boss.play("beam_end");
            }
            case GRIP -> {
                staff = released = null;
                boss.sound("cloth", boss.position());
            }
            case END -> { clear(); return true; }
            default -> {}
        }
        if (firing) combat.beamDamage(players, from, to, GIGA_RADIUS, GIGA_DAMAGE);
        return false;
    }

    private Vec3 returnSite(List<ServerPlayer> players) {
        Vec3 first = plantSite(corner);
        if (combat.safeArrival(first, players)) return first;
        Vec3 offset = first.subtract(CENTER).multiply(1, 0, 1);
        for (int i = 1; i < 8; i++) {
            Vec3 candidate = CENTER.add(offset.yRot(i * Mth.PI / 4)).add(0, LOW_HEIGHT, 0);
            if (combat.safeArrival(candidate, players)) return candidate;
        }
        return boss.canStand(first) ? first : null;
    }

    void snapshot(CompoundTag tag) {
        if (corner == null) return;
        tag.putInt("giga_start", started);
        if (mark != null) AzatothPlayback.write(tag, "marked", mark);
        if (staff != null) {
            CompoundTag planted = new CompoundTag(), original = new CompoundTag();
            staff.write(planted);
            released.write(original);
            tag.put("giga_staff", planted);
            tag.put("giga_release", original);
        }
        if (from != null) {
            tag.putBoolean("giga_firing", firing);
            AzatothPlayback.write(tag, "giga_from", from);
            AzatothPlayback.write(tag, "giga_to", to);
            AzatothPlayback.write(tag, "giga_focus", CENTER.add(0, 5.15, 0));
        }
    }

    void clear() {
        corner = mark = from = to = null;
        staff = released = null;
        target = null;
        firing = false;
    }
}
