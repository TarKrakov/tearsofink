package com.tarkrakov.tearsofink.entity.azatoth;

import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

public final class AzatothCrystal extends Mob implements Enemy {
    private UUID bossId;
    private boolean shattered;

    public AzatothCrystal(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
        skipDropExperience();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, AzatothTuning.CRYSTAL_HP)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    void bind(AzatothEntity boss, int players) {
        bossId = boss.getUUID();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(AzatothTuning.crystalHealth(players));
        setHealth(getMaxHealth());
    }

    public UUID bossId() { return bossId; }

    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return isAlive(); }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || bossId == null || shattered
                || !(source.getEntity() instanceof ServerPlayer player)
                || !PantheonCombat.permitsInteraction(this, player)
                || !(level.getEntity(bossId) instanceof AzatothEntity boss) || !boss.hasCrystal(this)) return false;
        float before = getHealth();
        boolean hit = super.hurt(source, amount);
        if (!shattered && getHealth() < before) AzatothSounds.play(level, "crystal_hit", position(), getRandom());
        return hit;
    }

    @Override public void die(DamageSource source) {
        if (!(level() instanceof ServerLevel level) || shattered
                || !(level.getEntity(bossId) instanceof AzatothEntity boss)) return;
        shattered = true;
        AzatothSounds.play(level, "crystal_break", position(), getRandom());
        boss.crystalBroken(this);
        discard();
    }
}
