package com.tarkrakov.tearsofink.pantheon;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.joml.Vector3f;

/** Cosmetic only: no attributes, combat timers, or world lighting. */
public final class BossAscensionAura {
    private static final DustParticleOptions[] GOLD = {
            new DustParticleOptions(new Vector3f(1f, .72f, .14f), .70f),
            new DustParticleOptions(new Vector3f(1f, .65f, .09f), .85f),
            new DustParticleOptions(new Vector3f(1f, .77f, .18f), 1.05f)
    };

    private BossAscensionAura() {}

    public static int stage(PantheonMode mode) {
        return switch (mode) {
            case ASCENSION_1 -> 1;
            case ASCENSION_2 -> 2;
            case ASCENSION_3 -> 3;
            default -> 0;
        };
    }

    public static float orionFinale(float time) {
        // Preserve the original white flash; withdraw gold as the white light rises.
        return 1 - Mth.clamp((time - .6f) / 3.6f, 0, 1);
    }

    public static float berengarFinale(float time) {
        return 1 - Mth.clamp((time - 6.62f) / 1.28f, 0, 1);
    }

    public static void particles(Mob boss, int stage, float strength) {
        if (!boss.level().isClientSide || stage < 1 || stage > 3 || boss.isInvisible()
                || boss.isRemoved() || strength <= 0) return;
        int interval = switch (stage) { case 1 -> 8; case 2 -> 4; default -> 2; };
        if (boss.tickCount % interval != 0) return;
        var random = boss.getRandom();
        int count = stage == 3 ? 2 : 1;
        for (int i = 0; i < count; i++) {
            if (strength < 1 && random.nextFloat() >= strength) continue;
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = boss.getBbWidth() * (.48 + random.nextDouble() * (.15 + stage * .08));
            boss.level().addParticle(GOLD[stage - 1],
                    boss.getX() + Math.cos(angle) * radius,
                    boss.getY() + boss.getBbHeight() * (.08 + random.nextDouble() * .92),
                    boss.getZ() + Math.sin(angle) * radius,
                    0, .018, 0);
        }
    }
}
