# Create: Pipe Signs

![Pipe arrow signs and labels](docs/prototype.png)

![Hazard symbols](docs/symbols.png)

A [Create](https://modrinth.com/mod/create) add-on for marking fluid pipes: **coloured arrow signs** that show which way a fluid flows, and **text labels** in 16 colours that say what is in the pipe.

## Features

- **Pipe Arrow Sign** – a thin plate that wraps around a straight pipe and points along it. Dye it in any of the 16 colours. It goes on the side you click and points the way you were looking; a wrench flips it.
- **Pipe Label** – a vanilla-style sign (several lines, dyed or glowing text, the usual editing screen) that wraps around a straight pipe on any side: top, bottom, left or right. On vertical pipes the board stands upright and the text runs along the pipe.
- **Hazard symbols:** the arrow plate can show radioactive, biohazard, corrosive, toxic, flammable, explosive, warning or high-voltage instead of the arrow.
- An arrow sign and a label on the same pipe form one unit (the arrow sits on the label's ring); they cannot share a side.
- Own creative tab, works on Create's normal and glass fluid pipes, English and German translations.

## How to use

| Action | How |
|---|---|
| Place an arrow sign | Right-click a straight pipe with the sign. It goes on the side you click, pointing the way you look. |
| Colour an arrow sign | Right-click it with a dye. |
| Flip an arrow | Right-click it with a wrench. |
| Switch the picture | Right-click a placed sign with another arrow sign (sneak: backwards). |
| Place a label | Right-click the side, top or bottom of a straight pipe with the label, then type your text. |
| Colour the label's board | Sneak and right-click it with a dye. |
| Colour the label's text | Right-click it with a dye (vanilla behaviour). |

A label needs a straight pipe behind it and does not go on the pipe's ends. If the pipe is removed the label drops.

## Crafting

![Pipe Label](docs/gifs/recipe_pipe_label.gif) ![Pipe Arrow Sign](docs/gifs/recipe_pipe_sign.gif) ![Dye a label](docs/gifs/recipe_dye_label.gif)

| Result | Recipe |
|---|---|
| 2 × Pipe Label | 1 paper + 3 iron nuggets (shapeless) |
| Pipe Label in a colour | any Pipe Label + 1 dye (shapeless) |
| 4 × Pipe Arrow Sign | 1 paper + 1 iron nugget (shapeless) |

## Compatibility

- Minecraft **1.21.1**
- NeoForge **21.1.x**
- Create **6.0.10** (`[6.0.10,6.1.0)`)

Create does not exist for Minecraft 26.x, so this add-on is NeoForge 1.21.1 only for now.

## Building

```bash
./gradlew build
```

The jar appears in `build/libs`. Needs JDK 21.

### Development helpers

`LogicTest` (automated check of placing, recolouring, breaking and recipes) and `SelfTest` (a demo scene with a screenshot) are only loaded when started with `-Dpipesigns.logictest=true` / `-Dpipesigns.selftest=true`. The dev run configurations in `build.gradle` set these; the release jar does not contain them. `tools/` holds the scripts that generate textures, models and blockstates.

## Modpacks

You may include Create: Pipe Signs in modpacks.

## License

MIT, see [LICENSE](LICENSE).
