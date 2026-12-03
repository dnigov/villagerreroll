#!/usr/bin/env python3
"""Generates the 16x16 textures used by the VillagerReroll resource pack.

Run from the project root:
    python -I tools/generate_textures.py
"""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURE_DIR = os.path.join(ROOT, "resourcepack", "assets", "minecraft", "textures", "item")


def write_png(path, pixels):
    height = len(pixels)
    width = len(pixels[0])

    def chunk(kind, data):
        body = kind + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    raw = b""
    for row in pixels:
        raw += b"\x00" + b"".join(bytes(p) for p in row)
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    with open(path, "wb") as handle:
        handle.write(png)


def blank(size=16):
    return [[(0, 0, 0, 0) for _ in range(size)] for _ in range(size)]


def put(pixels, x, y, colour):
    if 0 <= y < len(pixels) and 0 <= x < len(pixels[y]):
        pixels[y][x] = colour


# --- reroll button ----------------------------------------------------------
def reroll_button():
    px = blank()
    paper = (237, 231, 214, 255)
    edge = (120, 96, 58, 255)
    shade = (208, 199, 178, 255)
    ink = (62, 49, 36, 255)
    green = (74, 158, 74, 255)

    # paper body
    for y in range(1, 15):
        for x in range(3, 13):
            put(px, x, y, paper)
    for x in range(3, 13):
        put(px, x, 1, edge)
        put(px, x, 14, edge)
    for y in range(1, 15):
        put(px, 3, y, edge)
        put(px, 12, y, edge)
    for y in range(2, 14):
        put(px, 11, y, shade)
    for x in range(4, 12):
        put(px, x, 13, shade)

    # circular refresh arrow: ring with a gap, plus an arrowhead
    cx = cy = 7.5
    for y in range(2, 14):
        for x in range(4, 12):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if 3.0 <= r <= 4.1:
                angle = math.degrees(math.atan2(-dy, dx)) % 360.0
                # gap between 15 deg and 55 deg (upper right)
                if not (15.0 <= angle <= 55.0):
                    put(px, x, y, ink)

    # arrowhead where the arc resumes (upper right, pointing clockwise)
    for (x, y) in [(10, 3), (11, 3), (10, 4), (11, 4), (9, 4), (11, 5)]:
        put(px, x, y, green)

    return px


# --- GUI background tile ----------------------------------------------------
def gui_background():
    px = blank()
    base = (198, 198, 198, 255)
    dark = (170, 170, 170, 255)
    light = (222, 222, 222, 255)
    for y in range(16):
        for x in range(16):
            put(px, x, y, base)
    for x in range(16):
        put(px, x, 0, dark)
        put(px, x, 15, light)
    for y in range(16):
        put(px, 0, y, dark)
        put(px, 15, y, light)
    return px


def main():
    os.makedirs(TEXTURE_DIR, exist_ok=True)
    write_png(os.path.join(TEXTURE_DIR, "reroll_button.png"), reroll_button())
    write_png(os.path.join(TEXTURE_DIR, "gui_background.png"), gui_background())
    print("Wrote textures to", TEXTURE_DIR)


if __name__ == "__main__":
    main()
