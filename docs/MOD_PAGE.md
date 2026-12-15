# Texts for the CurseForge and Modrinth pages

Name: **Create: Pipe Signs**

Summary (CurseForge, max 250 characters; Modrinth, max 256):
> Mark your Create pipes: coloured arrow signs for the flow direction and text labels in 16 colours that wrap around the pipe. NeoForge 1.21.1.

## Description (Markdown, works on Modrinth; paste as formatted text on CurseForge)

Big Create factories get hard to read. **Create: Pipe Signs** lets you mark fluid pipes like in a real plant: which way a fluid flows, and what is inside.

![Pipe arrow signs and labels on Create pipes](GALLERY_PROTOTYPE)

### Pipe Arrow Sign
A thin plate that wraps around a straight pipe and points along it.
- 16 dye colours – right-click with a dye
- place it on any side of the pipe; the arrow points the way you were looking, flip it with a wrench
- one sign per pipe
- **hazard symbols:** right-click a placed sign with another arrow sign to switch the picture – radioactive, biohazard, corrosive, toxic, flammable, explosive, warning (sneak goes back)

![Hazard symbols](GALLERY_SYMBOLS)

### Pipe Label
A sign with text that wraps around a straight pipe, on any side – top, bottom, left or right.
- several lines of text, dyed or glowing text, the normal editing screen
- 16 board colours – sneak + right-click with a dye (without sneaking, the text is dyed as usual)
- on vertical pipes the board stands upright and the text runs along the pipe
- an arrow sign and a label on the same pipe form one unit: the arrow sits on the label's ring

### Crafting
Paper and iron nuggets make the signs; any label plus a dye changes its colour.

![Crafting Pipe Labels](GALLERY_RECIPE_LABEL)
![Crafting Pipe Arrow Signs](GALLERY_RECIPE_SIGN)
![Colouring Pipe Labels with dyes](GALLERY_RECIPE_DYE)

| Result | Recipe |
|---|---|
| 2 × Pipe Label | 1 paper + 3 iron nuggets |
| Pipe Label in a colour | any Pipe Label + 1 dye |
| 4 × Pipe Arrow Sign | 1 paper + 1 iron nugget |

Everything is in its own creative tab, **Create: Pipe Signs**.

### Requirements
- Minecraft 1.21.1, NeoForge 21.1.x
- Create 6.0.10

### Notes
Early release. Works on Create's normal and glass fluid pipes. Create is not available for Minecraft 26.x, so there is no newer version yet.

Hazard symbols: public-domain pictograms from Wikimedia Commons (credits in the source repository, docs/CREDITS.md).

Modpacks: allowed. Licence: MIT. Source: https://github.com/pasukistudio/create_pipe_signs

## Settings for the page

| | |
|---|---|
| Category (CurseForge) | Mods → Create → Addons; Decoration (if available) |
| Categories (Modrinth) | decoration, utility |
| Game version | 1.21.1 |
| Loader | NeoForge |
| Environment | client and server (both required) |
| Dependency | Create (required) |
| Licence | MIT |
| Release type | beta |
| Icon | docs/icon.png |
| Gallery | docs/prototype.png, docs/symbols.png, docs/gifs/recipe_*.gif |
