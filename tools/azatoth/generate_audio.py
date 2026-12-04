#!/usr/bin/env python3
"""Synthesize Azatoth's original mono sound set and update only its registry entries."""
import argparse
import json
from pathlib import Path
import re
import subprocess
import tempfile
import wave

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
ASSET = ROOT / 'src/main/resources/assets/tears-of-ink'
JAVA = ROOT / 'src/main/java/com/tarkrakov/tearsofink/entity/azatoth/AzatothSounds.java'
RATE = 44100
TAU = np.pi * 2

# duration, material, fundamental, chirp ratio, resonant mix, tail, peak, Russian and English subtitle
EVENTS = {
    'cloth': (.72, 'air', 680, .63, .05, .23, .42, 'Шелест ткани', 'Cloth rustles'),
    'dash': (.64, 'air', 250, .41, .32, .25, .66, 'Рывок Азатота', 'Azatoth glides'),
    'orb_form': (.47, 'glass', 288, 1.28, .74, .22, .58, 'Чернила сгущаются', 'Ink gathers'),
    'orb_release': (.31, 'drop', 172, .53, .42, .11, .68, 'Чернильный шар срывается', 'Ink orb launches'),
    'orb_flight': (.47, 'air', 360, .68, .43, .14, .44, 'Шорох чернильного шара', 'Ink orb hisses'),
    'orb_impact': (.43, 'drop', 121, .38, .52, .12, .70, 'Чернильный шар рассыпается', 'Ink orb bursts'),
    'zone_form': (.85, 'glass', 102, 1.41, .84, .34, .68, 'Раскрывается войд-зона', 'Void zone opens'),
    'zone_warn': (.27, 'glass', 412, 1.31, .68, .09, .54, 'Войд-зона пульсирует', 'Void zone warns'),
    'zone_pulse': (.47, 'drop', 88, .43, .77, .12, .77, 'Всплеск войд-зоны', 'Void zone erupts'),
    'zone_fade': (.52, 'air', 230, .49, .6, .18, .53, 'Войд-зона гаснет', 'Void zone fades'),
    'repulse_ready': (.32, 'fingers', 405, .76, .2, .085, .48, 'Азатот готовит щелбан', 'Azatoth readies a flick'),
    'repulse_flick': (.235, 'fingers', 225, .65, .34, .06, .82, 'Азатот даёт щелбан', 'Azatoth flicks'),
    'repulse_wave': (.43, 'air', 152, .48, .47, .12, .65, 'Волна щелбана', 'Repulsive wave'),
    'teleport_open': (.82, 'glass', 188, 1.85, .68, .29, .64, 'Раскрывается круг переноса', 'Teleport circle opens'),
    'teleport_snap': (.19, 'snap', 1860, .64, .19, .013, .90, 'Азатот щёлкает пальцами', 'Azatoth snaps his fingers'),
    'teleport_fold': (.52, 'glass', 241, .51, .66, .18, .60, 'Пространство схлопывается', 'Space folds'),
    'beam_charge': (2.37, 'rise', 91, 1.65, .86, .51, .68, 'Посох заряжает луч', 'Staff charges a beam'),
    'beam_release': (.58, 'drop', 72, .87, .7, .14, .81, 'Луч вырывается из посоха', 'Beam erupts from the staff'),
    'beam_loop': (1.66, 'loop', 83, 1, .57, .41, .60, 'Гул чернильного луча', 'Ink beam hums'),
    'beam_end': (1.11, 'glass', 144, .44, .73, .37, .66, 'Луч затихает', 'Beam falls silent'),
    'ascend': (2.4, 'rise', 59, 1.84, .85, .64, .70, 'Азатот поднимается', 'Azatoth ascends'),
    'crystal_form': (.73, 'glass', 245, 1.16, .88, .28, .67, 'Появляется кристалл', 'Crystal forms'),
    'circles': (1.31, 'rise', 112, 1.26, .86, .41, .69, 'Небесные круги раскрываются', 'Sky circles unfold'),
    'field_loop': (2.63, 'loop', 58, 1, .82, .59, .46, 'Резонанс небесных кругов', 'Sky circles resonate'),
    'crystal_hit': (.32, 'stone', 625, .98, .83, .105, .68, 'Удар по кристаллу', 'Crystal is struck'),
    'crystal_break': (.68, 'stone', 365, .69, .66, .21, .79, 'Кристалл разбивается', 'Crystal shatters'),
    'descend': (1.57, 'glass', 211, .34, .8, .49, .70, 'Круги гаснут, Азатот спускается', 'Circles fade as Azatoth descends'),
    'hurt': (.29, 'air', 199, .72, .43, .083, .56, 'Азатот вздрагивает', 'Azatoth recoils'),
    'clap': (.27, 'fingers', 450, .57, .18, .059, .84, 'Азатот хлопает', 'Azatoth claps'),
    'portal_open': (1.15, 'rise', 97, 1.32, .78, .44, .71, 'Азатот открывает портал', 'Azatoth opens a portal'),
    'portal_leave': (.98, 'air', 146, 1.14, .53, .30, .65, 'Азатот входит в портал', 'Azatoth enters the portal'),
    'portal_close': (.88, 'glass', 164, .4, .75, .24, .69, 'Портал закрывается', 'Portal closes'),
    'giga_beam': (1.48, 'blast', 71, .58, .92, .57, .88, 'Гига-луч Азатота гремит', 'Azatoth’s giga beam roars'),
}


def filtered_noise(rng, n, low, high, periodic=False):
    freq = np.fft.rfftfreq(n, 1 / RATE)
    band = (1 - np.exp(-(freq / low) ** 2)) * np.exp(-(freq / high) ** 2)
    if periodic:
        spectrum = rng.normal(size=len(freq)) + 1j * rng.normal(size=len(freq))
    else:
        spectrum = np.fft.rfft(rng.normal(size=n))
    samples = np.fft.irfft(spectrum * band, n)
    return samples / max(1e-8, np.std(samples))


def synth(event, index):
    duration, material, pitch, ratio, mix, tail, peak, *_ = event
    n = round(duration * RATE)
    t = np.arange(n) / RATE
    rng = np.random.default_rng(116754 + index * 997)
    air = filtered_noise(rng, n, 160, 2800, material == 'loop')
    grit = filtered_noise(rng, n, 1500, 8000, material == 'loop')
    phase = TAU * np.cumsum(pitch * (1 + (ratio - 1) * (1 - np.exp(-2.8 * t / duration)))) / RATE
    resonant = (np.sin(phase + .16 * np.sin(.63 * phase))
                + .44 * np.sin(2.07 * phase + .6)
                + .21 * np.sin(3.83 * phase + 1) * np.exp(-t / tail))
    if material == 'loop':
        theta = TAU * np.arange(n) / n
        modes = np.rint(pitch * duration * np.array([1, 1.51, 2.98, 4.12])).astype(int)
        resonance = sum(np.sin(k * theta + j + .17 * np.sin((j+2)*theta)) / (1 + j) ** 1.35
                        for j, k in enumerate(modes))
        samples = resonance * (.87 + .13 * np.sin(3 * theta + .3)) * mix + (1 - mix) * .55 * air + .07 * grit
    elif material in ('air', 'rise'):
        puff = np.sin(np.pi * np.minimum(1, t / duration)) ** (1.2 if material == 'air' else .65)
        if material == 'rise':
            resonant += .40 * np.sin(.746 * phase + .26 * np.sin(11 * t))
            puff *= .55 + .45 * np.minimum(1, t / (duration * .58))
        samples = puff * (mix * resonant + (1 - mix) * .86 * air + .07 * grit)
    elif material == 'snap':
        crack = np.exp(-t / .0038) * (1.28 * grit + .24 * air)
        reflection = np.exp(-np.abs(t - .009) / .0027) * (.42 * grit + .25 * air)
        samples = crack + reflection + mix * resonant * np.exp(-t / tail)
    elif material == 'fingers':
        attack = np.exp(-t / (.004 + .002 * (index % 4)))
        reflection = np.exp(-np.abs(t - (.011 + index % 4 * .0035)) / .004)
        body = np.exp(-t / tail)
        samples = attack * (air + .68 * grit) + reflection * .58 * air + mix * resonant * body
        samples += .1 * grit * np.exp(-np.maximum(0, t - .034) / .025) * (t > .034)
    elif material == 'stone':
        rattle = np.zeros(n)
        for j in range(3 if duration < .4 else 9):
            start = j * duration * .065 + rng.uniform(0, .01)
            rattle += np.exp(-np.maximum(0, t - start) / (.018 + .005 * j)) * (t >= start) / (1 + j * .52)
        samples = (air * .6 + grit * .8) * rattle + mix * resonant * np.exp(-t / tail)
    elif material == 'blast':
        impact = (air + .34 * grit) * np.exp(-t / .053)
        swell = (1 - np.exp(-t / .026)) * np.exp(-t / tail)
        sub = np.sin(.61 * phase + .6)
        roar = np.tanh(1.7 * resonant + .52 * air) * (.84 + .16 * np.sin(TAU * 27 * t))
        samples = .68 * np.tanh(impact) + swell * (mix * roar + .46 * sub + .16 * grit)
    elif material == 'drop':
        transient = np.exp(-t / .029)
        bloom = (1 - np.exp(-t / .017)) * np.exp(-t / tail)
        samples = mix * (resonant + .6 * np.sin(phase * .49)) * bloom + (air + .28 * grit) * transient * .8
        samples += .22 * air * bloom * (1 + np.sin(t * TAU * 31 + 1))
    else:
        bloom = (1 - np.exp(-t / .023)) * np.exp(-t / tail)
        resonant += .42 * np.sin(5.23 * phase) * np.exp(-3.1 * t / tail)
        samples = (mix * resonant + .30 * air + .07 * grit) * bloom
        samples += .22 * (air + grit * .3) * np.exp(-t / .032)
    if material != 'loop':
        edge = np.sin(np.minimum(1, t / (.0007 if material == 'snap' else .004)) * np.pi / 2)
        edge *= np.sin(np.minimum(1, (duration - t) / .035) * np.pi / 2)
        samples *= edge
    samples -= samples.mean()
    samples /= max(1e-8, np.max(np.abs(samples)))
    return np.int16(samples * peak * 32767)


def insert(path, values):
    text = path.read_text().rstrip()
    document = json.loads(text)
    assert all(key.startswith(('azatoth_', 'mixer.', 'subtitles.', 'entity.')) for key in values)
    existing = [key for key in values if key in document]
    if existing:
        assert all(document[key] == values[key] for key in values), path
        return
    addition = json.dumps(values, indent=2, ensure_ascii=False)[1:-2]
    path.write_text(text[:-2] + ',' + addition + '\n}\n')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cue', action='append', choices=EVENTS, help='regenerate only the specified audio cue')
    selected = parser.parse_args().cue
    directory = ASSET / 'sounds/azatoth'
    directory.mkdir(exist_ok=True)
    names = re.findall(r'new Cue\("([^"]+)"', JAVA.read_text())
    assert names == list(EVENTS), 'Sound and mixer registration mismatch'
    registry = {}
    localizations = dict(ru_ru={}, en_us={})
    with tempfile.TemporaryDirectory() as work:
        for index, (name, event) in enumerate(EVENTS.items()):
            if selected is None or name in selected:
                pcm = synth(event, index)
                wav = Path(work) / 'cue.wav'
                with wave.open(str(wav), 'wb') as stream:
                    stream.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
                    stream.writeframes(pcm.astype('<i2').tobytes())
                subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', str(wav), '-map_metadata', '-1',
                                '-c:a', 'libvorbis', '-q:a', '5', '-serial_offset', str(index + 1),
                                '-fflags', '+bitexact', str(directory / f'{name}.ogg')], check=True)
            subtitle = f'subtitles.tears-of-ink.azatoth_{name}'
            sound = f'tears-of-ink:azatoth/{name}'
            if name == 'giga_beam':
                sound = {'name': sound, 'attenuation_distance': 56}
            registry[f'azatoth_{name}'] = {'subtitle': subtitle, 'sounds': [sound]}
            for i, translations in enumerate(localizations.values()):
                translations[subtitle] = event[7 + i]
    insert(ASSET / 'sounds.json', registry)
    for lang, values in localizations.items():
        ru = lang == 'ru_ru'
        values['mixer.tears-of-ink.group.azatoth'] = 'Азатот' if ru else 'Azatoth'
        values['entity.tears-of-ink.azatoth'] = 'Азатот, Искатель Истины' if ru else 'Azatoth, Seeker of Truth'
        values['entity.tears-of-ink.azatoth_crystal'] = 'Кристалл Азатота' if ru else 'Azatoth’s Crystal'
        insert(ASSET / 'lang' / f'{lang}.json', values)


if __name__ == '__main__':
    main()
