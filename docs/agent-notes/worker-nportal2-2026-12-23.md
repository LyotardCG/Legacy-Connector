# Worker nportal2, 2026-12-23: the view through an open portal

Written from code (host, Sodium 0.8.15, Iris 1.8.14 decompiled); nothing here has run in a game client.

- `client/NestedLevelRender`: a mod's own `LevelRenderer.renderLevel(PoseStack, F, J, Z, Camera, GameRenderer, LightTexture, Matrix4f)` inside the frame. One
  row in `forward/1.20.1/mc-calls.tsv` serves 1.15.2 to 1.20.1 (every older stage passes that table). 1.13.2 and 1.14.4 had no such method; their
  `GameRenderer.renderLevel(float, long)` got a row in `forward/1.14.4`.
- Why a near plane: PortalMod's camera stands behind the wall of the other portal and cuts the wall away with `glClipPlane`. The plane is in eye space, which is
  the same for both sides of the portal, so it can go into the projection (Lengyel). The mod's hooks inside the nested render get that projection; when they
  nest again with it, the mod's original one is used as the base.
- Iris without a pack: `renderLevel` sets its `pipeline` field to null at the end, and the frame's next section layer would have thrown.
- Sodium: one render list per region, so the frame's lists cannot be put aside; it searches three times per nested view level instead of once.
- Callers found in the local jars (about 3,900) and SecurityCraft 1.16.5/1.18.2/1.20.1 from Modrinth: PortalMod 1.16.5 and Goetic Legacy 1.20.1
  (`MirrorReflectionRenderer`) call the level renderer; SecurityCraft and JJBA Ripples of the Past 1.16.5 (`PolaroidHelper`) call `GameRenderer.renderLevel`
  after the frame, which already worked without Sodium by its rows; with Sodium the feed's lists were the player's (`NestedLevelRender.wholeFrame`).

## Limits

- Terrain farther from the player than the render distance is not there, as in 1.16.
- Entity Culling hides entities the player cannot see, also in a portal's view.
- Water and glass in the view keep the order sorted for the player.
- Shader packs: the views stay empty.

## Client checks owed

- `portalmod1165-view`, `portalmod1165-view-sodium` (Sodium, Iris without a pack, ImmediatelyFast), and `portalmod1165-portals` again.
- `securitycraft1122-frame` again (`SecondWorldView.adopt` no longer queues sections at the edge of the loaded chunks).
- SecurityCraft 1.16.5 or 1.20.1 frame with Sodium; Goetic Legacy's mirror; no scenario for either.

## Run next92

- `portalmod1165-view`, `-sodium`, "base ... 2736 12": the scenario's colour rule was wrong (red glass over the pale wall is about (145,116,117), the rule asked
  for red over 150 and 60 above green). Whether the glass is drawn is measured now, without and with it; not known before the next run.
- `portalmod1165-portals`, "orange false ... now 6 3": a defect of the nested view. Its near plane at the opening spreads the depth anew, the view counted as
  nearer than the opening, and the rim failed its depth test. `NestedLevelRender.farDepth` empties the depth of the view afterwards. Owed: that scenario again.

## Run next96

- `portalmod1165-view-sodium`, "open false ... nested 0 true": no nested view was ever finished. The mod hands `renderSectionLayer` a translucent layer of its own
  (`portal_translucent`); Iris throws "Illegal render type!" for it, and the first failure switches the views off. Without Iris it could not work either: the
  layer's buffers are filled from 1.16's builder state, which 1.21.1 lacks, and Sodium draws only the game's layers. The game's layer stands in now
  (`NestedLevelRender.layer`, `LevelRendererNestedLayerMixin`).
- `NestedLevelRender.probe()` and `stage()` name the stage that loses a view; both view scenarios ask three times.
