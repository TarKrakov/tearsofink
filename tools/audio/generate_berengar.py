"""Render original mono Foley and vocal synthesis. Requires numpy, scipy and ffmpeg."""
import io
from pathlib import Path
import subprocess
import wave

import numpy as np
from scipy import signal

RATE = 32000
ROOT = Path(__file__).resolve().parents[2]
DEST = ROOT / "src/main/resources/assets/tears-of-ink/sounds/berengar"

# Name, material, duration, fundamental/pivot, peak, variants.
CUES = [
    ("breath", "voice", .74, 54, .37, 3), ("breath_ink", "ink_voice", .81, 49, .43, 3),
    ("step", "earth", .34, 65, .48, 4), ("run_step", "earth", .32, 54, .57, 4),
    ("slash_right", "sweep", .44, 790, .55, 2), ("slash_left", "sweep", .47, 1050, .54, 2),
    ("slash_double", "duplex", .59, 680, .62, 2), ("blade_hit", "metal", .29, 340, .60, 3),
    ("hook_ready", "voice", .32, 64, .48, 2), ("hook_swing", "duplex", .38, 1330, .59, 2),
    ("hook_grab", "metal", .36, 240, .54, 2), ("roar", "voice", 1.13, 61, .65, 2),
    ("roar_ink", "ink_voice", 1.19, 62, .70, 2), ("rupture_impact", "earth", .86, 38, .73, 1),
    ("rupture_ring", "bubble", .72, 220, .51, 1), ("rupture_front", "sweep", 1.02, 485, .55, 1),
    ("rupture_hit", "earth", .28, 93, .53, 2), ("leap_step", "earth", .37, 76, .54, 2),
    ("leap_takeoff", "duplex", .35, 430, .59, 2), ("leap_air", "sweep", .78, 340, .55, 1),
    ("leap_land", "earth", .81, 44, .75, 2), ("dash", "sweep", .47, 460, .58, 2),
    ("dash_hit", "earth", .23, 105, .50, 2), ("empower_voice", "ink_voice", 1.05, 54, .70, 1),
    ("empower_build", "bubble", .51, 160, .54, 1), ("empower_burst", "bubble", 1.05, 360, .68, 1),
    ("ink_launch", "duplex", .49, 555, .64, 2), ("ink_air", "bubble", .57, 240, .47, 2),
    ("ink_hit", "bubble", .26, 420, .55, 2), ("death_effort", "voice", 1.56, 49, .57, 1),
    ("sword_throw_right", "sweep", .67, 1170, .55, 1), ("sword_throw_left", "sweep", .73, 950, .54, 1),
    ("sword_land", "metal", .91, 220, .68, 4), ("chest", "earth", .51, 47, .67, 2),
    ("dissolve", "bubble", 1.52, 672, .56, 1),
]


def band(noise, frequency, quality=1.5):
    numerator, denominator = signal.iirpeak(float(np.clip(frequency, 35, RATE / 2 - 200)), quality, fs=RATE)
    return signal.lfilter(numerator, denominator, noise)


def render(kind, seconds, hz, peak, seed):
    rng = np.random.default_rng(seed)
    t = np.arange(round(seconds * RATE)) / RATE
    u = t / seconds
    hz *= rng.uniform(.94, 1.07)
    noise = rng.normal(0, 1, len(t))
    if kind in ("voice", "ink_voice"):
        # A jittering glottal source filtered by moving throat and nasal resonances.
        growl = kind == "ink_voice"
        jitter = band(noise, 36, .9)
        pitch = hz * (1 + .21 * np.sin(np.pi * u) - .31 * u + .20 * jitter)
        phase = np.cumsum(2 * np.pi * pitch / RATE)
        source = sum(np.sin(n * phase) / n**1.25 for n in range(1, 21))
        throat = .31 * band(source, 305, 4) + .29 * band(source, 920, 5) + .14 * band(source, 1580, 7)
        air = band(noise, 720, .85) * (.44 if growl else .26)
        y = (throat + air + .22 * np.sin(phase)) * np.sin(np.pi * u)**1.37
        if growl:
            y = np.tanh(y * (1.7 + .65 * np.sin(2 * np.pi * (23 * t + u * u)))) * .72 + .18 * band(noise, 2100)
    elif kind == "earth":
        phase = 2 * np.pi * hz * (t + .018 * (1 - np.exp(-50 * t)))
        y = .78 * np.sin(phase) * np.exp(-12 * u)
        y += .55 * band(noise, 580, .8) * np.exp(-10 * u)
        y += .22 * band(noise, 3200, .95) * np.exp(-35 * u)
        y += .22 * np.sin(phase * 2.14) * np.exp(-17 * u)
        for delay in (.064, .089, .117):
            spent = np.maximum(0, t - delay)
            y += .18 * band(noise, 320 + 6500 * delay) * (t > delay) * np.exp(-95 * spent)
    elif kind == "metal":
        y = .43 * band(noise, 2700, .8) * np.exp(-29 * u)
        for i, tone in enumerate((1, 1.51, 2.18, 3.74, 5.83, 8.67)):
            y += .42 / (1 + i * .38) * np.sin(2 * np.pi * hz * tone * t) * np.exp(-(4.2 + i * 1.7) * u)
        if seconds > .7:
            late = np.maximum(0, t - .17)
            y += .31 * np.sin(2 * np.pi * hz * 2.24 * late) * np.exp(-13 * late) * (t > .17)
    elif kind in ("sweep", "duplex"):
        envelope = np.exp(-((u - .44) / .23)**2)
        y = envelope * (.63 * band(noise, hz, .62) + .22 * band(noise, hz * 3, 1))
        y += .19 * envelope * np.sin(2 * np.pi * hz * .26 * (t + .65 * t * u))
        if kind == "duplex":
            y = .7 * y + .44 * np.exp(-((u - .67) / .15)**2) * band(noise, hz * 2.33, .77)
    else:
        y = .34 * band(noise, hz * 1.8, .66) * np.sin(np.pi * u)
        for _ in range(22):
            delay = rng.uniform(.02, seconds * .82)
            dt = np.maximum(0, t - delay)
            f = hz * rng.uniform(.54, 2.83)
            y += rng.uniform(.07, .19) * (t > delay) * np.sin(2*np.pi*f*(dt + .014*np.log1p(105*dt))) * np.exp(-39*dt)
        y += .19 * band(noise, 134, 1.2) * np.sin(np.pi * u)**2
    fade = np.minimum(np.clip(t / .007, 0, 1), np.clip((seconds - t) / .032, 0, 1))
    y *= fade
    y *= peak / max(np.max(np.abs(y)), 1e-8)
    stream = io.BytesIO()
    with wave.open(stream, "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        file.writeframes(np.rint(y * 32767).astype("<i2").tobytes())
    return stream.getvalue()


def main():
    DEST.mkdir(parents=True, exist_ok=True)
    for index, (name, kind, seconds, hz, peak, variants) in enumerate(CUES):
        for variant in range(1, variants + 1):
            audio = render(kind, seconds, hz, peak, (index + 1) * 107 + variant * 23)
            subprocess.run(
                ["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", "pipe:0",
                 "-c:a", "libvorbis", "-q:a", "4", str(DEST / f"{name}_{variant}.ogg")],
                input=audio, check=True,
            )


if __name__ == "__main__":
    main()
