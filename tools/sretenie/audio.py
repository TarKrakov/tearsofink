"""Original positionable mono Foley and vocal synthesis for Sretenie.

The voice bank uses time-varying harmonic sources, vowel formants and shaped
breath. Earth, fabric and wood are generated from seeded noise and resonances.
"""
import argparse
import io
import subprocess
import wave

import numpy as np

from build_art import ASSETS

RATE = 44_100
DEST = ASSETS / "sounds/entity/sretenie"


def time(length):
    return np.arange(round(length*RATE),dtype=np.float64)/RATE


def points(t,keys):
    return np.interp(t,[x for x,_ in keys],[y for _,y in keys])


def band(rng,t,low,high):
    spectrum = np.fft.rfft(rng.standard_normal(len(t)))
    f = np.fft.rfftfreq(len(t), 1/RATE)
    weight = (1 - np.exp(-(f/low)**4))*np.exp(-(f/high)**4)
    signal = np.fft.irfft(spectrum*weight,n=len(t))
    return signal / max(1e-8, np.sqrt(np.mean(signal**2)))


def vocal(t, rng, melody, envelope, vowels, roughness=.18):
    pitch = points(t,melody)*(1+.017*np.sin(t*np.pi*9.1) + .008*np.sin(t*np.pi*14.9))
    phase = np.cumsum(pitch) * (2*np.pi/RATE)
    out = np.zeros_like(t)
    for partial in range(1,34):
        hz = pitch*partial
        formants = sum(gain*np.exp(-.5*((hz-center)/width)**2) for center,width,gain in vowels)
        out += (.23+formants)*np.sin(phase*partial+rng.uniform(-np.pi,np.pi))/partial**.82
    rasp = band(rng,t,220,2200)
    air = band(rng,t,620,4700)
    weight = points(t,envelope)
    return weight*(out*(.83+.17*np.sin(.5*phase+np.sin(t*7))) + roughness*rasp + .035*air)


def knock(t,rng,offset,pitch,weight=1):
    elapsed = np.maximum(0,t-offset)
    on = (t>=offset)*(1-np.exp(-235*elapsed))
    drum = np.sin(2*np.pi*(pitch*elapsed+1.9*(1-np.exp(-32*elapsed))))*np.exp(-11*elapsed)
    mud = band(rng,t,42,320)*np.exp(-17*elapsed)
    wood = band(rng,t,310,2800)*np.exp(-44*elapsed)
    return weight*on*(.75*drum + .25*mud + .12*wood)


def howl(seed):
    t = time(5.1)
    rng = np.random.default_rng(seed)
    variation = rng.uniform(.97,1.04)
    base = [(0,111),(1.2,153),(2.0,134),(2.8,130),(3.5,118),(4.1,97),(5.1,83)]
    out = np.zeros_like(t)
    for i,(transpose,gain,delay) in enumerate(((1,.77,0),(.66,.92,.19),(1.49,.47,.37),(1.94,.26,.56))):
        shifted = np.maximum(0,t-delay)
        contour = [(a,b*transpose*variation + 2*i*np.sin(a)) for a,b in base]
        envelope = [(0,0),(.20,0),(.63,.41),(1.23,.91),(1.85,.66),(2.56,.84),(3.34,.66),(4.1,.24),(4.50,0)]
        out += gain*vocal(shifted,rng,contour,envelope,[(350+i*80,110,1.7),(940+i*145,245,1.4),(2240,429,.32)],.11)
    tail = np.zeros_like(t)
    for delay,gain in ((.09,.12),(.16,.10),(.29,.07),(.39,.04)):
        index = round(delay*RATE)
        tail[index:] += out[:-index]*gain
    return out+tail


def breath(seed):
    rng = np.random.default_rng(seed)
    t = time(2.75)
    shape = points(t,[(0,0),(.21,.02),(.63,.66),(1.15,.5),(1.36,.06),(1.53,.1),(1.88,.8),(2.28,.45),(2.75,0)])
    return shape*(.61*band(rng,t,170,1120)*(1+.24*np.sin(42*t))+.37*band(rng,t,70,380))


def moan(seed):
    t = time(2.15)
    rng = np.random.default_rng(seed)
    vowel = [(410,130,1.7),(1120,290,1.1),(2200,400,.23)]
    env = [(0,0),(.17,.19),(.41,.70),(.73,.74),(1.03,.30),(1.25,.48),(1.65,.17),(2.15,0)]
    lo = vocal(t,rng,[(0,84),(.43,118),(.91,98),(1.5,79),(2.15,65)],env,vowel,.21)
    hi = vocal(t,rng,[(0,156),(.76,168),(1.0,143),(2.15,112)],env,[(520,150,1.4),(1610,300,1.3)],.06)
    return lo+.34*hi


def scream(seed):
    t = time(1.65)
    rng = np.random.default_rng(seed)
    env = [(0,0),(.11,.03),(.28,.32),(.41,.94),(.58,.8),(.76,.71),(1.05,.44),(1.28,.22),(1.65,0)]
    voice = vocal(t,rng,[(0,118),(.38,190),(.61,175),(.92,135),(1.65,87)],env,[(680,170,1.4),(1420,390,1.4),(2530,480,.52)],.27)
    voice += .46*vocal(t,rng,[(0,183),(.32,304),(.61,286),(1.08,211),(1.65,154)],env,[(590,169,1.5),(1730,360,1.7)],.16)
    return voice


def steps(seed):
    t = time(.81)
    rng = np.random.default_rng(seed)
    first = knock(t,rng,.034,49+rng.uniform(-7,7),1)
    settle = knock(t,rng,.147,58,.28)
    scrape = band(rng,t,440,2100)*points(t,[(0,0),(.06,.12),(.105,.18),(.22,.07),(.31,.1),(.48,0)])
    return first+settle+scrape


def smash(seed):
    t = time(1.9)
    rng = np.random.default_rng(seed)
    out = knock(t,rng,.035,44,1.0)+knock(t,rng,.100,51,.77)
    for when,gain in ((.07,.57),(.14,.37),(.20,.29),(.29,.21),(.44,.07),(.53,.04)):
        x = np.maximum(0,t-when)
        out += gain*band(rng,t,580,4200)*np.exp(-30*x)*(1-np.exp(-95*x))
    return out + .24*band(rng,t,48,350)*points(t,[(0,0),(.07,.53),(.18,.34),(.44,.18),(.94,.05),(1.9,0)])


def death(seed):
    t = time(3.75)
    rng = np.random.default_rng(seed)
    env = [(0,0),(.16,.72),(.30,.9),(.58,.63),(.89,.38),(1.18,.54),(1.52,.38),(2.11,.16),(2.67,0),(3.75,0)]
    sag = vocal(t,rng,[(0,119),(.16,156),(.4,137),(1.13,96),(1.6,81),(2.8,58)],env,
                [(410,181,1.76),(1110,220,.94)],.27)
    echo = vocal(t,rng,[(0,216),(.35,202),(.75,164),(1.25,126),(2.65,77)],env,
                 [(490,201,1.41),(1770,320,.94)],.15)
    earth = knock(t,rng,1.20,52,.37)+knock(t,rng,2.22,43,.62)
    cloth = band(rng,t,290,2200)*points(t,[(0,0),(.84,0),(1.06,.20),(1.53,.12),(2.19,.25),(2.69,.06),(3.75,0)])
    return sag+.48*echo+earth+cloth


SOUND_BANK = {
    "breath": (breath,2,.41), "moan": (moan,2,.54), "howl": (howl,2,.77),
    "scream": (scream,1,.76), "step": (steps,3,.57), "smash": (smash,1,.85), "death": (death,1,.75),
}


def wav(signal, peak):
    signal -= signal.mean()
    taper = round(.026*RATE)
    edge = np.sin(np.linspace(0,np.pi/2,taper))**2
    signal[:taper] *= edge
    signal[-taper:] *= edge[::-1]
    signal = peak*signal/np.max(np.abs(signal))
    buffer = io.BytesIO()
    with wave.open(buffer,"wb") as stream:
        stream.setparams((1,2,RATE,len(signal),"NONE","not compressed"))
        stream.writeframes(np.rint(signal*32767).astype("<i2").tobytes())
    return buffer.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    DEST.mkdir(parents=True,exist_ok=True)
    for n,(name,(synthesize,count,ceiling)) in enumerate(SOUND_BANK.items()):
        for i in range(1,count+1):
            path = DEST/f"{name}_{i}.ogg"
            if not args.check:
                subprocess.run(["ffmpeg","-v","error","-y","-i","pipe:0","-c:a","libvorbis","-q:a","5",str(path)],
                               input=wav(synthesize(6420+n*12+i),ceiling),check=True)
            encoded = subprocess.check_output(["ffmpeg","-v","error","-i",str(path),"-f","f32le","pipe:1"])
            decoded = np.frombuffer(encoded,dtype="<f4")
            peak = np.max(np.abs(decoded))
            assert 0 < peak < .99, (path,peak)
            meta = subprocess.check_output(["ffprobe","-v","error","-select_streams","a:0","-show_entries",
                                            "stream=channels,sample_rate,codec_name","-of","csv=p=0",str(path)])
            assert meta.strip()==b"vorbis,44100,1"
            print(f"{path.name:12} {len(decoded)/RATE:4.2f}s {20*np.log10(peak):5.1f} dBFS")


if __name__ == "__main__":
    main()
