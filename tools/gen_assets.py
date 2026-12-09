import json, zlib, struct, os, glob
R = "src/main/resources/"
A = R + "assets/create_pipe_signs/"
for f in glob.glob(A + "models/block/*.json") + glob.glob(A + "textures/block/*.png"):
    os.remove(f)

FONT = {
"0":"01110 10001 10011 10101 11001 10001 01110","1":"00100 01100 00100 00100 00100 00100 01110",
"2":"01110 10001 00001 00010 00100 01000 11111","3":"11110 00001 00001 01110 00001 00001 11110",
"4":"00010 00110 01010 10010 11111 00010 00010","5":"11111 10000 11110 00001 00001 10001 01110",
"6":"00110 01000 10000 11110 10001 10001 01110","7":"11111 00001 00010 00100 01000 01000 01000",
"8":"01110 10001 10001 01110 10001 10001 01110","9":"01110 10001 10001 01111 00001 00010 01100",
"A":"01110 10001 10001 11111 10001 10001 10001","B":"11110 10001 10001 11110 10001 10001 11110",
"C":"01110 10001 10000 10000 10000 10001 01110","D":"11110 10001 10001 10001 10001 10001 11110",
"E":"11111 10000 10000 11110 10000 10000 11111","F":"11111 10000 10000 11110 10000 10000 10000",
"G":"01110 10001 10000 10111 10001 10001 01111","H":"10001 10001 10001 11111 10001 10001 10001",
"I":"01110 00100 00100 00100 00100 00100 01110","J":"00111 00010 00010 00010 00010 10010 01100",
"K":"10001 10010 10100 11000 10100 10010 10001","L":"10000 10000 10000 10000 10000 10000 11111",
"M":"10001 11011 10101 10101 10001 10001 10001","N":"10001 10001 11001 10101 10011 10001 10001",
"O":"01110 10001 10001 10001 10001 10001 01110","P":"11110 10001 10001 11110 10000 10000 10000",
"Q":"01110 10001 10001 10001 10101 10010 01101","R":"11110 10001 10001 11110 10100 10010 10001",
"S":"01111 10000 10000 01110 00001 00001 11110","T":"11111 00100 00100 00100 00100 00100 00100",
"U":"10001 10001 10001 10001 10001 10001 01110","V":"10001 10001 10001 10001 10001 01010 00100",
"W":"10001 10001 10001 10101 10101 11011 10001","X":"10001 10001 01010 00100 01010 10001 10001",
"Y":"10001 10001 01010 00100 00100 00100 00100","Z":"11111 00001 00010 00100 01000 10000 11111"}
SYMBOLS = [None] + list("0123456789") + [chr(ord("A") + i) for i in range(26)]

def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(sum((list(px(x, y)) for x in range(w)), [])) for y in range(h))
    def ch(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                           + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b""))

BG, BORDER, INK = (235, 235, 235, 255), (110, 110, 110, 255), (25, 25, 25, 255)
S = 32
def texture(sym, rev=False):
    glyph = None
    if sym:
        rows = FONT[sym].split()
        glyph = {(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c == "1"}
    def px(x, y):
        if x in (0, S - 1) or y in (0, S - 1):
            return BORDER
        ay = (S - 1 - y) if rev else y   # the arrow is mirrored for the opposite flow direction
        if glyph is None:   # big arrow, pointing up
            head = 5 <= ay <= 15 and abs(x - 15.5) <= (ay - 5) + 0.5
            shaft = 15 < ay <= 27 and 13 <= x <= 18
            return INK if head or shaft else BG
        # glyph turned 90 degrees counter-clockwise: its text runs along the arrow, readable from the side
        u, v = x - 2, y - 8
        if 0 <= u < 21 and 0 <= v < 15:
            gy, gx = u // 3, 4 - v // 3
            if (gx, gy) in glyph:
                return INK
        head = 5 <= ay <= 11 and abs(x - 27.5) <= (ay - 5) * 0.5 + 0.5
        shaft = 11 < ay <= 26 and 26 <= x <= 28
        return INK if head or shaft else BG
    return px

for i, sym in enumerate(SYMBOLS):
    png(A + f"textures/block/pipe_sign_{i}.png", S, S, texture(sym))
    png(A + f"textures/block/pipe_sign_{i}r.png", S, S, texture(sym, True))
png(A + "textures/item/pipe_sign.png", 16, 16, lambda x, y: (INK if (x in (0, 15) or y in (0, 15)) else
    (30, 160, 60, 255) if ((3 <= y <= 7 and abs(x - 7.5) <= (y - 3) + .5) or (7 < y <= 12 and 6 <= x <= 9)) else BG))

# --- models: plate on the UP side of a pipe running along Z, arrow towards +/-Z on the up face
base = {"north": 0, "east": 90, "south": 180, "west": 270}
for i in range(len(SYMBOLS)):
  for suf in ("", "r"):
    for b, r in base.items():
        up = {"uv": [0, 0, 16, 16], "texture": "#sign", "tintindex": 0}
        if r: up["rotation"] = r
        side = {"uv": [0, 15, 16, 16], "texture": "#sign", "tintindex": 0}
        m = {"textures": {"particle": "create_pipe_signs:block/pipe_sign_0", "sign": f"create_pipe_signs:block/pipe_sign_{i}{suf}"},
             "elements": [{"from": [4, 12, 4], "to": [12, 12.4, 12],
                           "faces": {"up": up, "north": side, "south": side, "east": side, "west": side}}]}
        json.dump(m, open(A + f"models/block/pipe_sign_{i}{suf}_{b}.json", "w"))

# --- blockstate: rotations (Minecraft applies x first, then y)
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
            want = axisdir[axis][1]
            sol = None
            for b in base:
                for x in range(0, 360, 90):
                    for y in range(0, 360, 90):
                        if sol is None and rot("up", x, y) == face and rot(b, x, y) == want:
                            sol = (b, x, y)
            b, x, y = sol
            for i in range(len(SYMBOLS)):
                ap = {"model": f"create_pipe_signs:block/pipe_sign_{i}{'r' if rev else ''}_{b}"}
                if x: ap["x"] = x
                if y: ap["y"] = y
                for c in COLORS:
                    for t in ("pipe", "cog", "shaft"):
                        key = f"axis_along_first={flag},color={c},facing={face},reversed={str(rev).lower()},symbol={i},type={t}"
                        variants[key] = ap
json.dump({"variants": variants}, open(A + "blockstates/pipe_sign.json", "w"), separators=(",", ":"))
print(len(variants), "variants,", len(SYMBOLS) * 4, "models")
