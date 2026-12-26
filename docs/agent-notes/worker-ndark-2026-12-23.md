# Dark items in the inventory (branch ndark, 2026-12-23)

Most of it was cured on 2026-12-22 (f21c14c4cb, `SlotLight`; not seen in a client then). This round went through every way an old item reaches a slot and compared the
brightness. The old numbers: `RenderHelper` read in the bytecode of the b1.7.3 and 1.7.10 clients (1.2.5, 1.4.7 and 1.12.2 only searched for its constants: all there), Beta's
120 degrees and block matrix read in its bytecode too; the slot matrices of 1.7.10 and 1.12.2 as this layer has them (no Forge source here); ours from `minecraft_mix_light` (`min(1, 0.4 + 0.6 * dots)`) over the normal the layer emits. A block's sides at the usual slot angle, "front" is a surface facing the viewer.

| Way of drawing (slot) | Old game top/left/right | Before this branch | Now | Over 3 % before |
| --- | --- | --- | --- | --- |
| Block from a baked or JSON model, usual angle (1.6.4 to 1.14.4) | 1.00 / 0.64 / 0.435 | 1.00 / 0.65 / 0.40 | as old | yes, right side -8 % |
| The same at another angle | by angle | as old | as old | no |
| Beta block from a model | 1.00 / 0.74 / 0.85 | 1.00 / 0.65 / 0.40 | as old | yes, -12 % and -53 % |
| Beta `RenderInvBlock` | 1.00 / 0.74 / 0.85 | 1.00 / 0.64 / 0.435 | as old | yes, -14 % and -49 % |
| Block handler or `IItemRenderer` block, a normal per face | 1.00 / 0.64 / 0.435 | as old | as old | no |
| The same, one normal for the whole draw (straight up) | 1.00 / 1.00 / 1.00 | 1.00 / 0.64 / 0.435 | as old | yes, -36 % and -56 % |
| The same, no normal | GL's last normal: not defined | 0.84 | 0.84 | cannot be said |
| `IItemRenderer`, block handler, TEISR that sets the world's brightness | no effect (lightmap off) | times the lightmap | as old | yes, down to black |
| Flat `IItemRenderer`, icons by stack, TESR with lighting off | 1.00 | 1.00 | 1.00 | no |
| Flat icon, `item/generated` | 1.00 | 1.00 | 1.00 | no |
| Flat icon whose parent is `builtin/generated` itself (1.8.9 to 1.14.4) | 1.00 | 0.84 (0.51 before 12-22) | 1.00 | yes, -16 % |
| Flat icon turned by its display transform | 1.00 | by angle, below 1 | 1.00 | yes |
| Cube whose parent is a flat model | front 0.84 | front 1.00 | as old | yes, +19 % |
| Built-in 1.12.2 model that is not gui3d | 1.00 | lit | 1.00 | yes |
| Item or block a legacy renderer has the game draw inside a slot (`RenderItem.renderItem`, `renderModel`, `renderBlockBrightness`) | front 0.84, or 1.00 unlit | front 0.51 | as old | yes, -39 % and more |
| Chest block without a renderer (type 22) | 1.00 / 0.64 / 0.435 | 1.00 / 0.65 / 0.40 | as old | yes, -8 % |
| 1.13.2 and 1.14.4 TEISR with its own buffers | old lights | today's lights over normals not yet turned by the matrix | old lights | yes |
| 1.15.2 to 1.20.1 | today's lights | the same | the same | no |
| Lit geometry and model boxes in a mod's own screen after RenderHelper | front 0.84 | front 0.51 | as old | yes, -39 % |

Hand, ground, frame: the world's two lights are the same in every version, so only two things differed there: one normal for a whole draw, and quads the game draws for a renderer
that switched lighting off. Both are cured by the same code.

Looked at and not a cause: glColor left over (each item starts with white or the stack's colour), vertex colours times the face's shade twice (by reading our
item paths; what Forge's FaceBakery stored was not looked up), ambient occlusion (the item path has none), `shade: false` (ignored for items then and now), scaled or mirrored matrices
(normals are turned by the pose's normal matrix and normalised; GL only rescaled, so a mod's uneven `glScale` could differ, not measured).

The rule "a draw with one normal is lit per face" came from RedPower (e926f9239a) at a time when the Tessellator lost the normals set between vertices. That was cured five days later
(5d4c4e5adc), so the rule is gone. RedPower itself was not looked at again: no client jar here.

A slot icon drawn on a block in the world (Cache, barrels) is told from a slot by the perspective projection and keeps the world's lights.

Left: a mod's screen that never touches GL lighting is still drawn as if it were on (the old screens began with it off, from memory).

```checks
verify-client.sh slotlight1710 slotlight1122        # "LIGHT ... bad 0"; look at the -renderers pictures
verify-client.sh itemculling1710 itemculling1710-botania thermal1122-items tf2-1122-item-poses pistonitems669
verify-client.sh tconstruct1122-toolforge-gui botania470-lexica fisk1710-suits       # lit models in screens
a Beta scenario with blocks in the inventory, a 1.14.4 one with an item renderer (Botania 1.14.4)
unit tests SlotLightTest, SlotBrightnessTest (passed in a standalone runner)
```
