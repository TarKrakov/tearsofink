package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.TempleNetwork;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodBattleBoundary;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodWall;
import com.tarkrakov.tearsofink.world.battlefield.BattlefieldFaunaBoundary;
import com.tarkrakov.tearsofink.world.ruins.Ruins;
import com.tarkrakov.tearsofink.world.sanctuary.Sanctuary;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SretenieProtection {
    private SretenieProtection() {}

    public static void init() {
        // Register ahead of ability/defence callbacks, which can consume resources or trigger ripostes.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, damage) -> allowDamage(target, source));
    }

    static boolean allowDamage(LivingEntity target, DamageSource source) {
        if (!(target.level() instanceof ServerLevel level) || source.is(DamageTypes.GENERIC_KILL)) return true;
        Entity direct = source.getDirectEntity();
        Entity actor = source.getEntity();
        Entity owner = owner(actor == null ? direct : actor);
        Entity directOwner = owner(direct);
        boolean against = target instanceof SretenieEntity;
        if (!against && !(actor instanceof SretenieEntity) && !(owner instanceof SretenieEntity)
                && !(direct instanceof SretenieEntity) && !(directOwner instanceof SretenieEntity)) return true;
        Vec3 origin = source.getSourcePosition();
        boolean protectedAttack = fullBox(target) || fullBox(actor) || fullBox(owner) || fullBox(direct)
                || fullBox(directOwner) || origin != null && Sanctuary.intersects(level, AABB.ofSize(origin, .01, .01, .01));
        if (protectedAttack && against) {
            ServerPlayer player = owner instanceof ServerPlayer p ? p : directOwner instanceof ServerPlayer p ? p : null;
            if (player != null) ((SretenieEntity) target).warnProtected(player);
        }
        return !protectedAttack;
    }

    static Entity owner(Entity entity) {
        // A pet or projectile can itself be the owner of another damage entity.
        for (int i = 0; i < 4; i++) {
            Entity next = entity instanceof TraceableEntity traced ? traced.getOwner()
                    : entity instanceof OwnableEntity owned ? owned.getOwner() : null;
            if (next == null || next == entity) return entity;
            entity = next;
        }
        return entity;
    }

    public static boolean fullBox(Entity entity) {
        return entity != null && entity.level() instanceof ServerLevel level
                && Sanctuary.intersects(level, entity.getBoundingBox());
    }

    static void sendWarning(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.tears-of-ink.sretenie_sanctuary"), true);
    }

    static boolean passable(ServerLevel level, InkLandsLayout layout, AABB box) {
        Vec3 feet = box.getBottomCenter();
        int x = (int) Math.floor(feet.x), z = (int) Math.floor(feet.z);
        if (!level.getWorldBorder().isWithinBounds(box)) return false;
        if (layout == null) return true;
        if (layout.depthInside(x, z) < 14 || BattlefieldFaunaBoundary.inside(level, feet.x, feet.z)
                || BlackwoodBattleBoundary.suppressesSpawn(level, feet.x, feet.z)) return false;
        var wall = BlackwoodWall.plan(level);
        return (wall == null || wall.distance(feet.x, feet.z) > 8) && !templeFootprint(layout, box);
    }

    private static boolean templeFootprint(InkLandsLayout layout, AABB box) {
        // The frozen layout supplies orientation for modern temples. For a legacy start
        // without orientation, reserve both possible 22x33 rectangles.
        var network = layout.templeNetwork();
        for (int[] point : Ruins.templePoints(layout)) {
            int x = point[0], z = point[1];
            if (!overlaps(box, x, z, 17, 17)) continue;
            var temple = network == null ? null : network.temples().stream()
                    .filter(t -> t.x() == x && t.z() == z && !t.starter()).findFirst().orElse(null);
            if (temple == null) {
                if (overlaps(box, x, z, 17, 12) || overlaps(box, x, z, 12, 17)) return true;
            } else {
                boolean eastWest = temple.rotation().rotate(Direction.SOUTH).getAxis() == Direction.Axis.X;
                int halfWidth = TempleNetwork.TEMPLATE_WIDTH / 2 + 1;
                int halfLength = TempleNetwork.TEMPLATE_LENGTH / 2 + 1;
                if (overlaps(box, x, z, eastWest ? halfLength : halfWidth, eastWest ? halfWidth : halfLength)) return true;
            }
        }
        return false;
    }

    private static boolean overlaps(AABB box, int x, int z, int halfX, int halfZ) {
        return box.maxX > x + .5 - halfX && box.minX < x + .5 + halfX
                && box.maxZ > z + .5 - halfZ && box.minZ < z + .5 + halfZ;
    }
}
