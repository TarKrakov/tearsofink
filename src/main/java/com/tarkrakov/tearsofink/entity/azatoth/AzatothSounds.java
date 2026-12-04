package com.tarkrakov.tearsofink.entity.azatoth;

import com.tarkrakov.tearsofink.TearsOfInk;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class AzatothSounds {
    public record Cue(String name, int radius, float volume) {
        public String id() { return "azatoth_" + name; }
    }

    public static final List<Cue> CUES = List.of(
            new Cue("cloth", 16, .45f), new Cue("dash", 22, .72f),
            new Cue("orb_form", 20, .58f), new Cue("orb_release", 25, .75f),
            new Cue("orb_flight", 15, .41f), new Cue("orb_impact", 20, .66f),
            new Cue("zone_form", 25, .72f), new Cue("zone_warn", 19, .62f),
            new Cue("zone_pulse", 26, .76f), new Cue("zone_fade", 19, .48f),
            new Cue("repulse_ready", 16, .57f), new Cue("repulse_flick", 24, .81f),
            new Cue("repulse_wave", 23, .62f), new Cue("teleport_open", 23, .68f),
            new Cue("teleport_snap", 25, .98f), new Cue("teleport_fold", 22, .70f),
            new Cue("beam_charge", 32, .78f), new Cue("beam_release", 34, .84f),
            new Cue("beam_loop", 30, .67f), new Cue("beam_end", 27, .68f),
            new Cue("ascend", 34, .80f), new Cue("crystal_form", 30, .79f),
            new Cue("circles", 34, .74f), new Cue("field_loop", 29, .45f),
            new Cue("crystal_hit", 19, .67f), new Cue("crystal_break", 27, .81f),
            new Cue("descend", 29, .74f), new Cue("hurt", 17, .50f),
            new Cue("clap", 24, .77f), new Cue("portal_open", 30, .78f),
            new Cue("portal_leave", 26, .72f), new Cue("portal_close", 26, .65f),
            new Cue("giga_beam", 48, 1.24f));

    private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap<>();
    private static final Map<String, Cue> SETTINGS = new LinkedHashMap<>();

    private AzatothSounds() {}

    public static void register() {
        for (Cue cue : CUES) {
            var id = TearsOfInk.id(cue.id());
            EVENTS.put(cue.name, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, cue.radius)));
            SETTINGS.put(cue.name, cue);
        }
    }

    public static SoundEvent event(String name) { return EVENTS.get(name); }
    public static float volume(String name) { return SETTINGS.get(name).volume; }

    static void play(ServerLevel level, String name, Vec3 at, RandomSource random) {
        level.playSound(null, at.x, at.y, at.z, event(name), SoundSource.HOSTILE, volume(name),
                .96f + random.nextFloat() * .08f);
    }
}
