"""Verify the Withered sound files, positional wiring and default pack mix (NumPy, FFmpeg)."""

import itertools
import json
from pathlib import Path
import re
import subprocess
import sys
from zipfile import ZipFile

import numpy as np

ASSETS = Path("src/main/resources/assets/tears-of-ink")
RATE = 44100
DISTANCES = {"rasp": 20, "whistle": 24, "scream": 40, "pounce": 24, "hop": 14}
DURATION = {"rasp": (.75, 1.15), "whistle": (.65, 1.10), "scream": (1.18, 1.48),
            "pounce": (.70, .80), "hop": (.40, .48)}


def decode(path):
    info = json.loads(subprocess.check_output([
        "ffprobe", "-v", "error", "-show_streams", "-of", "json", str(path),
    ]))["streams"]
    assert len(info) == 1 and info[0]["codec_name"] == "vorbis", path
    assert info[0]["channels"] == 1 and int(info[0]["sample_rate"]) == RATE, path
    samples = np.frombuffer(subprocess.check_output([
        "ffmpeg", "-v", "error", "-xerror", "-i", str(path), "-f", "f32le", "-",
    ]), "<f4")
    assert np.all(np.isfinite(samples)) and .25 <= np.max(np.abs(samples)) < .8, path
    return samples


def check_pack(screams, lead, answer):
    # Worst distance assumption: all five sources next to the player, with no attenuation.
    interval = RATE // 5  # Four game ticks.
    cursor = np.arange(max(map(len, screams)) * 2)
    peak = 0
    for variants in itertools.product(range(3), repeat=5):
        mix = np.zeros(interval * 4 + len(cursor), dtype=np.float32)
        for index, variant in enumerate(variants):
            source = screams[variant]
            start = index * interval
            mix[start:start + len(source)] += (lead if index == 0 else answer) * source
        peak = max(peak, float(np.max(np.abs(mix))))
    rng = np.random.default_rng(29)
    for _ in range(400):
        mix = np.zeros(interval * 4 + len(cursor), dtype=np.float32)
        for index, variant in enumerate(rng.integers(0, 3, size=5)):
            source = screams[variant]
            pitch = rng.uniform(.94, 1.06)
            stretched = np.interp(cursor * pitch, np.arange(len(source)), source, right=0)
            start = index * interval
            mix[start:start + len(cursor)] += (lead if index == 0 else answer) * stretched
        peak = max(peak, float(np.max(np.abs(mix))))
    assert peak < .96, f"Pack peak leaves too little headroom ({peak:.3f})"
    return peak


def main():
    sounds = json.loads((ASSETS / "sounds.json").read_text())
    languages = [json.loads((ASSETS / "lang" / language).read_text()) for language in ("ru_ru.json", "en_us.json")]
    registration = Path("src/main/java/com/tarkrakov/tearsofink/sound/ModSounds.java").read_text()
    mixer = Path("src/client/java/com/tarkrakov/tearsofink/client/audio/AudioMixer.java").read_text()
    entity = Path("src/main/java/com/tarkrakov/tearsofink/entity/ThirstyEntity.java").read_text()
    gain = re.search(r"alarm == pack\.alarmAt \? (\.[0-9]+)f : (\.[0-9]+)f", entity)
    assert gain, "Pack gain convention changed"

    clips = {}
    files = []
    for kind, distance in DISTANCES.items():
        event = "thirsty_" + kind
        entry = sounds[event]
        assert all(entry["subtitle"] in lang and "mixer.tears-of-ink.group.thirsty" in lang for lang in languages)
        assert f'register("{event}", {distance})' in registration
        assert f'id("{event}"), Group.THIRSTY, SoundSource.HOSTILE,' in mixer
        count = 1 if kind in ("pounce", "hop") else 3
        names = [f"{event}_{i:02d}" for i in range(1, count + 1)]
        assert entry["sounds"] == [{"name": "tears-of-ink:" + name, "attenuation_distance": distance} for name in names]
        clips[kind] = []
        for name in names:
            path = ASSETS / "sounds" / (name + ".ogg")
            samples = decode(path)
            low, high = DURATION[kind]
            assert low <= len(samples) / RATE <= high, path
            clips[kind].append(samples)
            files.append(path)
    assert len({path.read_bytes() for path in files}) == len(files), "Duplicated audio"
    launch = entity.split("private void startFlight(", 1)[1].split("private Arc arc(", 1)[0]
    assert "level().playSound(null, this," in launch and "action == Action.POUNCE" in launch
    assert "ModSounds.THIRSTY_POUNCE : ModSounds.THIRSTY_HOP" in launch
    assert launch.count("playSound(") == 1, "Flight cue must play once on successful launch"
    peak = check_pack(clips["scream"], *map(float, gain.groups()))
    if len(sys.argv) > 1:
        with ZipFile(sys.argv[1]) as jar:
            for path in files + [ASSETS / "sounds.json"]:
                assert jar.read(str(path.relative_to("src/main/resources"))) == path.read_bytes(), path
    print(f"Withered audio: eleven original mono clips; five-member scream mix peak {peak:.3f}")


if __name__ == "__main__":
    main()
