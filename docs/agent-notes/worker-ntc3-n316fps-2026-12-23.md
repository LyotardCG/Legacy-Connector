# Legacy drawing: what a batch costs (#316), 2026-12-23

Branch `b21-nfps`. Read: the immediate-mode path both shims share (`RenderContext`, `LegacyVertices`, `LegacyGlState`, `GL11`, the 1.12.2 uploader).
Nothing here ran in a game, and no gain was measured: the changes below are small, and the counter is there to find out where the 3 ms are.

## Changed (same draws, same order, same state)

- 1.12.2 `WorldVertexBufferUploader`: a draw outside a display list uses the vertex arrays of the draw before again (one `double[11]` per vertex was made
  and dropped). The 1.7.10 `Tessellator` did that already.
- `glTexParameter*`: the value in force was read back from GL on every call, only to decide whether the waiting batch has to be drawn first. With nothing
  waiting (`RenderContext.mcc$nothingBatched`: no screen, the game's own `BufferSource`, no builder started) the query is skipped.
- A GL state change with nothing waiting no longer goes through all the fixed sheets.

## The counter

`-Dlegacyconnector.memoryLog=true` (also on in the screenshot test): every 10 s one line from `LegacyConnector/Render`, `Batches per frame over N frames: ...`.
Per reason: batches, calls, calls that drew nothing, `same value` (the call set what GL had already and still drew the batch), `same type` (the flush before drew
the same render type with nothing in between: at most that many batches could be merged). GL queries of the stencil state and of texture parameters are counted too.
For #316: stand still at the rune doors, then at the beam origin, then under the sky, two lines each. `same type` is only known where the buffer source keeps
the game's fields; with a batching mod's own source read the batch counts only.

## Left alone, and why

- Not drawing the batch before a state change that sets the value already in force. It looks free, but the waiting batch would then be drawn later: under lights,
  fog, texture contents or restored state changed in between, and merged with the next draw of its type, where the blended types are sorted by distance
  (`sortOnUpload`), so coplanar blended layers could swap. Needs `same value` numbers first, and then a rule limited to unsorted types.
- An unchanged projection still draws the batch, for the same reason.
- `Uniform.upload` of the game uploads every uniform of a program for every batch, changed or not (its `dirty` test has an empty body); the fixed-function
  programs add about 15 of their own, the multi-texture one about 30. Skipping unchanged ones needs the certainty that our program was the bound one at every earlier upload; code that calls
  `glUseProgram` past the game's cache breaks that. The most promising next step if the batch counts are as high as reported.
- The stencil state read before the first stencil change of a renderer: 16 GL queries (`LegacyGlState.save`). The game's cache holds only part of it, and no enable bit.

## Measuring it (branch `b21-nfps2`)

- `legacyconnector.render.uniformCache` (off by default, class `UniformCache`): the fixed-function programs send only changed uniforms. A value counts as known only
  when the game's own path really called `glUseProgram` for the program inside the same `apply()`, and the program was unbound (`clear()`) after the last one; a program
  left bound, a raw program bound by a mod or a uniform call from elsewhere makes everything be sent again. Not seen: a raw `glUniform` made inside the draw call, and `glProgramUniform`.
- Scenario `betweenlands316-batches` (doors, Beam Origin, sky with the rift), `betweenlands316-batches-perf` (the same with Sodium and ImmediatelyFast): a `VIEW` line per
  view with all uniforms sent and with the changed ones only, and `PICTURE same|differs` (all of them judged by the last step) from `StillFrames`: one moment drawn off, on, off, on, off without a tick in between.
  The Betweenlands is not on Modrinth, so neither has a pin or runs on GitHub: `SEARCH_EXTRA=<test jars>`, `NOPERF=1` for the first.
- `batches1122-galacticraft` (group `new`) is the same measurement with a mod the runners can fetch.
- To decide: `uniforms: N sent` of `-all` against `-changed` says how many calls go away; `PICTURE differs` rules the cache out as it is. Milliseconds need a real GPU.

## Decision: the uniform cache stays off

Run on nightly code (`batches1122-galacticraft`, Mesa, NOPERF): 48 of 204 uniforms left out per frame at the blocks, 64 of 222 with the overlay, pictures the same.

- Ruled out by the code now: a program the game only believes bound, a program left bound, uniform calls through `GlStateManager` (inside `apply()` too), programs deleted
  or linked (reload, a reused id), a uniform whose location changed, raw programs of 1.16 mods.
- Not ruled out: a native mod's own LWJGL calls. A raw `glUniform` between `apply()` and `clear()` and `glProgramUniform` pass neither the game nor the layer. The game
  overwrites such a value with the next batch; the cache would keep it until the value changes. No jar in `run-perfmods` names `glProgramUniform`; Iris, Sodium,
  Colorwheel and Iris Veil Compat call `glUniform` raw (found by name in the classes; not read whether any does so while a program of ours is bound).
- With the switch on the programs are a subclass of `ShaderInstance`. Iris looks at a shader's class (`MixinShaderInstance`, `getClass()`) to decide whether to skip it; not tested.
- The gain is small at these views: 48 to 64 `glUniform` calls of a frame. The doors, the Beam Origin and the rift were not measured.
