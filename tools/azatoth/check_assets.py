#!/usr/bin/env python3
"""Check all runtime Azatoth PNG, sound, subtitle and mixer registrations."""
from array import array
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]
ASSET = ROOT / 'src/main/resources/assets/tears-of-ink'
sys.path.insert(0, str(ROOT / 'tools/blockbench'))
from import_azatoth import outputs


def verify():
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
    events = {k: v for k, v in definitions.items() if k.startswith('azatoth_')}
    assert len(events) == 32
    hashes = set()
    for name, cue in events.items():
        sound = ASSET / f"sounds/{cue['sounds'][0].split(':')[1]}.ogg"
        assert sound.is_file() and all(table.get(cue['subtitle']) for table in lang), name
        stream = json.loads(subprocess.check_output(['ffprobe', '-v', 'error', '-show_streams',
                                                    '-of', 'json', str(sound)]))['streams'][0]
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
    print('Azatoth: verified 32 distinct decoded mono cues, transitions, PNG dimensions, and both locales')


if __name__ == '__main__':
    verify()
