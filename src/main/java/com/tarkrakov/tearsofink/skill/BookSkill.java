package com.tarkrakov.tearsofink.skill;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.vow.Vows;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/** Skills introduced by the new books use saved deadlines on the common world game clock. */
public final class BookSkill extends Skill {
    enum Action { GRASP, REPULSE, GRACE, CLEANSE, PASSIVE }

    private static final AttachmentType<Map<ResourceLocation, Long>> DEADLINES = AttachmentRegistry
            .<Map<ResourceLocation, Long>>builder()
            .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG))
            .copyOnDeath()
            .buildAndRegister(TearsOfInk.id("book_skill_deadlines"));

    private final Vow path;
    private final Action action;

    BookSkill(String id, Vow path, int cost, int cooldown, Action action) {
        super(TearsOfInk.id(id), path == Vow.INK ? cost : 0, path == Vow.SOUL ? cost : 0, cooldown);
        this.path = path;
        this.action = action;
    }

    @Override public Vow path() { return path; }

    @Override public boolean isActive() { return action != Action.PASSIVE; }

    boolean availableTo(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !PantheonCombat.observing(player)
                && ModDimensions.hasLandsRules(player.level()) && InkPowers.get(player).inside()
                && Vows.allows(player, this) && Skills.knows(player, this);
    }

    boolean hasTarget(ServerPlayer player) {
        return BookSkillActions.run(action, player, false);
    }

    @Override public boolean activate(ServerPlayer player, SkillInput input) {
        return BookSkillActions.run(action, player, true);
    }

    int timeLeft(ServerPlayer player) {
        var deadlines = player.getAttached(DEADLINES);
        if (deadlines == null) return 0;
        return (int) Math.max(0, deadlines.getOrDefault(id(), 0L) - now(player));
    }

    void startTimer(ServerPlayer player) {
        var old = player.getAttached(DEADLINES);
        var deadlines = old == null ? new HashMap<ResourceLocation, Long>() : new HashMap<>(old);
        deadlines.put(id(), now(player) + cooldownTicks());
        player.setAttached(DEADLINES, Map.copyOf(deadlines));
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }
}
