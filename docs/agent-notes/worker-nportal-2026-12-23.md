# Worker nportal, 2026-12-23: portals of the 1.16.5 portal gun

Report: "the portals from the portal gun don't seem to spawn when shot at a lunar surface". Read by code only, nothing here has run in a game.

- The way from the click to the entity reads sound: mouse event, ray (`CollisionContextOfNullMixin` takes the null entity), packet, tags (`minecraft:grass` in
  `portal_nonblocking` is converted), placement, spawn data, the client's portal map.
- What was wrong is the drawing. The mod binds its own GL program, points the program's own attributes (`position`, `uv`) at a kept `VertexBuffer` and calls
  `draw(matrix, mode)`. `Vertex1165.draw` drew the buffer with the game's current shader, which replaced the program: no stencil mask, no rim. Now
  `RawPrograms1165.drawKept` draws with the bound program when it reads only its own attributes; a program written for `gl_Vertex` draws through its
  translated twin, as `BufferUploader` draws did.
- With it: `TextureManager.bind` binds in GL too (it only set the shader texture slot, which a mod's own program does not sample); a uniform whose name GLSL 1.50
  took (`uniform sampler2D texture`) is found in the translated program; GL's alpha test runs after a mod's own fragment shader when the mod switched it on
  itself (the oval of the mask), GREATER and GEQUAL only.
- Not done: the view through a portal. The mod calls 1.16's `LevelRenderer.renderLevel(PoseStack, float, long, boolean, Camera, GameRenderer, LightTexture,
  Matrix4f)` a second time inside the frame; there is no row, the call does nothing, and an open portal shows the fog colour inside its rim. It needs a nested
  `renderLevel` with the camera's matrix, frustum and section list saved around it, and a client to try it in.
- New scenario verb `button <0|1|2> [ticks]`: a mouse button through the game's mouse handler. `attack` and `use` never reach a gun that listens to the input
  event, and the hidden client's mouse is not grabbed, so such a gun would only grab it.

## Client checks owed

- `portalmod1165-portals`: both portals on server and client with place and facing, blue and orange on the screen, a blackplate wall refuses, walk through
  the wall, fall through the floor.
- `portalmod1165-light` again (terrain and GUI after the `TextureManager.bind` change), and a scenario of another 1.16.5 mod with its own GL programs.
