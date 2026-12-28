---
name: pixel-art
description: How to draw and animate pixel art for Project-Explore - shading, ice and rock, terrain tile styles, shrinking a large drawing, sub-pixel movement, and the scripts that turn pictures into sprites and preview them in planet colors. Use this whenever you draw, clean up, shrink or animate any picture for the game.
---

# Pixel art for Project-Explore

The palette and the owner's rules in `docs/ART_TODO.md` come before anything here. World art has only nine colors, and the game swaps them per planet, so think in **dark, middle and light** more than in particular hues. Creatures and items use `entity.pal` instead, and creatures share seven of its colors with the world, which are swapped too.

Check how a tile or creature reads in other planets' colors, without putting it in the game:

```bash
python3 -I .agents/skills/pixel-art/scripts/preview.py sprite.png planets.png
```

Add `--repeat 3` for a tile, or `--background` for a background. The scripts need Pillow. If `python3 -I` can't find it, it was installed with `pip install --user`: leave out `-I`, from the top of the repository.

## Draw it big, then shrink it

This is for new shapes. To add to a tile or picture that already exists, such as frost on ground, place the pixels by hand: a shrunk layer comes out as a smooth band that looks like paint.

Small sprites turn muddy when the design is worked out pixel by pixel. Settle the shape first at a large size (8 or 16 times the sprite), in flat palette colors, then shrink:

```bash
python3 -I .agents/skills/pixel-art/scripts/shrink.py large.png out.png --size 16x16 --pal android/assets/palette/environment.pal
```

Each square is clear if more than half of it is, and otherwise takes the color that fills most of the rest. Fine detail vanishes, and that is fine: the eye reads how the colors sit next to each other, not single pixels. Then enlarge the result and fix only what no longer reads.

Thin lines break up when shrunk. Draw the large picture without its outline and add the one-pixel outline to the small result, or check every side of it.

Both scripts leave out the two midasium golds, so that a tan or soft red can't turn into gold by accident. Give `--gold` when the picture shows midasium.

A picture already drawn as pixel art (most Gemini pictures) goes through `from_picture.py` instead. Check the size it prints, because a simple shape also fits a coarser grid. `--columns` sets it by hand, and is needed when each drawn pixel is less than 4 wide. Anything close to the magenta background becomes clear, so keep bright pinks and purples out of the picture.

## Too small for the detail

Don't try to draw everything. Suggest it with light and dark in the right places: three fingers can stand for five, and two light pixels beside a dark one can stand for an eye and brow. Separate parts that touch by value, not by another outline. Big, simple shapes come first.

## Shading, in order

One light, from the upper left.

1. Outline the shape in a dark shade of its own color, not black, as the current creatures do. Then fill it with the middle color. Ground tiles have no outline, so skip this and step 6 for them.
2. Shade whole faces: tops light, sides facing away dark. Flat planes read better than a smooth fade.
3. Add a second, smaller step of shading inside the shadows, to break them into facets.
4. Highlight the edges that catch the light.
5. A few single bright pixels on the sharpest points, only for shiny things.
6. Soften the outline on the lit side with a lighter shade of the surface. Keep it dark where the piece meets a background.
7. If the palette allows, lean shadows toward blue and lights toward warm or white.

## Ice

On terrain, the brightness rule in `docs/ART_TODO.md` wins: the brightest colors are for doors, items, dangers and signs. Keep the lightest teal to rims and a few glints.

Big smooth planes on top, sharp vertical facets below, a cap of the lightest color where snow or light collects, and a short crack or two. Ice also glows from within: a brighter strip low on the shadow side.

- **Creatures and items** (`entity.pal`) have white, pale teal (193 217 217), teals and a bright blue (0 119 255), enough for every step above. On a creature, 140 197 197 and the two greys shift with the planet, while the others stay icy. Use only colors that stay if it should always look like ice.
- **World tiles** use `environment.pal`, which has no white or bright blue. Use 140 197 197, 121 130 134, 84 91 95 and black, let the lightest teal be both highlight and glow, and get the "ice" from hard facet edges.

## Rock

Make kinds of rock differ in shape and texture, not only color.

| Kind | Shape | Surface |
|---|---|---|
| Granite | Rounded block | Even speckles |
| Basalt | Chunky, angular | Broad facets, few pits |
| Obsidian | Sharp, curved breaks | Very dark, with hard bright streaks |
| Limestone | Soft lump | Gentle steps, a few hollows |
| Bauxite, breccia | Lumpy cluster | Pebbles of a second color, each shaded |
| Marble | Smooth boulder | Pale, faint veins |
| Gneiss | Ridged | Wavy stripes |
| Slate | Flat slab | Thin layers, long edges |

## Terrain tile styles

Side-view games draw solid ground in a few recognized ways:

- **Modular blocks:** every tile is its own block, lit along the top.
- **Surface layer:** a lighter skin follows the open edge, over a darker inside.
- **Flat facade:** one even texture with a lit rim.
- **Jutting floor:** walkable tops stick out as a ledge.
- **Deep shadows** or **silhouette:** the inside fades to black, leaving a textured or thin bright edge.
- **Perspective:** floors and side walls show a second face, drawn truly or faked with slanted lines.
- **Open space** or **thin walls:** columns, stumps, planks and beams, with background showing through.

Match the tiles already in `Environment.png`. Most ground there is a continuous texture that runs across tiles, with no lit edge. A few pieces, such as the station panels and the `#` blocks, are self-contained. Changing the style is the owner's call: offer a mockup of one room first.

## Tiles that repeat

- Check every tile in a long row and a 3 by 3 block, not only alone.
- Let the pattern run across the edges, so the left edge continues into the right and the top into the bottom.
- One standout blob or bright pixel shows the 16-pixel repeat. Spread details unevenly and keep them alike in weight, or draw two or three variants.
- A cap such as frost, moss or snow belongs only on tiles with open air above. On buried tiles it makes stripes.
- The game turns tiles `5`, `6`, `8`, `9`, `^` and `%` to sit on the nearest solid tile: floor, ceiling or either wall. Draw them standing on a floor. Light from the upper left, frost caps and icicles on them will end up sideways or upside down, so shade them evenly.
- Think how a patch ends. A cap that stops square looks like a slab: thin it toward the sides, or draw left and right end tiles.
- A new variant, end tile or placing rule needs code, which is the builder's job. Say so in the report.

## Sub-pixel movement

To move something less than a pixel, change colors and leave the outline mostly alone. This suits breathing, idling, wobbles and slow drifting.

- Slide highlights and inner lines by a pixel a frame before the silhouette moves, or after it.
- At an edge that is "between" two pixels, use a color between the two.
- Move one part first and let the rest follow, but keep it brief or the object looks bent.
- Don't invent in-between colors: use steps the palette already has.
- When a large drawing is being shrunk, `--dx` and `--dy` slide it by a fraction of a sprite pixel and give a new set of pixel colors. Draw each frame from the large picture this way, and check for flicker.

In an approved picture, the first frame stays untouched, and parts are not redrawn or redesigned unless the owner asks.

## Sources

Worked out from tutorials the owner shared: rock types by SLYNYRD, pixel ice by Rappenem, a side-view tile style chart, and a video by Cartoon Cyborg on shrinking and sub-pixel animation. Their pictures are not in this repository.
