"""Generates the pipe label's blockstate, model, sign texture, item texture, loot table, recipe and lang entries."""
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

# vanilla sign texture layout (64x32): the board front is the 24x12 area at (2,2); edges lie around it
BOARD, EDGE, BORDER = (222, 222, 214, 255), (150, 150, 144, 255), (90, 90, 90, 255)
def sign_tex(x, y):
    if 0 <= x < 26 and 0 <= y < 14:
        if 2 <= x < 26 and 2 <= y < 14:       # front/back face area
            on_border = x in (2, 25) or y in (2, 13)
            return BORDER if on_border else BOARD
        return EDGE
    if 0 <= x < 26 and 14 <= y < 16: return EDGE
    return (0, 0, 0, 0)
png(A + "textures/entity/signs/label.png", 64, 32, sign_tex)
png(A + "textures/item/pipe_label.png", 16, 16, lambda x, y:
    (0, 0, 0, 0) if y < 4 or y > 11 else (BORDER if (x in (0, 15) or y in (4, 11)) else BOARD))

# block model: two pegs from the board's wall side across the 4 px gap to the pipe (model faces north, wall to the south)
def peg(x0):
    f = lambda d: {"uv": [0, 0, 2, 4], "texture": "#edge"}
    return {"from": [x0, 7, 16], "to": [x0 + 2, 9, 20], "faces": {d: {"uv": [0, 0, 2, 4], "texture": "#edge"} for d in ("north", "south", "east", "west", "up", "down")}}
json.dump({"textures": {"particle": "create_pipe_signs:entity/signs/label", "edge": "create_pipe_signs:entity/signs/label"},
           "elements": [peg(3), peg(11)]}, open(A + "models/block/pipe_label.json", "w"))
rot = {"north": 0, "east": 90, "south": 180, "west": 270}
variants = {}
for f, y in rot.items():
    for w in ("true", "false"):
        v = {"model": "create_pipe_signs:block/pipe_label"}
        if y: v["y"] = y
        variants[f"facing={f},waterlogged={w}"] = v
json.dump({"variants": variants}, open(A + "blockstates/pipe_label.json", "w"), indent=1)
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "create_pipe_signs:item/pipe_label"}}, open(A + "models/item/pipe_label.json", "w"))
json.dump({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "create_pipe_signs:pipe_label"}],
           "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, open(D + "loot_table/blocks/pipe_label.json", "w"), indent=1)
json.dump({"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:paper"}] + [{"item": "minecraft:iron_nugget"}] * 3,
           "result": {"id": "create_pipe_signs:pipe_label", "count": 2}}, open(D + "recipe/pipe_label.json", "w"), indent=1)

en = {"block.create_pipe_signs.pipe_sign": "Pipe Arrow Sign", "item.create_pipe_signs.pipe_sign": "Pipe Arrow Sign",
      "block.create_pipe_signs.pipe_label": "Pipe Label", "item.create_pipe_signs.pipe_label": "Pipe Label"}
de = {"block.create_pipe_signs.pipe_sign": "Rohr-Pfeilschild", "item.create_pipe_signs.pipe_sign": "Rohr-Pfeilschild",
      "block.create_pipe_signs.pipe_label": "Rohrbeschriftung", "item.create_pipe_signs.pipe_label": "Rohrbeschriftung"}
json.dump(en, open(A + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
json.dump(de, open(A + "lang/de_de.json", "w"), indent=1, ensure_ascii=False)
