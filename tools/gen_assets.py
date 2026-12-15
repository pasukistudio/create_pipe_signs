"""Generates the arrow sign's textures, models and blockstate. Run from the project root: py tools/gen_assets.py"""
import json, zlib, struct, os, glob
R = "src/main/resources/"
A = R + "assets/create_pipe_signs/"
for f in glob.glob(A + "models/block/pipe_sign*.json") + glob.glob(A + "textures/block/pipe_sign*.png"):
    os.remove(f)

def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(sum((list(px(x, y)) for x in range(w)), [])) for y in range(h))
    def ch(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                           + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b""))

BG, BORDER, INK = (235, 235, 235, 255), (110, 110, 110, 255), (25, 25, 25, 255)
S = 32
def arrow(x, y):   # arrow pointing up, white plate (tinted at runtime)
    head = 5 <= y <= 15 and abs(x - 15.5) <= (y - 5) + 0.5
    shaft = 15 < y <= 27 and 13 <= x <= 18
    return INK if head or shaft else BG
png(A + "textures/block/pipe_sign.png", S, S, arrow)
png(A + "textures/block/pipe_sign_plain.png", S, S, lambda x, y: BORDER)   # solid dark colour for the frame
png(A + "textures/item/pipe_sign.png", 16, 16, lambda x, y: (INK if (x in (0, 15) or y in (0, 15)) else
    (30, 160, 60, 255) if ((3 <= y <= 7 and abs(x - 7.5) <= (y - 3) + .5) or (7 < y <= 12 and 6 <= x <= 9)) else BG))

# ---- hazard symbols: shapes in a unit square (0..1, y down), supersampled into 32x32 textures
import math
def disc(cx, cy, r): return lambda x, y: (x - cx) ** 2 + (y - cy) ** 2 <= r * r
def ring(cx, cy, r0, r1): return lambda x, y: r0 * r0 <= (x - cx) ** 2 + (y - cy) ** 2 <= r1 * r1
def rect(x0, y0, x1, y1): return lambda x, y: x0 <= x <= x1 and y0 <= y <= y1
def poly(pts):
    def f(x, y):
        inside = False
        j = len(pts) - 1
        for i in range(len(pts)):
            xi, yi = pts[i]; xj, yj = pts[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
                inside = not inside
            j = i
        return inside
    return f
def sector(cx, cy, r0, r1, a0, a1):   # angles in degrees, 0 = right, counter-clockwise on screen (y flipped)
    def f(x, y):
        d2 = (x - cx) ** 2 + (y - cy) ** 2
        if not (r0 * r0 <= d2 <= r1 * r1): return False
        a = math.degrees(math.atan2(-(y - cy), x - cx)) % 360
        return (a - a0) % 360 <= (a1 - a0) % 360
    return f
def bar(x0, y0, x1, y1, w):          # thick line segment
    dx, dy = x1 - x0, y1 - y0; L2 = dx * dx + dy * dy
    def f(x, y):
        t = max(0, min(1, ((x - x0) * dx + (y - y0) * dy) / L2))
        return (x - x0 - t * dx) ** 2 + (y - y0 - t * dy) ** 2 <= w * w
    return f
def union(*fs): return lambda x, y: any(f(x, y) for f in fs)
def minus(a, *bs): return lambda x, y: a(x, y) and not any(b(x, y) for b in bs)
def star(cx, cy, n, ro, ri):
    pts = []
    for i in range(2 * n):
        a = math.pi * i / n - math.pi / 2; r = ro if i % 2 == 0 else ri
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(pts)
def drop(cx, cy, r): return union(disc(cx, cy + r * 0.4, r), poly([(cx, cy - r * 1.5), (cx - r * 0.9, cy), (cx + r * 0.9, cy)]))
def tube(x0, y0, x1, y1): return bar(x0, y0, x1, y1, 0.06)

SYMBOLS = {
    "radioactive": union(disc(0.5, 0.5, 0.075), *[sector(0.5, 0.5, 0.15, 0.4, a - 30, a + 30) for a in (90, 210, 330)]),
    "biohazard": union(*[ring(0.5 + 0.17 * math.cos(math.radians(a)), 0.5 - 0.17 * math.sin(math.radians(a)), 0.13, 0.2) for a in (90, 210, 330)],
                       ring(0.5, 0.5, 0.0, 0.06)),
    "corrosive": union(
        # left tube pours onto a bar whose top is being eaten away (spikes)
        bar(0.40, 0.08, 0.12, 0.20, 0.055), bar(0.15, 0.17, 0.10, 0.20, 0.075),
        drop(0.13, 0.36, 0.04), drop(0.25, 0.46, 0.04),
        rect(0.04, 0.78, 0.48, 0.88), poly([(0.10, 0.78), (0.14, 0.60), (0.18, 0.78)]), poly([(0.24, 0.78), (0.29, 0.56), (0.34, 0.78)]),
        poly([(0.37, 0.78), (0.40, 0.64), (0.44, 0.78)]),
        # right tube pours onto a hand: palm, four fingers and a thumb
        bar(0.60, 0.08, 0.88, 0.20, 0.055), bar(0.85, 0.17, 0.90, 0.20, 0.075),
        drop(0.87, 0.36, 0.04), drop(0.75, 0.46, 0.04),
        rect(0.58, 0.72, 0.90, 0.84), rect(0.90, 0.80, 0.97, 0.90),
        rect(0.58, 0.60, 0.64, 0.73), rect(0.66, 0.56, 0.72, 0.73), rect(0.74, 0.57, 0.80, 0.73), rect(0.82, 0.61, 0.88, 0.73),
        bar(0.58, 0.80, 0.50, 0.66, 0.035)),
    "toxic": union(minus(union(disc(0.5, 0.38, 0.24), rect(0.38, 0.5, 0.62, 0.66)), disc(0.41, 0.4, 0.06), disc(0.59, 0.4, 0.06),
                         poly([(0.5, 0.46), (0.46, 0.54), (0.54, 0.54)]), rect(0.45, 0.6, 0.465, 0.67), rect(0.535, 0.6, 0.55, 0.67)),
                   bar(0.14, 0.7, 0.86, 0.94, 0.04), bar(0.86, 0.7, 0.14, 0.94, 0.04)),
    "flammable": minus(union(disc(0.5, 0.66, 0.26), poly([(0.6, 0.03), (0.28, 0.52), (0.74, 0.56)]), poly([(0.27, 0.28), (0.2, 0.62), (0.42, 0.5)])),
                       union(disc(0.5, 0.72, 0.11), poly([(0.5, 0.44), (0.4, 0.7), (0.6, 0.7)]))),
    "explosive": minus(star(0.5, 0.5, 8, 0.45, 0.2), disc(0.5, 0.5, 0.07)),
    "warning": minus(poly([(0.5, 0.08), (0.94, 0.86), (0.06, 0.86)]),
                     poly([(0.5, 0.22), (0.83, 0.8), (0.17, 0.8)]), ) if False else union(
        minus(poly([(0.5, 0.06), (0.95, 0.88), (0.05, 0.88)]), poly([(0.5, 0.22), (0.82, 0.8), (0.18, 0.8)])),
        rect(0.465, 0.38, 0.535, 0.62), disc(0.5, 0.7, 0.04)),
}
def symbol_pixel(shape, n=64):
    def px(x, y):
        hits = sum(shape((x + (i + .5) / 4) / n, (y + (j + .5) / 4) / n) for i in range(4) for j in range(4))
        return INK if hits >= 8 else BG
    return px
THICKEN = {}   # thin line art gets a bit heavier
GHS = dict(size=256, margin=0.03, red=True)   # UN GHS pictograms keep their diamond (the red border becomes dark ink)
SRC_OPTS = {"corrosive": GHS, "toxic": GHS, "flammable": GHS, "explosive": GHS, "warning": GHS,
            "radioactive": dict(size=256, margin=0.06), "biohazard": dict(size=256, margin=0.06)}
def from_source(name, size=64, margin=0.08, red=False):
    """Public-domain picture (tools/sources/<name>.png, see docs/CREDITS.md) -> dark ink on the light plate."""
    from PIL import Image
    im = Image.open(f"tools/sources/{name}.png").convert("RGBA")
    white = Image.new("RGBA", im.size, (255, 255, 255, 255)); white.alpha_composite(im)
    rgb = white.convert("RGB")
    # ink = pixels that are dark in every channel (this drops the red border of the GHS diamonds and the yellow of the triangle)
    mask = Image.new("L", im.size, 0)
    mask.putdata([255 if (max(px) < 95 or (red and px[0] > 140 and px[1] < 100 and px[2] < 100)) else 0 for px in rgb.getdata()])
    if name in THICKEN:
        from PIL import ImageFilter
        mask = mask.filter(ImageFilter.MaxFilter(THICKEN[name]))
    box = mask.getbbox()
    mask = mask.crop(box)
    inner = int(size * (1 - 2 * margin))
    k = min(inner / mask.width, inner / mask.height)
    mask = mask.resize((max(1, round(mask.width * k)), max(1, round(mask.height * k))), Image.LANCZOS)
    canvas = Image.new("L", (size, size), 0)
    canvas.paste(mask, ((size - mask.width) // 2, (size - mask.height) // 2))
    cov = canvas.load()
    def px(x, y):
        c = max(0.0, min(1.0, (cov[x, y] / 255 - 0.25) / 0.5))
        return tuple(round(BG[i] + (INK[i] - BG[i]) * c) for i in range(3)) + (255,)
    png(A + f"textures/block/pipe_sign_{name}.png", size, size, px)

for name, shape in SYMBOLS.items():
    if os.path.exists(f"tools/sources/{name}.png"):
        from_source(name, **SRC_OPTS.get(name, {}))
    else:
        png(A + f"textures/block/pipe_sign_{name}.png", 64, 64, symbol_pixel(shape))

# models: plate on the UP side of a pipe running along Z; the arrow in the texture points north.
base = {"north": 0, "east": 90, "south": 180, "west": 270}   # arrow direction -> uv rotation
SYMNAMES = ["arrow"] + list(SYMBOLS)
for sym_name, b, r in [(sn, bb, rr) for sn in SYMNAMES for bb, rr in base.items()]:
    up = {"uv": [0, 0, 16, 16], "texture": "#sign", "tintindex": 0}
    rr = r if sym_name == "arrow" else (r + 270) % 360   # symbols stand across the pipe, not along it
    if rr: up["rotation"] = rr
    side = {"uv": [0, 15, 16, 16], "texture": "#sign", "tintindex": 0}
    # plates are 0.4 px thick, plain and unshaded; a dark frame of thin bars runs along the edges of the ring
    shade = {"shade": False, "tintindex": 0}
    up["shade"] = False
    plain = dict(uv=[1, 1, 1.5, 1.5], texture="#sign", **shade)
    dark = dict(uv=[0, 0, 1, 1], texture="#plain", **shade)
    def faces(**over):
        f = {d: plain for d in ("up", "down", "north", "south", "east", "west")}
        f.update(over)
        return f
    def box(x0, y0, z0, x1, y1, z1, f):
        return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}
    ALLDARK = {d: dark for d in ("up", "down", "north", "south", "east", "west")}
    def bar(x0, y0, z0, x1, y1, z1):
        return box(x0, y0, z0, x1, y1, z1, ALLDARK)
    W, E = 0.5, 0.05   # bar width and how far the bars stand out of the plates (pixels)
    def frame(x0, y0, z0, x1, y1, z1):
        """The 12 edges of a box as thin dark bars."""
        bars = []
        for yy in ((y0 - E, y0 + W), (y1 - W, y1 + E)):
            for zz in ((z0 - E, z0 + W), (z1 - W, z1 + E)):
                bars.append(bar(x0 - E, yy[0], zz[0], x1 + E, yy[1], zz[1]))
        for xx in ((x0 - E, x0 + W), (x1 - W, x1 + E)):
            for zz in ((z0 - E, z0 + W), (z1 - W, z1 + E)):
                bars.append(bar(xx[0], y0 - E, zz[0], xx[1], y1 + E, zz[1]))
        for xx in ((x0 - E, x0 + W), (x1 - W, x1 + E)):
            for yy in ((y0 - E, y0 + W), (y1 - W, y1 + E)):
                bars.append(bar(xx[0], yy[0], z0 - E, xx[1], yy[1], z1 + E))
        return bars
    mid = "" if sym_name == "arrow" else sym_name + "_"
    stex = "create_pipe_signs:block/pipe_sign" + ("" if sym_name == "arrow" else "_" + sym_name)
    tex = {"particle": "create_pipe_signs:block/pipe_sign", "sign": stex, "plain": "create_pipe_signs:block/pipe_sign_plain"}
    top = lambda y0: box(3.6, y0, 4, 12.4, y0 + 0.4, 12, faces(up=up))
    SWAP = {'north': 'west', 'west': 'north', 'south': 'east', 'east': 'south'}
    def along(elements):
        """The ring is built around a pipe running along z; for east/west arrows the pipe runs along x."""
        if b in ('north', 'south'):
            return elements
        out_ = []
        for e in elements:
            f, t = e['from'], e['to']
            out_.append({'from': [f[2], f[1], f[0]], 'to': [t[2], t[1], t[0]], 'faces': {SWAP.get(k, k): v for k, v in e['faces'].items()}})
        return out_
    # alone: a closed ring around the pipe (core is 4..12), the arrow plate on top
    m = {"ambientocclusion": False, "textures": tex, "elements": along([top(12), box(3.6, 3.6, 4, 12.4, 4, 12, faces()),
         box(3.6, 4, 4, 4, 12, 12, faces()), box(12, 4, 4, 12.4, 12, 12, faces())] + frame(3.6, 3.6, 4, 12.4, 12.4, 12))}
    # with a label on the pipe: only the arrow plate, lying on the label's ring, with its own frame
    json.dump({"ambientocclusion": False, "textures": tex, "elements": along([top(12.4)] + frame(3.6, 12.4, 4, 12.4, 12.8, 12))},
              open(A + f"models/block/pipe_sign_stacked_{mid}{b}.json", "w"))
    json.dump(m, open(A + f"models/block/pipe_sign_{mid}{b}.json", "w"))

# blockstate: full variant keys (partial keys are not supported). Minecraft applies x first, then y.
def rx(d): return {"up": "north", "north": "down", "down": "south", "south": "up"}.get(d, d)
def ry(d): return {"north": "east", "east": "south", "south": "west", "west": "north"}.get(d, d)
def rot(d, x, y):
    for _ in range(x // 90): d = rx(d)
    for _ in range(y // 90): d = ry(d)
    return d
axisdir = {"x": ("west", "east"), "y": ("down", "up"), "z": ("north", "south")}
def first_flag(face_axis, axis):   # mirrors PipeSignBlock.stateFor
    return axis == ("y" if face_axis == "x" else "x")
COLORS = ["white","orange","magenta","light_blue","yellow","lime","pink","gray","light_gray","cyan","purple","blue","brown","green","red","black"]
variants = {}
for face in ["up", "down", "north", "south", "east", "west"]:
    fa = "y" if face in ("up", "down") else ("z" if face in ("north", "south") else "x")
    for axis in "xyz":
        if axis == fa: continue
        flag = str(first_flag(fa, axis)).lower()
        for rev in (False, True):
            want = axisdir[axis][0 if rev else 1]
            sol = None
            for b in base:
                for x in range(0, 360, 90):
                    for y in range(0, 360, 90):
                        if sol is None and rot("up", x, y) == face and rot(b, x, y) == want:
                            sol = (b, x, y)
            b, x, y = sol
            for sym_name in SYMNAMES:
                mid = "" if sym_name == "arrow" else sym_name + "_"
                ap = {"model": f"create_pipe_signs:block/pipe_sign_{mid}{b}"}
                if x: ap["x"] = x
                if y: ap["y"] = y
                for c in COLORS:
                    for t in ("pipe", "cog", "shaft"):
                        k = f"axis_along_first={flag},color={c},facing={face},reversed={str(rev).lower()},symbol={sym_name},type={t}"
                        variants[k + ",stacked=false"] = ap
                        variants[k + ",stacked=true"] = dict(ap, model=f"create_pipe_signs:block/pipe_sign_stacked_{mid}{b}")
json.dump({"variants": variants}, open(A + "blockstates/pipe_sign.json", "w"), separators=(",", ":"))
print(len(variants), "variants")
