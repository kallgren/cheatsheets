#!/usr/bin/env python3
"""Rasterise public/icons/icon.svg into opaque PNGs at 180, 192 and 512 px.

The SVG is the source of truth: a background rect and one centred rect on a
100x100 viewBox. Edges snap to whole pixels (keeping the rect centred) so the
PNGs are pure two-colour images with sharp corners. Standard library only.

Usage: python3 scripts/make-icons.py && python3 scripts/check-icons.py
"""

import struct
import xml.etree.ElementTree as ET
import zlib
from pathlib import Path

ICONS = Path(__file__).resolve().parent.parent / "public" / "icons"
SOURCE = ICONS / "icon.svg"
SIZES = (180, 192, 512)
NS = "{http://www.w3.org/2000/svg}"


def hex_rgb(value):
    value = value.lstrip("#")
    return bytes(int(value[i : i + 2], 16) for i in (0, 2, 4))


def load_rects():
    root = ET.parse(SOURCE).getroot()
    _, _, vb_w, vb_h = (float(v) for v in root.get("viewBox").split())
    rects = []
    for r in root.iter(f"{NS}rect"):
        x, y, w, h = (float(r.get(k, 0)) for k in ("x", "y", "width", "height"))
        rects.append((x / vb_w, y / vb_h, w / vb_w, h / vb_h, hex_rgb(r.get("fill"))))
    return rects


def snap(start, length, size):
    """Whole-pixel span for a fractional span, centred where the source is."""
    px = round(length * size)
    centre = (start + length / 2) * size
    lo = round(centre - px / 2)
    return lo, lo + px


def render(rects, size):
    pixels = [[None] * size for _ in range(size)]
    for x, y, w, h, colour in rects:
        x0, x1 = snap(x, w, size)
        y0, y1 = snap(y, h, size)
        for row in pixels[y0:y1]:
            row[x0:x1] = [colour] * (x1 - x0)
    return pixels


def write_png(path, pixels):
    size = len(pixels)
    raw = b"".join(b"\x00" + b"".join(row) for row in pixels)

    def chunk(kind, body):
        crc = zlib.crc32(kind + body) & 0xFFFFFFFF
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0)  # 8-bit RGB
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )


def main():
    rects = load_rects()
    for size in SIZES:
        out = ICONS / f"icon-{size}.png"
        write_png(out, render(rects, size))
        print(f"wrote {out.relative_to(ICONS.parent.parent)}")


if __name__ == "__main__":
    main()
