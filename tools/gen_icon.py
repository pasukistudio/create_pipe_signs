"""Generates the 256x256 mod icon. Run from the project root: py tools/gen_icon.py"""
import zlib, struct
W = H = 256
img = [[(0, 0, 0, 0)] * W for _ in range(H)]
def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1): img[y][x] = c
for y in range(H):
    t = y / H
    c = (int(120 + 60 * t), int(170 + 40 * t), int(225 - 20 * t), 255)
    for x in range(W): img[y][x] = c
rect(0, 176, W, H, (120, 120, 126, 255))
for x in range(0, W, 32): rect(x, 176, x + 2, H, (95, 95, 100, 255))
for y in range(176, H, 32): rect(0, y, W, y + 2, (95, 95, 100, 255))
rect(0, 86, W, 150, (176, 98, 74, 255)); rect(0, 86, W, 98, (204, 128, 98, 255)); rect(0, 138, W, 150, (138, 74, 56, 255))
for x in range(24, W, 64): rect(x, 82, x + 10, 154, (150, 82, 62, 255))
INK = (25, 25, 25, 255)
def sign(x0, col, left):
    rect(x0, 70, x0 + 64, 100, (60, 60, 60, 255)); rect(x0 + 3, 73, x0 + 61, 97, col)
    rect(x0 + 18, 83, x0 + 46, 88, INK)                      # shaft
    for i in range(10):                                       # head: tip on the pointing side
        hx = x0 + 10 + i if left else x0 + 53 - i
        rect(hx, 85 - i, hx + 1, 86 + i, INK)
sign(14, (240, 170, 40, 255), True); sign(96, (90, 190, 60, 255), False); sign(178, (60, 170, 210, 255), True)
rect(52, 118, 204, 172, (60, 60, 60, 255)); rect(56, 122, 200, 168, (235, 235, 235, 255))
rect(70, 132, 170, 140, (40, 40, 40, 255)); rect(70, 148, 140, 156, (40, 40, 40, 255))
raw = b"".join(b"\x00" + bytes(v for px in row for v in px) for row in img)
def ch(t, d):
    c = struct.pack(">I", len(d)) + t + d
    return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
png = b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)) + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b"")
open("src/main/resources/icon.png", "wb").write(png); open("docs/icon.png", "wb").write(png)
