#!/usr/bin/env python3
"""Check all runtime Azatoth PNG, sound, subtitle and mixer registrations."""
import argparse
from array import array
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import sys
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
ASSET = ROOT / 'src/main/resources/assets/tears-of-ink'

# Approved Beyond the Veil V2 PCM sample counts and original OGG digests.
SCORE = {
    'azatoth_phase1': (
        (858432, 'c368c822e61d301c6f6fa911ba3a8a996b3d863de57ad10176fae3e3ddb7d1ad'),
        (1763616, '9c73bb9f3e77f186878bec40dc9d9d46c361587b34d87fc1ccb8525744892233')),
    'azatoth_air': (
        (795264, 'a528f94ffea016a2b2a21b39e39f59e23d66e9743ea9e11117341ec590744f67'),
        (1624416, '99817e9cb2c001e6db2942a667008d3e27eaa48a887e9a7af6d3d8b6653fdac7')),
    'azatoth_phase2': (
        (651072, '5cf27f3973ac9a1ac78a3d8b7020d0dff3c9d637522a8468dc862722f1235bf2'),
        (3544704, 'fa27f3fdd760de3c29e2fb0ad997de9508f60b0f3c689da1bbb3014356c2985e')),
}


def audio_format(path):
    return json.loads(subprocess.check_output(['ffprobe', '-v', 'error', '-show_streams',
                                              '-of', 'json', str(path)]))['streams'][0]


def verify_score(lang, definitions):
    for event, tracks in SCORE.items():
        assert definitions[event] == {'sounds': [{'name': f'tears-of-ink:{event}_intro', 'stream': True}]}
        assert all(table.get(f'mixer.tears-of-ink.event.{event}') for table in lang), event
        for segment, (sample_count, digest) in zip(('intro', 'loop'), tracks):
            path = ASSET / f'sounds/{event}_{segment}.ogg'
            assert hashlib.sha256(path.read_bytes()).hexdigest() == digest, path
            stream = audio_format(path)
            assert stream['codec_name'] == 'vorbis' and stream['channels'] == 2 and stream['sample_rate'] == '48000', path
            raw = subprocess.check_output(['ffmpeg', '-v', 'error', '-i', str(path), '-f', 'f32le', '-'])
            assert len(raw) == sample_count * 2 * 4, path
    print('Azatoth: Beyond the Veil V2 matches all six original OGG digests and decoded sample counts')


def verify_score_jar():
    jars = sorted(p for p in (ROOT / 'build/libs').glob('*.jar')
                  if not p.stem.endswith(('-sources', '-dev', '-javadoc')))
    assert jars, 'No game JAR in build/libs'
    for jar in jars:
        with ZipFile(jar) as archive:
            for event, tracks in SCORE.items():
                for segment, (_, digest) in zip(('intro', 'loop'), tracks):
                    path = f'assets/tears-of-ink/sounds/{event}_{segment}.ogg'
                    assert archive.namelist().count(path) == 1, (jar, path)
                    assert hashlib.sha256(archive.read(path)).hexdigest() == digest, (jar, path)
    print('Azatoth: Beyond the Veil V2 matches all six original OGG digests inside the game JAR')


def verify():
    sys.path.insert(0, str(ROOT / 'tools/blockbench'))
    from import_azatoth import outputs

    for path, data in outputs().items():
        assert path.read_bytes() == data, path
    dims = {
        'effect/azatoth/magic_circle_grand': (512, 512),
        'effect/azatoth/beam_core': (128, 32),
        'effect/azatoth/beam_outer': (128, 64),
        'entity/azatoth_crystal': (64, 64),
        'item/azatoth_test_relic': (16, 16),
    }
    for path, size in dims.items():
        data = (ASSET / f'textures/{path}.png').read_bytes()
        assert data[25] == 6 and struct.unpack('>II', data[16:24]) == size, path
    lang = [json.loads((ASSET / 'lang' / f'{code}.json').read_text()) for code in ('en_us', 'ru_ru')]
    definitions = json.loads((ASSET / 'sounds.json').read_text())
    events = {k: v for k, v in definitions.items() if k.startswith('azatoth_') and 'subtitle' in v}
    assert len(events) == 33
    hashes = set()
    for name, cue in events.items():
        entry = cue['sounds'][0]
        resource = entry['name'] if isinstance(entry, dict) else entry
        sound = ASSET / f"sounds/{resource.split(':')[1]}.ogg"
        assert sound.is_file() and all(table.get(cue['subtitle']) for table in lang), name
        stream = audio_format(sound)
        assert stream['codec_name'] == 'vorbis' and stream['channels'] == 1 and stream['sample_rate'] == '44100', name
        raw = subprocess.check_output(['ffmpeg', '-v', 'error', '-i', str(sound), '-f', 'f32le', '-'])
        samples = array('f')
        samples.frombytes(raw)
        if sys.byteorder != 'little':
            samples.byteswap()
        peak = max(map(abs, samples))
        assert .20 < peak < .99, (name, peak)
        if name.endswith('_loop'):
            assert abs(samples[-1] - samples[0]) < .16, name
        else:
            assert max(abs(samples[0]), abs(samples[-1])) < .1, name
        hashes.add(hashlib.sha256(raw).digest())
    assert len(hashes) == len(events), 'Duplicate sound data'
    print(f'Azatoth: verified {len(events)} distinct decoded mono cues, transitions, PNG dimensions, and both locales')
    verify_score(lang, definitions)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--score-jar', action='store_true', help='verify the approved music inside the built JAR')
    if parser.parse_args().score_jar:
        verify_score_jar()
    else:
        verify()
