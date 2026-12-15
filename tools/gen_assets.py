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

# models: plate on the UP side of a pipe running along Z; the arrow in the texture points north.
base = {"north": 0, "east": 90, "south": 180, "west": 270}   # arrow direction -> uv rotation
for b, r in base.items():
    up = {"uv": [0, 0, 16, 16], "texture": "#sign", "tintindex": 0}
    if r: up["rotation"] = r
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
    tex = {"particle": "create_pipe_signs:block/pipe_sign", "sign": "create_pipe_signs:block/pipe_sign", "plain": "create_pipe_signs:block/pipe_sign_plain"}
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
              open(A + f"models/block/pipe_sign_stacked_{b}.json", "w"))
    json.dump(m, open(A + f"models/block/pipe_sign_{b}.json", "w"))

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
            ap = {"model": f"create_pipe_signs:block/pipe_sign_{b}"}
            if x: ap["x"] = x
            if y: ap["y"] = y
            for c in COLORS:
                for t in ("pipe", "cog", "shaft"):
                    variants[f"axis_along_first={flag},color={c},facing={face},reversed={str(rev).lower()},type={t},stacked=false"] = ap
                    variants[f"axis_along_first={flag},color={c},facing={face},reversed={str(rev).lower()},type={t},stacked=true"] = dict(ap, model=ap["model"].replace("pipe_sign_", "pipe_sign_stacked_"))
json.dump({"variants": variants}, open(A + "blockstates/pipe_sign.json", "w"), separators=(",", ":"))
print(len(variants), "variants")
