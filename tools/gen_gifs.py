"""Animated crafting-recipe GIFs, drawn on the vanilla crafting table GUI. Run from the project root: py tools/gen_gifs.py
Needs Pillow and the Minecraft 1.21.1 client jar (path below)."""
import io, os, zipfile
from PIL import Image, ImageDraw, ImageFont

CLIENT = os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar")
ITEMS = "src/main/resources/assets/create_pipe_signs/textures/item/"
OUT = "docs/gifs/"
SCALE = 6
jar = zipfile.ZipFile(CLIENT)

def vanilla(path):
    return Image.open(io.BytesIO(jar.read("assets/minecraft/textures/" + path))).convert("RGBA")

gui = vanilla("gui/container/crafting_table.png").crop((0, 0, 176, 166))
CROP = (26, 14, 156, 72)        # crafting grid, arrow and result slot
base = gui.crop(CROP)
font = ImageFont.load_default(size=8 * SCALE // 2)

def item(name):
    if name.startswith("create_pipe_signs:"):
        return Image.open(ITEMS + name.split(":")[1] + ".png").convert("RGBA")
    return vanilla("item/" + name + ".png")

def slot_xy(col, row):          # top-left of the 16x16 item inside crafting grid slot
    return 30 + 18 * col - CROP[0] + 1, 17 + 18 * row - CROP[1] + 1

RESULT = (124 - CROP[0] + 1, 35 - CROP[1] + 1)

def frame(grid, result=None, count=1, hint=None):
    img = base.copy()
    for (col, row), name in grid.items():
        img.alpha_composite(item(name), slot_xy(col, row))
    if result:
        img.alpha_composite(item(result), RESULT)
    img = img.resize((img.width * SCALE, img.height * SCALE), Image.NEAREST)
    d = ImageDraw.Draw(img)
    if result and count > 1:    # stack count, like the game draws it
        x, y = (RESULT[0] + 16) * SCALE, (RESULT[1] + 16) * SCALE
        d.text((x + 3, y + 3), str(count), font=font, fill=(63, 63, 63, 255), anchor="rd")
        d.text((x, y), str(count), font=font, fill=(255, 255, 255, 255), anchor="rd")
    return img.convert("P", palette=Image.ADAPTIVE)

def save(name, frames, durations):
    frames[0].save(OUT + name, save_all=True, append_images=frames[1:], duration=durations, loop=0, disposal=2)
    print(name, len(frames), "frames")

# 1) paper + 3 iron nuggets -> 2 pipe labels (shapeless: the ingredients wander over the grid)
layouts = [
    {(0, 0): "paper", (1, 0): "iron_nugget", (2, 0): "iron_nugget", (0, 1): "iron_nugget"},
    {(1, 0): "paper", (2, 0): "iron_nugget", (0, 1): "iron_nugget", (1, 1): "iron_nugget"},
    {(1, 1): "paper", (0, 1): "iron_nugget", (2, 1): "iron_nugget", (1, 2): "iron_nugget"},
    {(0, 2): "paper", (1, 2): "iron_nugget", (2, 2): "iron_nugget", (1, 1): "iron_nugget"},
]
fr, du = [], []
for g in layouts:
    fr.append(frame(g, "create_pipe_signs:pipe_label", 2)); du.append(900)
save("recipe_pipe_label.gif", fr, du)

# 2) paper + iron nugget -> 4 arrow signs
layouts = [{(0, 0): "paper", (1, 0): "iron_nugget"}, {(1, 1): "paper", (2, 1): "iron_nugget"},
           {(0, 1): "paper", (1, 2): "iron_nugget"}, {(1, 0): "paper", (1, 1): "iron_nugget"}]
fr, du = [], []
for g in layouts:
    fr.append(frame(g, "create_pipe_signs:pipe_sign", 4)); du.append(900)
save("recipe_pipe_sign.gif", fr, du)

# 3) any label + dye -> label in that colour (cycles through all 15 dyes)
DYES = ["orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
fr, du = [], []
for i, c in enumerate(DYES):
    src = "create_pipe_signs:" + ("pipe_label" if i % 2 == 0 else DYES[i - 1] + "_pipe_label")
    layout = {(0, 0): src, (1, 0): c + "_dye"} if i % 3 == 0 else {(1, 1): src, (2, 1): c + "_dye"} if i % 3 == 1 else {(0, 1): src, (0, 2): c + "_dye"}
    fr.append(frame(layout, "create_pipe_signs:" + c + "_pipe_label")); du.append(700)
save("recipe_dye_label.gif", fr, du)
