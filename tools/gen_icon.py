"""Generates the 256x256 round mod icon in the Create-addon style. Run from the project root: py tools/gen_icon.py"""
import zlib, struct, math
W = H = 256
S = 4  # supersampling for the round edge
img = [[(0, 0, 0, 0)] * W for _ in range(H)]
def px(x, y, c):
    if 0 <= x < W and 0 <= y < H: img[y][x] = c
def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1): px(x, y, c)
def frame(x0, y0, x1, y1, fill, border, t=4):
    rect(x0, y0, x1, y1, border); rect(x0 + t, y0 + t, x1 - t, y1 - t, fill)
# background: blue gradient with blueprint grid
for y in range(H):
    for x in range(W):
        t = math.hypot(x - 128, y - 128) / 128
        c = (int(70 + 40 * t), int(140 + 30 * t), int(215 - 10 * t), 255)
        if x % 32 < 2 or y % 32 < 2: c = (min(255, c[0] + 28), min(255, c[1] + 28), min(255, c[2] + 20), 255)
        img[y][x] = c
# copper pipe, diagonal-free horizontal, big
rect(0, 96, W, 168, (118, 56, 40, 255))          # outline
rect(0, 100, W, 164, (176, 98, 74, 255))
rect(0, 100, W, 114, (212, 136, 104, 255)); rect(0, 150, W, 164, (138, 74, 56, 255))
for x in (28, 200): rect(x, 90, x + 28, 174, (118, 56, 40, 255)); rect(x + 3, 93, x + 25, 171, (150, 82, 62, 255))
# arrow sign on top
frame(70, 52, 186, 100, (240, 170, 40, 255), (50, 40, 30, 255), 5)
INK = (30, 24, 20, 255)
rect(112, 72, 162, 82, INK)                                # shaft
for i in range(26):                                        # long head, single-pixel tip at x=84, y=76/77
    h = max(1, round(i * 0.55))
    rect(84 + i, 77 - h, 85 + i, 77 + h, INK)
# text label in front
frame(56, 130, 200, 206, (240, 240, 236, 255), (50, 50, 50, 255), 5)
rect(76, 150, 176, 160, (40, 40, 40, 255)); rect(76, 174, 142, 184, (40, 40, 40, 255))
# round mask with light ring
for y in range(H):
    for x in range(W):
        d = math.hypot(x - 127.5, y - 127.5)
        if d > 126: img[y][x] = (0, 0, 0, 0)
        elif d > 118: img[y][x] = (232, 242, 255, 255)
        elif d > 114:
            c = img[y][x]; img[y][x] = (c[0] // 2, c[1] // 2, c[2] // 2, 255)
# soften the outer edge
for y in range(H):
    for x in range(W):
        d = math.hypot(x - 127.5, y - 127.5)
        if 125 < d <= 126.6 and img[y][x][3]: img[y][x] = img[y][x][:3] + (int(255 * (126.6 - d) / 1.6),)
raw = b"".join(b"\x00" + bytes(v for p in row for v in p) for row in img)
def ch(t, d):
    c = struct.pack(">I", len(d)) + t + d
    return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
png = b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)) + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b"")
open("src/main/resources/icon.png", "wb").write(png); open("docs/icon.png", "wb").write(png)
