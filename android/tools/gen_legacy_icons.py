#!/usr/bin/env python3
"""Legacy launcher-PNGs (mdpi..xxxhdpi) met pure stdlib — icoon v2.

Achtergrond: diagonale gradient #24365E -> #1D2B4A -> #16233C (angle 315,
per-pixel lerp tussen de 3 stops langs de diagonaal). Motief: bliksem +
hamerkop uit de v2-vector, geroteerd -20° om (54,54) + translate(4,1).
Round-varianten: cirkelclip met alpha (RGBA).
"""
import math, os, struct, zlib

STOPS = [(0x24, 0x36, 0x5E), (0x1D, 0x2B, 0x4A), (0x16, 0x23, 0x3C)]

def rgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))

# Polygonen in vector-coördinaten (108), tekenvolgorde = vector-volgorde.
POLYS = [
    ("#FFC61A", [(51, 36), (64, 36), (56, 50), (67, 57), (50, 80), (42, 63)]),
    ("#DCE8F8", [(34, 30), (74, 30), (78, 34), (78, 43), (74, 47), (34, 47), (30, 43), (30, 34)]),
    ("#FFFFFF", [(34, 30), (74, 30), (78, 34), (78, 36.5), (30, 40.5), (30, 34)]),
    ("#A9BED8", [(34, 30), (40, 30), (40, 47), (34, 47), (30, 43), (30, 34)]),
    ("#A9BED8", [(68, 30), (74, 30), (78, 34), (78, 43), (74, 47), (68, 47)]),
]

def transform(x, y):
    a = math.radians(-20); c, s = math.cos(a), math.sin(a)
    dx, dy = x - 54, y - 54
    return (54 + dx * c - dy * s + 4, 54 + dx * s + dy * c + 1)

POLYS_T = [(rgb(c), [transform(x, y) for x, y in pts]) for c, pts in POLYS]

def bg_at(vx, vy):
    # Diagonaal (315°): t loopt van hoek (0,108) naar (108,0)-richting benaderd via (vx + (108-vy)) / 216... 
    # Gebruik projectie langs de diagonaal: t = ((vx) + (108 - vy)) / 216 geeft 0..1 voor de gradientas.
    t = max(0.0, min(1.0, (vx + (108.0 - vy)) / 216.0))
    # Gradient begint bij startColor aan de lichte hoek; keer om zodat hoek linksboven startkleur heeft.
    t = 1.0 - t
    if t < 0.5:
        a, b, u = STOPS[0], STOPS[1], t * 2
    else:
        a, b, u = STOPS[1], STOPS[2], (t - 0.5) * 2
    return tuple(round(a[i] + (b[i] - a[i]) * u) for i in range(3))

def inside(px, py, poly):
    inside = False; n = len(poly); j = n - 1
    for i in range(n):
        xi, yi = poly[i]; xj, yj = poly[j]
        if ((yi > py) != (yj > py)) and (px < (xj - xi) * (py - yi) / ((yj - yi) or 1e-9) + xi):
            inside = not inside
        j = i
    return inside

def render(size, round_icon=False):
    rows = []
    for yy in range(size):
        row = bytearray(b"\x00")
        for xx in range(size):
            acc = [0, 0, 0, 0]; cnt = 0
            for oy in (0.25, 0.75):
                for ox in (0.25, 0.75):
                    vx = (xx + ox) / size * 108; vy = (yy + oy) / size * 108
                    col = bg_at(vx, vy); alpha = 255
                    if round_icon:
                        cx = (xx + ox) - size / 2; cy = (yy + oy) - size / 2
                        if cx * cx + cy * cy > (size / 2) ** 2:
                            col = (0, 0, 0); alpha = 0
                    for c, poly in POLYS_T:
                        if alpha and inside(vx, vy, poly): col = c
                    for k in range(3): acc[k] += col[k]
                    acc[3] += alpha
                    cnt += 1
            if round_icon:
                row.extend(bytes(v // cnt for v in acc))
            else:
                row.extend(bytes(v // cnt for v in acc[:3]))
        rows.append(bytes(row))
    raw = b"".join(rows)
    def chunk(tag, data):
        c = tag + data
        return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)
    color_type = 6 if round_icon else 2
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, color_type, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    return png

SIZES = {"mipmap-mdpi": 48, "mipmap-hdpi": 72, "mipmap-xhdpi": 96,
         "mipmap-xxhdpi": 144, "mipmap-xxxhdpi": 192}

def main():
    base = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
    for folder, size in SIZES.items():
        outdir = os.path.join(base, folder); os.makedirs(outdir, exist_ok=True)
        normal = render(size, False)
        rnd = render(size, True)
        with open(os.path.join(outdir, "ic_launcher.png"), "wb") as f: f.write(normal)
        with open(os.path.join(outdir, "ic_launcher_round.png"), "wb") as f: f.write(rnd)
        print(folder, size, len(normal), len(rnd))

if __name__ == "__main__":
    main()
