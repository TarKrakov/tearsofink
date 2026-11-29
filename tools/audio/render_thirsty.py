#!/usr/bin/env python3
"""Synthesize the Withered's original voice as mono Vorbis files (NumPy, SciPy, FFmpeg)."""

import argparse
from pathlib import Path
import subprocess

import numpy as np
from scipy import signal
from scipy.interpolate import PchipInterpolator

RATE = 44100
DURATIONS = {
    "rasp": (.79, .94, 1.08),
    "whistle": (.72, .87, 1.05),
    "scream": (1.21, 1.31, 1.41),
}


def curve(unit, time, value):
    return PchipInterpolator(time, value)(unit)


def band(audio, low, high):
    sos = signal.butter(2, [low, high], btype="bandpass", fs=RATE, output="sos")
    return signal.sosfilt(sos, audio)


def rms(audio):
    return np.sqrt(np.mean(audio**2))


def at_rms(audio, level):
    return audio * level / max(rms(audio), 1e-9)


def air(rng, count, low, high):
    return at_rms(band(rng.normal(size=count), low, high), 1)


def throat(rng, pitch, instability):
    """Aperiodic air pulses with alternating closure, filtered by an articulated vocal tract."""
    excitation = np.zeros(len(pitch))
    start = 0
    amplitude = 1
    while start < len(pitch):
        period = RATE / pitch[start] * rng.uniform(1 - instability, 1 + instability)
        width = min(max(6, round(period * rng.uniform(.36, .65))), len(pitch) - start)
        wave = np.sin(np.linspace(0, np.pi, width, endpoint=False))**1.7
        excitation[start:start + width] += amplitude * rng.uniform(.7, 1.24) * np.gradient(wave)
        start += max(1, round(period))
        amplitude = rng.uniform(.45, .89) if amplitude == 1 else 1
    return excitation


def tract(excitation, resonances):
    voice = np.zeros_like(excitation)
    for center, width, level in resonances:
        voice += at_rms(band(excitation, center - width / 2, center + width / 2), level)
    return voice


def rasp(t, u, rng):
    # Dry, close breathing, with two asymmetrical breaks where the folds catch.
    count = len(t)
    pitch = curve(u, [0, .19, .43, .62, 1], [96, 152, 115, 127, 75])
    excitation = throat(rng, pitch * rng.uniform(.91, 1.12), .24)
    vocal = tract(excitation, [(240, 175, .22), (680, 240, .67), (1490, 510, .28)])
    grit = air(rng, count, 380, 2550) * (.75 + .25 * np.sin(2 * np.pi * 26 * t))
    breath = air(rng, count, 840, 4850)
    valve = curve(u, [0, .09, .24, .36, .48, .68, .83, 1], [0, .22, 1, .31, .72, .32, .19, 0])
    return valve * (.55 * np.tanh(vocal + .34 * grit) + .18 * breath)


def whistle(t, u, rng):
    # An aspirated mouth whistle. Its pitch breaks downward and the air continues past the note.
    count = len(t)
    pitch = curve(u, [0, .15, .34, .49, .57, .85, 1], [920, 1620, 1570, 1340, 1460, 1040, 910])
    pitch *= rng.uniform(.92, 1.09)
    pitch += 18 * np.sin(2 * np.pi * 12.6 * t) + 6 * np.sin(2 * np.pi * 29 * t)
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    tone = np.sin(phase) + .16 * np.sin(2 * phase + .23 * np.sin(2 * np.pi * 19 * t))
    flutter = curve(u, [0, .12, .24, .43, .49, .60, .80, 1], [0, .12, 1, .78, .20, .54, .17, 0])
    coarse = air(rng, count, 950, 4150) * (.66 + .34 * np.sin(phase))
    inhalation = air(rng, count, 290, 1400)
    breath = curve(u, [0, .12, .30, .71, .90, 1], [0, .66, .85, .43, .25, 0])
    return flutter * (.70 * tone + .18 * coarse) + .16 * breath * inhalation


def scream(t, u, rng):
    # The breath tears into a human-like vowel, rises sharply and cracks back into a rasp.
    count = len(t)
    pitch = curve(u, [0, .09, .18, .32, .52, .65, .78, 1], [164, 235, 460, 652, 544, 591, 425, 189])
    pitch *= rng.uniform(.9, 1.11) * (1 + .041 * np.sin(2 * np.pi * 9.2 * t))
    source = throat(rng, pitch, .12)
    shut = tract(source, [(680, 310, .55), (1570, 430, .35), (2630, 590, .20)])
    open_voice = tract(source, [(1050, 440, .63), (2170, 615, .56), (3230, 660, .27)])
    mouth = curve(u, [0, .21, .37, .63, .82, 1], [0, .22, 1, .63, .19, 0])
    strained = throat(rng, pitch * 1.48, .18)
    fracture = tract(strained, [(1420, 415, .69), (2700, 575, .36)])
    edge = air(rng, count, 1250, 5700)
    low_breath = air(rng, count, 280, 1550)
    bark = curve(u, [0, .055, .13, .23, .36, .51, .59, .66, .75, .89, 1],
                 [0, .15, .28, .82, 1, .74, .29, .65, .28, .12, 0])
    voice = (1 - mouth) * shut + mouth * open_voice
    return bark * (.79 * np.tanh(voice + .2 * fracture + .19 * edge) + .12 * low_breath)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="directory for the nine thirsty_*.ogg files")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    voices = {"rasp": (rasp, .49), "whistle": (whistle, .43), "scream": (scream, .63)}
    for kind_index, (kind, (voice, peak)) in enumerate(voices.items()):
        for index, duration in enumerate(DURATIONS[kind], 1):
            rng = np.random.default_rng(271139 + kind_index * 997 + index * 29)
            t = np.arange(round(duration * RATE)) / RATE
            audio = band(voice(t, t / duration, rng), 135, 7600)
            fade = round(RATE * .014)
            taper = np.sin(np.linspace(0, np.pi / 2, fade))**2
            audio[:fade] *= taper
            audio[-fade:] *= taper[::-1]
            audio *= peak / np.max(np.abs(audio))
            dest = args.output / f"thirsty_{kind}_{index:02d}.ogg"
            subprocess.run([
                "ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(RATE),
                "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4", "-fflags", "+bitexact",
                "-flags:a", "+bitexact", str(dest),
            ], input=audio.astype("<f4").tobytes(), check=True)


if __name__ == "__main__":
    main()
