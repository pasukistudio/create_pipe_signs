"""Generates the pipe label blocks (16 colours): sign textures, models, blockstates, loot, recipes, tag and lang entries."""
import os
import json, zlib, struct
R = "src/main/resources/"
A = R + "assets/create_pipe_signs/"
D = R + "data/create_pipe_signs/"

def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(sum((list(px(x, y)) for x in range(w)), [])) for y in range(h))
    def ch(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                           + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b""))


def peg(x0):
    return {"from": [x0, 7, 16], "to": [x0 + 2, 9, 20], "faces": {d: {"uv": [0, 0, 2, 4], "texture": "#edge"} for d in ("north", "south", "east", "west", "up", "down")}}
rot = {"north": 0, "east": 90, "south": 180, "west": 270, "up": 0, "down": 0}
COLORS = {  # name: (rgb of the dye, english, german)
 "white":(0xF9FFFE,"White","Weiße"),"orange":(0xF9801D,"Orange","Orange"),"magenta":(0xC74EBD,"Magenta","Magenta"),
 "light_blue":(0x3AB3DA,"Light Blue","Hellblaue"),"yellow":(0xFED83D,"Yellow","Gelbe"),"lime":(0x80C71F,"Lime","Hellgrüne"),
 "pink":(0xF38BAA,"Pink","Rosa"),"gray":(0x474F52,"Gray","Graue"),"light_gray":(0x9D9D97,"Light Gray","Hellgraue"),
 "cyan":(0x169C9C,"Cyan","Türkise"),"purple":(0x8932B8,"Purple","Violette"),"blue":(0x3C44AA,"Blue","Blaue"),
 "brown":(0x835432,"Brown","Braune"),"green":(0x5E7C16,"Green","Grüne"),"red":(0xB02E26,"Red","Rote"),"black":(0x1D1D21,"Black","Schwarze")}
def name(c): return "pipe_label" if c == "white" else c + "_pipe_label"
def board(c):
    r, g, b = (COLORS[c][0] >> 16) & 255, (COLORS[c][0] >> 8) & 255, COLORS[c][0] & 255
    mix = lambda v: int(v * 0.85 + 222 * 0.15)
    return (mix(r), mix(g), mix(b), 255)
def dark(col, f): return (int(col[0] * f), int(col[1] * f), int(col[2] * f), 255)

en, de = {"itemGroup.create_pipe_signs": "Create: Pipe Signs", "block.create_pipe_signs.pipe_sign": "Pipe Arrow Sign", "item.create_pipe_signs.pipe_sign": "Pipe Arrow Sign"},          {"itemGroup.create_pipe_signs": "Create: Pipe Signs", "block.create_pipe_signs.pipe_sign": "Rohr-Pfeilschild", "item.create_pipe_signs.pipe_sign": "Rohr-Pfeilschild"}
SYM = {"arrow": ("Flow arrow", "Fließrichtung"), "radioactive": ("Radioactive", "Radioaktiv"), "biohazard": ("Biohazard", "Biogefahr"),
       "corrosive": ("Corrosive", "Ätzend"), "toxic": ("Toxic", "Giftig"), "flammable": ("Flammable", "Entzündlich"),
       "explosive": ("Explosive", "Explosionsgefährlich"), "warning": ("Warning", "Warnung"), "voltage": ("High voltage", "Hochspannung")}
for k, (e_, g_) in SYM.items():
    en["symbol.create_pipe_signs." + k] = e_
    de["symbol.create_pipe_signs." + k] = g_
labels_tag = []
for c, (rgb, e, g) in COLORS.items():
    n = name(c)
    BOARD, EDGE, BORDER = board(c), dark(board(c), 0.7), dark(board(c), 0.45)
    def sign_tex(x, y, BOARD=BOARD, EDGE=EDGE, BORDER=BORDER):
        if 0 <= x < 26 and 0 <= y < 14:
            if 2 <= x < 26 and 2 <= y < 14:
                return BORDER if (x in (2, 25) or y in (2, 13)) else BOARD
            return EDGE
        if 0 <= x < 26 and 14 <= y < 16: return EDGE
        return (0, 0, 0, 0)
    png(A + f"textures/entity/signs/label_{c}.png", 64, 32, sign_tex)
    png(A + f"textures/item/{n}.png", 16, 16, lambda x, y, BOARD=BOARD, BORDER=BORDER:
        (0, 0, 0, 0) if y < 4 or y > 11 else (BORDER if (x in (0, 15) or y in (4, 11)) else BOARD))
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"create_pipe_signs:item/{n}"}}, open(A + f"models/item/{n}.json", "w"))
    json.dump({"textures": {"particle": f"create_pipe_signs:entity/signs/label_{c}", "edge": f"create_pipe_signs:entity/signs/label_{c}"},
               "elements": []}, open(A + f"models/block/{n}.json", "w"))
    variants = {}
    for f, y in rot.items():
        for w in ("true", "false"):
            v = {"model": f"create_pipe_signs:block/{n}"}
            if y: v["y"] = y
            variants[f"facing={f},waterlogged={w}"] = v
    json.dump({"variants": variants}, open(A + f"blockstates/{n}.json", "w"), indent=1)
    json.dump({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"create_pipe_signs:{n}"}],
               "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, open(D + f"loot_table/blocks/{n}.json", "w"), indent=1)
    labels_tag.append(f"create_pipe_signs:{n}")
    en[f"block.create_pipe_signs.{n}"] = en[f"item.create_pipe_signs.{n}"] = ("Pipe Label" if c == "white" else f"{e} Pipe Label")
    de[f"block.create_pipe_signs.{n}"] = de[f"item.create_pipe_signs.{n}"] = ("Rohrbeschriftung" if c == "white" else f"{g} Rohrbeschriftung")
    if c != "white":   # any label + a dye = a label in that colour
        json.dump({"type": "minecraft:crafting_shapeless", "ingredients": [{"tag": "create_pipe_signs:labels"}, {"item": f"minecraft:{c}_dye"}],
                   "result": {"id": f"create_pipe_signs:{n}", "count": 1}}, open(D + f"recipe/{n}_from_dye.json", "w"), indent=1)
os.makedirs(D + "tags/item", exist_ok=True)
json.dump({"values": labels_tag}, open(D + "tags/item/labels.json", "w"), indent=1)
json.dump({"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:paper"}] + [{"item": "minecraft:iron_nugget"}] * 3,
           "result": {"id": "create_pipe_signs:pipe_label", "count": 2}}, open(D + "recipe/pipe_label.json", "w"), indent=1)
json.dump(en, open(A + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
json.dump(de, open(A + "lang/de_de.json", "w"), indent=1, ensure_ascii=False)
print(len(COLORS), "colours")
