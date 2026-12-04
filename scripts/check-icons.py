#!/usr/bin/env python3
"""Check the home-screen icons in public/icons against the spec (issue #8).

Each icon must be an opaque RGB PNG of the right size: a centered,
sharp-cornered ink rectangle about 44% wide and 60% tall on beige, kept
inside the central 80% safe zone. Standard library only.
"""

import struct
import sys
import zlib
from pathlib import Path

ICONS = Path(__file__).resolve().parent.parent / "public" / "icons"
SIZES = (180, 192, 512)
BEIGE = (0xE8, 0xE1, 0xD1)
INK = (0x36, 0x32, 0x2A)
WIDTH, HEIGHT = 0.44, 0.60
SAFE = 0.80


def read_png(path):
    """Decode an 8-bit PNG into (width, height, colour type, rows of pixels)."""
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG")
    pos, idat, ihdr = 8, b"", None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos : pos + 4])
        kind = data[pos + 4 : pos + 8]
        body = data[pos + 8 : pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            ihdr = struct.unpack(">IIBBBBB", body)
        elif kind == b"IDAT":
            idat += body
    width, height, depth, ctype, _, _, interlace = ihdr
    if depth != 8 or interlace != 0 or ctype not in (2, 6):
        return width, height, ctype, None
    bpp = 3 if ctype == 2 else 4
    raw = zlib.decompress(idat)
    stride = width * bpp
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(height):
        f = raw[i]
        line = bytearray(raw[i + 1 : i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b = prev[x]
            c = prev[x - bpp] if x >= bpp else 0
            if f == 1:
                line[x] = (line[x] + a) & 0xFF
            elif f == 2:
                line[x] = (line[x] + b) & 0xFF
            elif f == 3:
                line[x] = (line[x] + (a + b) // 2) & 0xFF
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                line[x] = (line[x] + pr) & 0xFF
        rows.append([tuple(line[x : x + 3]) for x in range(0, stride, bpp)])
        prev = line
    return width, height, ctype, rows


def check(size):
    path = ICONS / f"icon-{size}.png"
    if not path.exists():
        return [f"{path.name}: missing"]
    w, h, ctype, rows = read_png(path)
    if (w, h) != (size, size):
        return [f"{path.name}: is {w}x{h}, want {size}x{size}"]
    if ctype != 2:
        return [f"{path.name}: colour type {ctype}, want 2 (opaque RGB)"]
    errors = []
    colours = {px for row in rows for px in row}
    if colours != {BEIGE, INK}:
        extra = sorted(colours - {BEIGE, INK})[:5]
        errors.append(f"{path.name}: colours other than beige/ink: {extra}")
    ink = [(x, y) for y, row in enumerate(rows) for x, px in enumerate(row) if px == INK]
    if not ink:
        return errors + [f"{path.name}: no ink pixels"]
    xs, ys = [p[0] for p in ink], [p[1] for p in ink]
    x0, x1, y0, y1 = min(xs), max(xs) + 1, min(ys), max(ys) + 1
    if len(ink) != (x1 - x0) * (y1 - y0):
        errors.append(f"{path.name}: ink is not a solid sharp-cornered rectangle")
    lo, hi = size * (1 - SAFE) / 2, size * (1 + SAFE) / 2
    if x0 < lo or y0 < lo or x1 > hi or y1 > hi:
        errors.append(f"{path.name}: ink {x0},{y0}-{x1},{y1} leaves safe zone {lo}-{hi}")
    if abs((x1 - x0) - WIDTH * size) > 1 or abs((y1 - y0) - HEIGHT * size) > 1:
        errors.append(f"{path.name}: rect {x1 - x0}x{y1 - y0}, want ~{WIDTH * size:g}x{HEIGHT * size:g}")
    if abs(x0 - (size - x1)) > 1 or abs(y0 - (size - y1)) > 1:
        errors.append(f"{path.name}: rect not centred ({x0},{y0}-{x1},{y1})")
    return errors


def main():
    errors = [e for size in SIZES for e in check(size)]
    for e in errors:
        print(e, file=sys.stderr)
    if not errors:
        print(f"icons ok: {', '.join(map(str, SIZES))}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
