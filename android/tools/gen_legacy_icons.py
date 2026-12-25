#!/usr/bin/env python3
"""Genereer legacy launcher-PNGs (mdpi..xxxhdpi) met pure stdlib.

Rawn rasterizer: effen achtergrond #1D2B4A, motief in relatieve coördinaten
van de 108-vector (bliksem + hamerkop met segmentkleuren), geroteerd -22°
om het centrum en geschaald met 0.95 — exact zoals de vector-drawable.
Point-in-polygon per pixel (supersampling 2x voor randgladheid).
"""
import math, os, struct, zlib

BG = (0x1D, 0x2B, 0x4A)
POLYS = [
    ("#FFC61A", [(61,40),(43,64),(52,64),(47,80),(66,54),(56,54),(63,40)]),
    ("#EDF2FA", [(30,29),(78,29),(78,45),(30,45)]),
    ("#B9C8DC", [(30,29),(39,29),(39,45),(30,45)]),
    ("#B9C8DC", [(69,29),(78,29),(78,45),(69,45)]),
    ("#FFC61A", [(50,29),(58,29),(58,45),(50,45)]),
]

def rgb(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))

def transform(x, y):
    # schaal 0.95 om (54,54), dan rotatie -22° om (54,54)
    x = 54 + (x-54)*0.95; y = 54 + (y-54)*0.95
    a = math.radians(-22); c, s = math.cos(a), math.sin(a)
    dx, dy = x-54, y-54
    return (54 + dx*c - dy*s, 54 + dx*s + dy*c)

POLYS_T = [(rgb(c), [transform(x,y) for x,y in pts]) for c,pts in POLYS]

def inside(px, py, poly):
    inside = False; n = len(poly); j = n-1
    for i in range(n):
        xi, yi = poly[i]; xj, yj = poly[j]
        if ((yi > py) != (yj > py)) and (px < (xj-xi)*(py-yi)/((yj-yi) or 1e-9)+xi):
            inside = not inside
        j = i
    return inside

def render(size):
    rows = []
    for yy in range(size):
        row = bytearray(b"\x00")
        for xx in range(size):
            # 2x supersampling
            acc = [0,0,0]; cnt = 0
            for oy in (0.25, 0.75):
                for ox in (0.25, 0.75):
                    # pixel -> vector-coördinaten (108)
                    vx = (xx+ox)/size*108; vy = (yy+oy)/size*108
                    col = BG
                    for c, poly in POLYS_T:
                        if inside(vx, vy, poly): col = c
                    for k in range(3): acc[k] += col[k]
                    cnt += 1
            row.extend(bytes(v//cnt for v in acc))
        rows.append(bytes(row))
    raw = b"".join(rows)
    def chunk(tag, data):
        c = tag + data
        return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    return png

SIZES = {"mipmap-mdpi":48, "mipmap-hdpi":72, "mipmap-xhdpi":96,
         "mipmap-xxhdpi":144, "mipmap-xxxhdpi":192}

def main():
    base = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
    for folder, size in SIZES.items():
        outdir = os.path.join(base, folder); os.makedirs(outdir, exist_ok=True)
        data = render(size)
        for name in ("ic_launcher.png", "ic_launcher_round.png"):
            with open(os.path.join(outdir, name), "wb") as f: f.write(data)
        print(folder, size, len(data))

if __name__ == "__main__":
    main()
