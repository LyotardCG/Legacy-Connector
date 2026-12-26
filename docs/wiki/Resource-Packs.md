# Resource packs for legacy mods

Back to [Home](Home.md); see also [Rendering](Rendering.md). Written from the code; no pack was tried in a game for this page.

**Short answer:** use the mod's own namespace, in lower case, and the texture paths of the mod's jar. The layer does not put mods into a
namespace of its own. A 1.7.10 or 1.12.2 pack that only replaces textures of a mod usually needs a new `pack.mcmeta` and lower-case file names,
nothing else.

## Names

| What | Rule | Example |
|---|---|---|
| Namespace | The folder under `assets/` in the mod's jar, lower case; any other character than `a-z 0-9 _ -` becomes `_` | `assets/IC2/` is `assets/ic2/`, `assets/tconstruct/` stays |
| File names | The jar's path, lower case; characters modern names do not allow become `_` | `textures/blocks/CopperOre.png` is `textures/blocks/copperore.png` |
| Texture folders of mods | Unchanged: **`textures/blocks/` and `textures/items/`** (not `block/` and `item/`); both are on the block atlas | `assets/tconstruct/textures/blocks/block_ardite.png` |
| Textures of the game | The 1.21.1 names and folders, also for what a legacy mod draws with them | `assets/minecraft/textures/block/stone.png` |
| `pack.mcmeta` | `pack_format` 34 (Minecraft 1.21.1) | |
| Language files | `lang/en_us.json` in the 1.13+ format; a `.lang` file in a pack is not read | |

The namespace is the one of the mod's **assets**. It is nearly always the mod id, but a mod may use another one; the jar decides.

## Order

The pack `Legacy Connector: legacy mod content` in the resource pack screen holds the files the layer generates. It cannot be switched off, and it
always lies above the resources of the mods; among your own packs it can be moved: your pack has to be **above** it for everything in the list below. A pack you select is put on top by the game. The textures a mod ships are
in its jar, below every pack.

The generated pack holds, among others:

- the blockstates and most block and item models (next section);
- textures the layer changed: old copies of vanilla art redrawn in the modern style (`textures.style`, see [Configuration](Configuration.md)), and
  textures cut from the sheets of 1.4.7 and older mods.

## Models and blockstates

These differ from the old layout, so an old pack's files do not carry over as they are.

- A legacy block has one property, `meta`, from 0 to 15: the old metadata. A blockstate file in a pack therefore has the variants `meta=0` to
  `meta=15`, in the modern format:

  ```json
  { "variants": { "meta=0": { "model": "examplemod:block/machine" }, "meta=1": { "model": "examplemod:block/machine_on" } } }
  ```

  1.12.2 names such as `facing=north,active=true`, and Forge's `forge_marker` format, are translated when they come from the mod's jar, not when they
  come from a pack. In a pack such a file is left out (the log says so for a multipart file) and the block keeps the translated one.
- **1.7.10 and older:** mods had no block model files. The layer writes one model per metadata value, `models/block/<block>_m<meta>.json` (a value
  that looks the same uses the earlier one's model), and the blockstate for them. Replace the texture where that is enough; to replace a model, put the
  blockstate and your own models into the pack.
- **1.8 to 1.12.2:** a model file of the jar that the translated blockstate still names can be replaced under its own path. Models the layer had to
  build (Forge variants with their own textures, OBJ models, item variants) have generated names; replace the blockstate with your own instead.
- Items: `models/item/<item>.json`. An item whose damage value chose between different items is one item per value: `<item>`, `<item>_1`, `<item>_2`, ...,
  or a readable name instead of the number. F3+H shows the id in the tooltip.
- What a mod draws in code (tile entity renderers, special item renderers) has no model file. Its textures can be replaced under the jar's path.

## The `resources` folder

Folders in `<game folder>/resources/<namespace>/...` are read as a pack too, the way Forge packs of that time did it. There capital letters are
accepted, `.lang` files are converted, and a 1.12.2 blockstate is translated if the mod's jar has none for that block. It needs no `pack.mcmeta`. For
old files this is the easier place, for a pack to share use a normal resource pack.

## Newer legacy versions

Mods from 1.13.2 to 1.20.1 are changed in place and keep their namespace, their folders (`textures/block/`, `textures/item/`) and the
properties of their own blockstates. `pack_format` is 34 for these too.

Reloading resources (F3+T, or leaving the resource pack screen) also reads again what the layer remembered from the packs: textures that 1.7.10
mods serve from their own packs (so a resource pack can replace them), the texture names of vanilla blocks and items, and post shaders that failed.
