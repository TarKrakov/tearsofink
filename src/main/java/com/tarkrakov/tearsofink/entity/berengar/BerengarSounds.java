package com.tarkrakov.tearsofink.entity.berengar;

import com.tarkrakov.tearsofink.TearsOfInk;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class BerengarSounds {
    public record Cue(String name, float radius, float volume) {}

    public static final List<Cue> CUES = List.of(
            new Cue("breath", 16, .60f), new Cue("breath_ink", 18, .66f),
            new Cue("step", 22, .72f), new Cue("run_step", 26, .80f),
            new Cue("slash_right", 24, .86f), new Cue("slash_left", 24, .86f),
            new Cue("slash_double", 28, .90f), new Cue("blade_hit", 22, .80f),
            new Cue("hook_ready", 20, .75f), new Cue("hook_swing", 24, .84f),
            new Cue("hook_grab", 20, .76f), new Cue("roar", 40, .90f), new Cue("roar_ink", 42, .94f),
            new Cue("rupture_impact", 38, .95f), new Cue("rupture_ring", 28, .68f),
            new Cue("rupture_front", 30, .71f), new Cue("rupture_hit", 20, .72f),
            new Cue("leap_step", 24, .72f), new Cue("leap_takeoff", 30, .84f),
            new Cue("leap_air", 28, .78f), new Cue("leap_land", 38, .95f),
            new Cue("dash", 25, .75f), new Cue("dash_hit", 20, .72f),
            new Cue("empower_voice", 38, .89f), new Cue("empower_build", 30, .78f),
            new Cue("empower_burst", 36, .86f), new Cue("ink_launch", 26, .79f),
            new Cue("ink_air", 22, .65f), new Cue("ink_hit", 20, .77f),
            new Cue("death_effort", 32, .82f), new Cue("sword_throw_right", 26, .77f),
            new Cue("sword_throw_left", 26, .77f), new Cue("sword_land", 30, .90f),
            new Cue("chest", 31, .87f), new Cue("dissolve", 35, .84f));

    private record Registered(SoundEvent event, float volume) {}
    private static final Map<String, Registered> REGISTERED = new LinkedHashMap<>();

    private BerengarSounds() {}

    public static void register() {
        for (Cue cue : CUES) {
            var id = TearsOfInk.id("berengar_" + cue.name);
            var event = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, cue.radius));
            REGISTERED.put(cue.name, new Registered(event, cue.volume));
        }
    }

    static void play(BerengarEntity boss, String name, Vec3 at) {
        Registered cue = REGISTERED.get(name);
        float pitch = .96f + boss.getRandom().nextFloat() * .08f;
        boss.level().playSound(null, at.x, at.y, at.z, cue.event, SoundSource.HOSTILE, cue.volume, pitch);
    }
}
