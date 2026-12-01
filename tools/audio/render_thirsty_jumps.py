#!/usr/bin/env python3
"""Original mono Withered flight cues; requires NumPy, SciPy and FFmpeg."""
from pathlib import Path
import sys
import subprocess
import numpy as np
from scipy import signal

RATE = 44100


def noise(rng, n, low, high):
    a = signal.sosfilt(signal.butter(2, [low, high], btype='bandpass', fs=RATE, output='sos'), rng.normal(size=n))
    return a / max(np.sqrt(np.mean(a*a)), 1e-9)


def envelope(t, times, values):
    return np.interp(t, times, values)


def render(kind):
    attack = kind == 'pounce'
    duration = .76 if attack else .44
    rng = np.random.default_rng(430781 if attack else 430782)
    t = np.arange(round(duration * RATE)) / RATE
    n = len(t)
    if attack:
        # A dry, forceful throat catch and an unvoiced rushing exhalation.
        pitch = envelope(t, [0,.055,.16,.34,.60,.76], [205,310,242,179,128,95])
        phase = 2*np.pi*np.cumsum(pitch*(1+.055*np.sin(2*np.pi*23*t)))/RATE
        voice = np.sin(phase)+.45*np.sin(2*phase+.3*np.sin(2*np.pi*37*t))+.22*np.sin(3*phase)
        rough = noise(rng,n,500,2500)*(.62+.38*np.sin(phase))
        throat = envelope(t,[0,.012,.06,.12,.20,.31,.40,.55,.76],[0,.85,1,.65,.82,.40,.28,.13,0])
        rush = envelope(t,[0,.018,.10,.26,.45,.60,.76],[0,.76,1,.84,.62,.34,0])
        a = throat*(.33*voice+.26*rough)+rush*(.20*noise(rng,n,1100,5700)+.17*noise(rng,n,220,900))
        peak = .60
    else:
        # Nonthreatening foot release and short airy sweep, no vocal alarm.
        impulse = envelope(t,[0,.008,.024,.065,.13,.44],[0,1,.64,.18,0,0])
        sweep = envelope(t,[0,.03,.095,.18,.29,.44],[0,.48,1,.64,.25,0])
        a = impulse*(.32*noise(rng,n,140,800)+.13*noise(rng,n,900,2400)) + sweep*(.26*noise(rng,n,350,1450)+.15*noise(rng,n,1200,4200))
        peak = .37
    a = signal.sosfilt(signal.butter(2,[135,7600],btype='bandpass',fs=RATE,output='sos'),a)
    fade = round(RATE*.009)
    taper = np.sin(np.linspace(0,np.pi/2,fade))**2
    a[:fade]*=taper
    a[-fade:]*=taper[::-1]
    return (a * peak / np.max(np.abs(a))).astype('<f4')


def main():
    output = Path(sys.argv[1]); output.mkdir(parents=True,exist_ok=True)
    for kind in ('pounce','hop'):
        subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-f','f32le','-ar',str(RATE),'-ac','1','-i','-','-c:a','libvorbis','-q:a','4','-fflags','+bitexact','-flags:a','+bitexact',str(output/f'thirsty_{kind}_01.ogg')],input=render(kind).tobytes(),check=True)

if __name__ == '__main__':
    main()
