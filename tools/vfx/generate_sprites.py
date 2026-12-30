"""Reproduce Wolfism's five original native particle sprites with the Python stdlib.

No external textures or image libraries are inputs. Run from any directory;
--output can target a separate verification folder instead of the live assets.
"""
from pathlib import Path
import argparse
import math
import struct
import zlib


def coverage(name, x, y):
    """Original geometric coverage functions, sampled at sixteen points per pixel."""
    r = math.hypot(x, y)
    if name == 'native_glint':
        # A crisp four-point flare with concave sides and a small soft centre.
        star = math.sqrt(abs(x) / .94) + math.sqrt(abs(y) / .94)
        edge = min(1, max(0, (1 - star) / .12))
        halo = .18 * max(0, 1 - r / .5) ** 2
        return max(edge, halo)
    if name == 'native_ring':
        return max(0, 1 - abs(r - .83) / .055)
    if name == 'native_mist':
        angle = math.atan2(y, x)
        boundary = .87 + .055 * math.sin(angle * 5 + .7) + .035 * math.sin(angle * 3 - .4)
        return max(0, 1 - (r / boundary) ** 2) ** 1.7
    if name == 'native_streak':
        # A tapered curved slash plus a fine parallel speed mark. Both fit the
        # existing .5:3.8 padded footprint used by the native quad renderer.
        t = (y + .96) / 1.92
        if not 0 < t < 1:
            return 0
        arc = math.sin(math.pi * t)
        centre = .026 * arc
        width = .105 * arc ** .85 * (.45 + .55 * t)
        slash = min(1, max(0, (1 - abs(x - centre) / max(width, .00001)) / .16))
        mark_t = (y + .74) / 1.32
        mark = 0
        if 0 < mark_t < 1:
            mark_width = .011 * math.sin(math.pi * mark_t)
            mark = .65 * min(1, max(0,
                (1 - abs(x + .088 - .012 * y) / max(mark_width, .00001)) / .25))
        return max(slash, mark)
    # Compact diamond punctuation, with enough solid coverage for rescue brackets.
    return min(1, max(0, (.9 - abs(x) - abs(y)) / .11))


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)


def generate(output):
    output.mkdir(parents=True, exist_ok=True)
    for name in ('native_glint', 'native_ring', 'native_mist', 'native_fleck', 'native_streak'):
        size = 64 if name in ('native_ring', 'native_streak') else 32
        pixels = bytearray()
        for y in range(size):
            pixels.append(0)
            for x in range(size):
                alpha = sum(coverage(name, (x + (sx + .5) / 4) / size * 2 - 1,
                    (y + (sy + .5) / 4) / size * 2 - 1) for sx in range(4) for sy in range(4)) / 16
                pixels.extend((255, 255, 255, round(255 * alpha)))
        png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0))
        png += chunk(b'IDAT', zlib.compress(bytes(pixels), 9)) + chunk(b'IEND', b'')
        (output / (name + '.png')).write_bytes(png)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=Path(__file__).resolve().parents[2] /
                        'src/main/resources/assets/wolfism/textures/particle')
    generate(parser.parse_args().output)
    print('Generated five original native Wolfism sprites.')
