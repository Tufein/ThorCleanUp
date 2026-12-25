#!/usr/bin/env python3
"""Pure-Python PNG-rasterizer (stdlib zlib/struct): ECHTE vierkante PNGs.

Tekent benaderd: afgeronde donkerblauwe tegel, witte hamerkop-balk,
gele bliksem-polygoon, wit sterretje. Gebruik als rsvg-convert/inkscape/
cairosvg niet beschikbaar zijn. Geen runtime-afhankelijkheid van ThorCleanUp.
"""
import struct
import zlib
from pathlib import Path

SIZES = [16, 22, 24, 32, 48, 64, 128, 256]
TILE = (0x1D, 0x2B, 0x4A)
BORDER = (0x33, 0x49, 0x6E)
WHITE = (0xED, 0xF2, 0xFA)
GREY = (0xB9, 0xC8, 0xDC)
YELLOW = (0xFF, 0xC6, 0x1A)
TRANSPARENT = (0, 0, 0, 0)

BOLT = [(69, 56), (52, 89), (62, 89), (54, 114), (77, 82), (66, 82), (73, 56)]
STAR = [(32, 89), (35.5, 96.5), (43, 100), (35.5, 103.5), (32, 111),
        (28.5, 103.5), (21, 100), (28.5, 96.5)]


def _rotate(x, y, cx=64, cy=64, deg=-26):
    import math
    r = math.radians(deg)
    dx, dy = x - cx, y - cy
    return (cx + dx * math.cos(r) - dy * math.sin(r),
            cy + dx * math.sin(r) + dy * math.cos(r))


BOLT_R = [_rotate(x, y) for x, y in BOLT]
HEAD = [_rotate(x, y) for x, y in [(28, 32), (100, 32), (100, 59), (28, 59)]]


def _in_poly(px, py, poly):
    inside = False
    n = len(poly)
    for i in range(n):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % n]
        if (y1 > py) != (y2 > py):
            x_at = x1 + (py - y1) * (x2 - x1) / (y2 - y1)
            if px < x_at:
                inside = not inside
    return inside


def _in_rounded(px, py, x0, y0, x1, y1, r):
    if not (x0 <= px <= x1 and y0 <= py <= y1):
        return False
    cx = min(max(px, x0 + r), x1 - r)
    cy = min(max(py, y0 + r), y1 - r)
    # in hoekgebied afstand tot hoekcentrum toetsen
    if (px < x0 + r or px > x1 - r) and (py < y0 + r or py > y1 - r):
        return (px - cx) ** 2 + (py - cy) ** 2 <= r * r
    return True


def _in_rot_head(px, py):
    # punt in ongeroteerde balk terugrekenen
    ux, uy = _rotate(px, py, deg=26)
    return 28 <= ux <= 100 and 32 <= uy <= 59


def _head_color(px, py):
    ux, _uy = _rotate(px, py, deg=26)
    if 59 <= ux <= 69:
        return YELLOW
    if ux < 43 or ux > 85:
        return GREY
    return WHITE


def pixel(x, y, size):
    """x,y in [0,size); tekent in 128-coördinaten."""
    s = 128.0 / size
    px, py = (x + 0.5) * s, (y + 0.5) * s
    if not _in_rounded(px, py, 6, 6, 122, 122, 27):
        return TRANSPARENT
    if not _in_rounded(px, py, 9, 9, 119, 119, 24):
        return BORDER + (255,)
    color = TILE
    if _in_rot_head(px, py):
        color = _head_color(px, py)
    if _in_poly(px, py, BOLT_R):
        # bliksem onder de balk tekenen (zoals SVG: polygoon eerst, balk erover)
        color = YELLOW
    if _in_rot_head(px, py):
        color = _head_color(px, py)
    if _in_poly(px, py, STAR):
        color = WHITE
    return color + (255,)


def encode_png(size):
    raw = bytearray()
    for y in range(size):
        raw.append(0)
        for x in range(size):
            raw.extend(pixel(x, y, size))

    def chunk(tag, data):
        c = struct.pack(">I", len(data)) + tag + data
        return c + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)  # RGBA
    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b""))


def main():
    here = Path(__file__).resolve().parent
    for size in SIZES:
        out_dir = here / f"{size}x{size}" / "apps"
        out_dir.mkdir(parents=True, exist_ok=True)
        out = out_dir / "thorcleanup.png"
        out.write_bytes(encode_png(size))
        print(f"{out} ({size}x{size})")
    scalable = here / "scalable" / "apps"
    scalable.mkdir(parents=True, exist_ok=True)
    src = here / "thorcleanup.svg"
    if src.is_file():
        (scalable / "thorcleanup.svg").write_bytes(src.read_bytes())
        print(f"{scalable/'thorcleanup.svg'}")


if __name__ == "__main__":
    main()
