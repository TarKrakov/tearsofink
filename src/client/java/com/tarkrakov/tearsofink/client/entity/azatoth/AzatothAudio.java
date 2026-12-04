package com.tarkrakov.tearsofink.client.entity.azatoth;

import com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothPlayback;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothSounds;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class AzatothAudio {
    private static final Map<AzatothEntity, Pair> TRACKED = new HashMap<>();

    private AzatothAudio() {}

    static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof AzatothEntity boss) TRACKED.put(boss,
                    new Pair(new Flow(boss, "beam_loop"), new Flow(boss, "field_loop")));
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            Pair pair = TRACKED.remove(entity);
            if (pair != null) pair.halt();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TRACKED.values().forEach(Pair::halt);
            TRACKED.clear();
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> TRACKED.values().forEach(Pair::update));
    }

    private record Pair(Flow beam, Flow field) {
        void halt() { beam.halt(); field.halt(); }

        void update() {
            beam.update();
            field.update();
        }
    }

    private static final class Flow extends AbstractTickableSoundInstance {
        private final AzatothEntity boss;
        private final boolean beam;
        private boolean playing;

        Flow(AzatothEntity boss, String cue) {
            super(AzatothSounds.event(cue), SoundSource.HOSTILE, RandomSource.create());
            this.boss = boss;
            beam = cue.equals("beam_loop");
            looping = true;
            delay = 0;
            volume = AzatothSounds.volume(cue);
        }

        void update() {
            var state = boss.visualFrame().state();
            String phase = state.getString("phase");
            boolean active = !boss.isRemoved() && (beam
                    ? beamPosition(state) != null
                    : phase.equals("AIR") || phase.equals("ASCENSION") && state.getInt("tick") >= 50);
            var sounds = Minecraft.getInstance().getSoundManager();
            if (active && !playing) {
                tick();
                sounds.play(this);
                playing = true;
            } else if (!active && playing) halt();
        }

        void halt() {
            Minecraft.getInstance().getSoundManager().stop(this);
            playing = false;
        }

        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            Vec3 at = beam ? beamPosition(boss.visualFrame().state()) : boss.position().add(0, 3, 0);
            if (at == null) return;
            x = at.x;
            y = at.y;
            z = at.z;
        }

        private Vec3 beamPosition(CompoundTag state) {
            if (state.getBoolean("giga_firing")) return AzatothPlayback.read(state, "giga_from");
            if (state.getString("clip").equals("beam_loop") && state.contains("beam_from"))
                return AzatothPlayback.read(state, "beam_from");
            if (state.contains("columns_start") && state.getInt("clock") - state.getInt("columns_start") >= AzatothTuning.COLUMN_WARNING) {
                var columns = state.getList("columns", Tag.TAG_COMPOUND);
                if (!columns.isEmpty()) return AzatothPlayback.read(columns.getCompound(0), "end");
            }
            return null;
        }
    }
}
