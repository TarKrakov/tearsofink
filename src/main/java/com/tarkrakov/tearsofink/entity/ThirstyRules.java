package com.tarkrakov.tearsofink.entity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tick arithmetic shared by the server and the standalone checks. */
final class ThirstyRules {
    static final int SPAWN_MIN = 34, SPAWN_MAX = 60, PACK_SPACING = 112;
    static final int TERRITORY = 42, DETECT = 24, LEASH = 48;
    static final int PLAYER_DETECT = 48, PLAYER_LEASH = 64;
    static final int ROUND_LIMIT = 250, ROUND_PAUSE = 20, STAGGER = 12;
    static final int RETREAT = 18, RETREAT_LIMIT = 120;

    static boolean canLaunch(boolean player, boolean footing, boolean canopy) {
        return footing && (!player || canopy);
    }
    static final double GRAVITY = .065;

    private ThirstyRules() {}

    static int packSize(int rarityRoll, int sizeRoll) {
        return rarityRoll == 0 ? 1 : 3 + sizeRoll;
    }

    static boolean spawnDistance(double squared) {
        return squared >= SPAWN_MIN * SPAWN_MIN && squared <= SPAWN_MAX * SPAWN_MAX;
    }

    static boolean separates(double squared) {
        return squared >= PACK_SPACING * PACK_SPACING;
    }

    record Arc(double x, double y, double z, int ticks) {
        double height(int tick) {
            return y * tick / ticks + .5 * GRAVITY * tick * (ticks - tick);
        }
        double rise(int tick) {
            return height(tick) - height(tick - 1);
        }
        boolean withinSpeed(double horizontal, double vertical) {
            return Math.hypot(x, z) <= horizontal * ticks
                    && Math.max(Math.abs(rise(1)), Math.abs(rise(ticks))) <= vertical;
        }
    }

    static final class Round {
        private enum Stage { WAITING, ATTACKING, WITHDRAWING, DONE }
        private record Slot(long eligibleAt, Stage stage) {}
        private final Map<UUID, Slot> slots = new LinkedHashMap<>();
        final long deadline;
        private long nextStart;

        Round(List<UUID> members, long open) {
            deadline = open + ROUND_LIMIT;
            nextStart = open;
            for (int i = 0; i < members.size(); i++) {
                slots.put(members.get(i), new Slot(open + i * STAGGER, Stage.WAITING));
            }
        }

        boolean includes(UUID member) {
            return slots.containsKey(member);
        }

        boolean waiting(UUID member) {
            Slot slot = slots.get(member);
            return slot != null && slot.stage == Stage.WAITING;
        }

        boolean ready(UUID member, long now) {
            Slot slot = slots.get(member);
            return slot != null && slot.stage == Stage.WAITING && now >= slot.eligibleAt
                    && now >= nextStart && now < deadline;
        }

        boolean begin(UUID member, long now) {
            Slot slot = slots.get(member);
            if (!ready(member, now)) return false;
            slots.put(member, new Slot(slot.eligibleAt, Stage.ATTACKING));
            nextStart = now + STAGGER;
            return true;
        }

        boolean done(UUID member) {
            Slot slot = slots.get(member);
            return slot != null && slot.stage == Stage.DONE;
        }

        boolean attacking(UUID member) {
            Slot slot = slots.get(member);
            return slot != null && slot.stage == Stage.ATTACKING;
        }

        boolean withdrawing(UUID member) {
            Slot slot = slots.get(member);
            return slot != null && slot.stage == Stage.WITHDRAWING;
        }

        void retreat(UUID member) {
            if (attacking(member)) slots.put(member, new Slot(0, Stage.WITHDRAWING));
        }

        void finish(UUID member) {
            if (withdrawing(member)) slots.put(member, new Slot(0, Stage.DONE));
        }

        void remove(UUID member) {
            slots.remove(member);
        }

        boolean complete(Set<UUID> active, long now) {
            slots.keySet().retainAll(active);
            return now >= deadline || slots.values().stream().allMatch(slot -> slot.stage == Stage.DONE);
        }
    }
}
