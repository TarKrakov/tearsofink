package com.tarkrakov.tearsofink.travel;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.Explosion;

import java.util.UUID;
import java.util.function.Predicate;

/** Server-side attribution for direct hits, projectiles and independently owned companions. */
public final class CombatAttribution {
    private static final int MAX_LINKS = 4;
    private static final ThreadLocal<Blast> EXPLOSION = new ThreadLocal<>();
    private static final Hit UNATTRIBUTED = new Hit(null, false);

    private record Blast(Explosion explosion, DamageSource original) {}

    public record Hit(Entity actor, boolean companion) {
        public ServerPlayer player() {
            return actor instanceof ServerPlayer player && player.isAlive() && !player.hasDisconnected() ? player : null;
        }
    }

    private CombatAttribution() {}

    public static void duringExplosion(Explosion explosion, DamageSource source, Runnable run) {
        Blast previous = EXPLOSION.get();
        EXPLOSION.set(new Blast(explosion, source));
        try {
            run.run();
        } finally {
            if (previous == null) EXPLOSION.remove();
            else EXPLOSION.set(previous);
        }
    }

    public static Object explosionEpisode(DamageSource source) {
        Blast blast = EXPLOSION.get();
        if (blast != null && blast.original() == source) return blast.explosion();
        if (!source.is(DamageTypeTags.IS_EXPLOSION)) return null;
        if (blast != null && source.getDirectEntity() != null
                && source.getDirectEntity() == blast.explosion().getDirectSourceEntity()) return blast.explosion();
        return source;
    }

    public static Hit resolve(ServerLevel level, Entity source, Predicate<Entity> inside) {
        Entity current = source;
        boolean companion = false;
        for (int links = 0; current != null && links <= MAX_LINKS; links++) {
            if (current.level() != level || !inside.test(current)) return UNATTRIBUTED;
            UUID ownerId = PetTravel.ownerId(current);
            if (ownerId != null) {
                companion = true;
                current = level.getEntity(ownerId);
            } else if (current instanceof TraceableEntity traced) {
                current = traced.getOwner();
            } else {
                return new Hit(current, companion);
            }
        }
        return UNATTRIBUTED;
    }

    public static Hit resolve(ServerLevel level, DamageSource source, Predicate<Entity> inside) {
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        Blast blast = EXPLOSION.get();
        if (direct == null && blast != null && blast.original() == source)
            direct = blast.explosion().getDirectSourceEntity();
        Hit hit = resolve(level, causing == null ? direct : causing, inside);
        if (direct == null || direct == causing || causing == null) return hit;
        if (direct.level() != level || !inside.test(direct)) return UNATTRIBUTED;
        Hit origin = resolve(level, direct, inside);
        if (origin.actor() == hit.actor() && origin.actor() != null)
            return new Hit(hit.actor(), hit.companion() || origin.companion());
        // Some DamageSources name a player as the cause and an unowned object (e.g. TNT) as the direct entity.
        if (origin.actor() == direct && PetTravel.ownerId(direct) == null) return hit;
        return UNATTRIBUTED;
    }
}
