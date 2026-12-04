package com.tarkrakov.tearsofink.client.audio;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.AzatothMusic;
import com.tarkrakov.tearsofink.pantheon.AzatothMusic.Stage;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Local stereo score with the fades authored into the incoming AIR and P2 intros. */
public final class AzatothMusicClient {
    private static final int FADE_TICKS = 64;
    private static final int HEARTBEAT_TIMEOUT = 100;
    private static final int RETRY_TICKS = 40;
    private static final float MIX_VOLUME = .65f;

    private static UUID fight;
    private static ClientLevel scoreLevel;
    private static Stage stage = Stage.OFF;
    private static int sincePacket, retry;
    private static boolean hasScore;
    private static Track current, outgoing;

    private AzatothMusicClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(AzatothMusic.Sync.TYPE,
                (packet, context) -> context.client().execute(() -> receive(context.client(), packet)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset(client));
        ClientTickEvents.END_CLIENT_TICK.register(AzatothMusicClient::tick);
    }

    private static boolean inSanctuary(Minecraft client) {
        return client.level != null && client.player != null && client.player.isAlive()
                && PantheonTemple.isTemple(client.level);
    }

    public static boolean ownsMusic(Minecraft client) {
        return hasScore && stage != Stage.OFF && scoreLevel == client.level && inSanctuary(client);
    }

    private static void receive(Minecraft client, AzatothMusic.Sync packet) {
        if (packet.stage() == Stage.OFF || !inSanctuary(client)) {
            reset(client);
            return;
        }
        if (scoreLevel != client.level || !packet.fight().equals(fight)) {
            reset(client);
            fight = packet.fight();
            scoreLevel = client.level;
            hasScore = hasAllParts(client);
        }
        sincePacket = 0;
        if (stage == packet.stage()) return;
        stage = packet.stage();
        if (current != null) {
            stop(client, outgoing);
            outgoing = current;
            outgoing.fade();
            current = null;
        }
        if (scoreName(stage) != null) start(client);
    }

    private static void tick(Minecraft client) {
        if (stage == Stage.OFF) return;
        if (scoreLevel != client.level || !inSanctuary(client)) {
            reset(client);
            return;
        }
        if (client.isPaused()) return;
        if (++sincePacket > HEARTBEAT_TIMEOUT) {
            reset(client);
            return;
        }
        if (outgoing != null && outgoing.isStopped()) {
            stop(client, outgoing);
            outgoing = null;
        }
        if (retry > 0) retry--;
        if (retry == 0 && scoreName(stage) != null
                && (current == null || !client.getSoundManager().isActive(current))) start(client);
    }

    private static void start(Minecraft client) {
        stop(client, current);
        current = null;
        retry = RETRY_TICKS;
        hasScore = hasAllParts(client);
        if (!hasScore || client.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) return;
        current = new Track(scoreName(stage));
        client.getSoundManager().play(current);
    }

    private static boolean hasAllParts(Minecraft client) {
        for (String part : new String[]{"azatoth_phase1", "azatoth_air", "azatoth_phase2"}) {
            if (client.getResourceManager().getResource(audio(part, "intro")).isEmpty()
                    || client.getResourceManager().getResource(audio(part, "loop")).isEmpty()) return false;
        }
        return true;
    }

    private static String scoreName(Stage stage) {
        return switch (stage) {
            case FIRST -> "azatoth_phase1";
            case AIR -> "azatoth_air";
            case SECOND -> "azatoth_phase2";
            case OFF, FINALE -> null;
        };
    }

    private static ResourceLocation audio(String part, String segment) {
        return TearsOfInk.id("sounds/" + part + "_" + segment + ".ogg");
    }

    private static void stop(Minecraft client, Track track) {
        if (track == null) return;
        track.finish();
        client.getSoundManager().stop(track);
    }

    private static void reset(Minecraft client) {
        stop(client, current);
        stop(client, outgoing);
        current = outgoing = null;
        fight = null;
        scoreLevel = null;
        stage = Stage.OFF;
        sincePacket = retry = 0;
        hasScore = false;
    }

    private static final class Track extends AbstractTickableSoundInstance implements FabricSoundInstance {
        private final ResourceLocation loopFile;
        private int fadeLeft;
        private float fadeFrom;

        Track(String part) {
            super(SoundEvent.createVariableRangeEvent(TearsOfInk.id(part)), SoundSource.MUSIC, RandomSource.create());
            loopFile = audio(part, "loop");
            relative = true;
            attenuation = Attenuation.NONE;
            looping = false;
            volume = MIX_VOLUME;
            pitch = 1;
        }

        void fade() {
            fadeLeft = FADE_TICKS;
            fadeFrom = volume;
        }

        @Override public void tick() {
            if (fadeLeft == 0) return;
            float remaining = (float) --fadeLeft / FADE_TICKS;
            volume = fadeFrom * (float) (.5 - .5 * Math.cos(Math.PI * remaining));
            if (fadeLeft == 0) stop();
        }

        void finish() { stop(); }

        @Override public CompletableFuture<AudioStream> getAudioStream(
                SoundBufferLibrary loader, ResourceLocation introFile, boolean repeatInstantly) {
            return loader.getStream(introFile, false).thenCompose(intro ->
                    loader.getStream(loopFile, true).handle((loop, failure) -> {
                        if (failure != null) {
                            close(intro);
                            throw new CompletionException(failure);
                        }
                        if (!intro.getFormat().matches(loop.getFormat()) || !loop.getFormat().matches(intro.getFormat())) {
                            close(intro);
                            close(loop);
                            throw new CompletionException(new IOException("Azatoth score formats differ"));
                        }
                        return new OrionMusicClient.IntroThenLoop(intro, loop);
                    }));
        }

        private static void close(AudioStream stream) {
            try { stream.close(); } catch (IOException ignored) {}
        }
    }
}
