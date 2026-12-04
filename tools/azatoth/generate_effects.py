#!/usr/bin/env python3
"""Build the three new effects, the temporary crystal atlas and the proof sheet."""
from pathlib import Path
import math
import random

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'src/main/resources/assets/tears-of-ink/textures'
FX = ASSETS / 'effect/azatoth'
PREVIEW = ROOT / 'docs/previews/azatoth'
rng = random.Random(73129)
tau = math.tau


def grand():
    canvas = Image.new('RGBA', (512, 512))
    ink = ImageDraw.Draw(canvas, 'RGBA')
    center = (256, 256)
    lilac = (161, 125, 219, 204)
    violet = (91, 61, 143, 171)
    pale = (204, 172, 244, 224)

    def xy(radius, angle):
        return 256 + radius * math.cos(angle), 256 + radius * math.sin(angle)

    def filament(points, width=2, color=lilac):
        ink.line(points, fill=color, width=width, joint='curve')
        for x, y in points[::2]:
            if rng.random() < .32:
                ink.point((x + rng.choice([-2, 2]), y + rng.choice([-2, 2])), fill=violet)

    def ring(radius, variation, phase, width, color):
        filament([xy(radius + variation * math.sin(13 * a + phase) + .61 * math.cos(29 * a), a)
                  for a in (i * tau / 600 for i in range(601))], width, color)

    for spec in [(238, 1.4, 0, 3, violet), (230, 1.0, .4, 1, pale), (213, 1.6, 2, 2, lilac),
                 (202, 1.8, 3, 1, violet), (176, 1.2, 3, 2, lilac), (159, 1.3, 4, 1, violet),
                 (111, .7, 5, 1, pale), (70, 1.6, 6, 2, violet)]:
        ring(*spec)

    for i in range(48):
        angle = (i + .5) * tau / 48
        width = tau / 140
        points = [xy(215, angle - width), xy(222, angle), xy(216, angle + width * .8),
                  xy(229, angle + width * .58)]
        filament(points, 1 if i % 4 else 2, lilac if i % 4 else pale)
        if i % 2:
            x, y = xy(234, angle)
            ink.ellipse((x - 1, y - 1, x + 1, y + 1), fill=violet)

    for i in range(12):
        angle = i * tau / 12
        shift = tau / 40
        filament([xy(199, angle - shift), xy(185, angle - .046), xy(175, angle),
                  xy(185, angle + .046), xy(199, angle + shift)], 2, violet)
        filament([xy(173, angle), xy(145, angle + .11), xy(126, angle + .23),
                  xy(84, angle + .29), xy(69, angle + .26)], 2, lilac)
        filament([xy(173, angle), xy(145, angle - .11), xy(126, angle - .23),
                  xy(84, angle - .29), xy(69, angle - .26)], 1, violet)
        for radius in (145, 127, 105, 88):
            filament([xy(radius - 6, angle), xy(radius, angle + .034), xy(radius + 6, angle),
                      xy(radius, angle - .034), xy(radius - 6, angle)], 1, pale if radius == 127 else violet)

    glyph = Image.open(FX / 'magic_glyph.png').convert('RGBA')
    for i in range(6):
        angle = (i + .5) * tau / 6
        im = glyph.resize((51, 51), Image.Resampling.LANCZOS).rotate(-math.degrees(angle), Image.Resampling.BICUBIC)
        x, y = xy(187, angle)
        canvas.alpha_composite(im, (round(x - 25), round(y - 25)))
    core = glyph.resize((141, 141), Image.Resampling.LANCZOS).rotate(45, Image.Resampling.BICUBIC)
    canvas.alpha_composite(core, (center[0] - 70, center[1] - 70))
    data = np.asarray(canvas).copy()
    grain = np.random.default_rng(4332).uniform(.55, 1.14, size=(512, 512))
    data[..., 3] = np.minimum(255, data[..., 3] * grain).astype(np.uint8)
    return Image.fromarray(data)


def beam(width, height, core):
    y, x = np.indices((height, width))
    # Integer horizontal harmonics make the strip exactly periodic across tile boundaries.
    t = x * tau / width
    v = (y + .5) / height * 2 - 1
    wave = .065 * np.sin(2 * t) + .05 * np.sin(3 * t + 1.1) - .042 * np.cos(7 * t)
    distance = np.abs(v - wave)
    hair = np.zeros_like(v)
    for i in [-2, -1, 0, 1, 2]:
        path = wave + i * (.13 if core else .26) + .05 * np.sin((i + 5) * t + i * 1.3)
        hair += np.exp(-((v - path) / (.035 + .015 * np.cos(t * 3 + i))) ** 2) * (
            .58 + .28 * np.sin(t * (6 + i) + v * 20))
    detail = .5 + .5 * np.sin(t * 13 + 19 * v + .8 * np.cos(t * 3 - v * 17))
    body = np.maximum(0, 1 - (distance / (.64 if core else .94)) ** 1.9) ** (1.3 if core else 1.8)
    glow = np.minimum(1, hair * (1 if core else .48) + detail * (.28 if core else .18))
    colors = [(22, 12, 35), (233, 201, 255)] if core else [(13, 8, 24), (153, 99, 222)]
    value = np.stack([colors[0][i] + (colors[1][i] - colors[0][i]) * glow for i in range(3)], axis=-1)
    alpha = body * ((.83 if core else .64) + (.17 if core else .36) * glow)
    alpha *= np.minimum(1, (1 - np.abs(v)) * 14)
    data = np.dstack((value, alpha * 255)).astype(np.uint8)
    data[0, :, 3] = data[-1, :, 3] = 0
    return Image.fromarray(data)


def crystal():
    # Keep every plinth face dark basalt, with separate UV bands for the faceted glass.
    image = Image.new('RGBA', (64, 64))
    pix = image.load()
    for y in range(64):
        for x in range(64):
            purple = y >= 36
            n = rng.randint(-11, 12)
            if purple:
                fracture = (x + (y * 3 // 5) + (y // 7) ** 2) % 13
                sheen = 45 if fracture in (0, 1) else 17 if fracture in (2, 3, 4) else 0
                face = 7 * ((x // 8) % 3)
                color = (54 + n + sheen + face, 36 + n + sheen, 87 + n + sheen * 2 + face)
            else:
                seam = 9 if y % 5 == 0 else 0
                color = (44 + n + seam, 40 + n + seam, 50 + n + seam)
            pix[x, y] = (*color, 255)
    return image


def relic():
    image = Image.new('RGBA', (16, 16))
    draw = ImageDraw.Draw(image)
    draw.polygon([(8, 0), (12, 4), (13, 10), (8, 15), (3, 10), (4, 4)], fill=(37, 26, 48, 255))
    draw.line([(8, 1), (11, 4), (12, 9), (8, 13), (4, 9), (5, 4), (8, 1)], fill=(138, 105, 183, 255))
    draw.polygon([(8, 4), (10, 7), (8, 11), (6, 7)], fill=(203, 160, 247, 255))
    return image


def main():
    circle, core, outer, prism, icon = grand(), beam(128, 32, True), beam(128, 64, False), crystal(), relic()
    for path, image in [(FX / 'magic_circle_grand.png', circle), (FX / 'beam_core.png', core),
                        (FX / 'beam_outer.png', outer), (ASSETS / 'entity/azatoth_crystal.png', prism),
                        (ASSETS / 'item/azatoth_test_relic.png', icon)]:
        image.save(path)
    board = Image.new('RGB', (840, 620), (26, 23, 31))
    caption = ImageDraw.Draw(board)
    board.paste(circle, (15, 20), circle)
    caption.text((25, 551), 'magic_circle_grand / 512 x 512', fill='#e5cffa')
    for y, strip, label in [(62, outer, 'beam_outer / 128 x 64'), (255, core, 'beam_core / 128 x 32')]:
        repeated = Image.new('RGBA', (256, strip.height))
        for i in range(2):
            repeated.paste(strip, (i * 128, 0))
        repeated = repeated.resize((286, strip.height * 2), Image.Resampling.NEAREST)
        board.paste(repeated, (539, y), repeated)
        caption.text((539, y - 20), label, fill='#e5cffa')
    board.paste(prism.resize((128, 128), Image.Resampling.NEAREST), (539, 423))
    board.paste(icon.resize((64, 64), Image.Resampling.NEAREST), (708, 447), icon.resize((64, 64), Image.Resampling.NEAREST))
    caption.text((539, 564), 'temporary crystal UV and test relic', fill='#e5cffa')
    board.save(PREVIEW / 'combat_effects.png', optimize=True)


if __name__ == '__main__':
    main()
