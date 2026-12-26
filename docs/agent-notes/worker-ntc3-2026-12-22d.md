# ntc3, fourth round: what the offline link check missed or invented (2026-12-22)

Branch `b21-ntc3`. Everything is compiled with javac, unit tests and offline link checks as named below. Nothing ran in a game or on a server.

## Ratings that will move with the next probe

- **Down, rightly:** a jar that names an `org.lwjgl` class neither the shim nor LWJGL 3 has was rated as linking. It counts as unresolved now (1.0 to 1.12.2 and Beta; not 1.13 and
  later). In the local jars (828 for 1.7.10, 1444 for 1.12.2 and 1.11.2) few are left: the SDL bindings in Angelica and Slipstream, `ContextAttribs` in Angelica and `SharedDrawable` in
  Modern Splash.
- **Up, rightly:** `CheckJar` scanned the jars of a set without the set's own class names, except for 1.12.2. The game has used them for every version since 37b0ef1fd3. With a real
  CodeChickenLib jar in the set, ForgeMultipart's signatures got the shim copy's types and every jar calling `TMultiPart.readDesc/writeDesc` was rated by a gap that does not exist.
  The full probe set was not run.
- **Real mismatch that stays:** ForgeMultipart 1.2.0.345 with CodeChickenLib 1.3.0 misses `CCRenderState.pullLightmap()` (that build calls it `pullLightMap`); 1.1.3.138 has it.
- **Own defects:** a constructor missing on a class of the jar itself is no gap of the layer. Mystcraft 0.11's `ItemLinking$GuiHandlerBookItem` calls a `GuiBook` constructor the same
  jar no longer has: one build, a leftover class.

## Not done, on purpose

- **LoTAS** (`new IntegratedServer(...)`): stays a visible gap. It starts its own server on the render thread, waits for it in a loop, then does the local login handshake itself
  (`NetworkManager.provideLocalClient`, `C00Handshake`), which the shim does not have. The constructor alone would make it "link" and then hang or crash.
- **1.12.2 `World.isMaterialInBB` with a liquid's height:** nothing to change. The height rule belongs to `isAABBInMaterial` (up to 1.11), and the shim has it there.
- **1.12.2 ARB/AMD debug callbacks:** were there already; only `ARBBufferObject` was missing.

## Limits

- `ForgeHooks.onPickBlock` (1.12.2): Ctrl does not copy a tile entity's data into the stack.
- `Display.getDrawable()`: the context stays with the render thread. A mod that moves it to a thread of its own gets an `LWJGLException`.
- Beta has no `Drawable` or `ARBBufferObject` of its own.

## Server checks owed

```checks
check: ntc3-lwjgl2-classes
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/ForgeMultipart-1.7.10-1.2.0.345-universal.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/CodeChickenLib-1.7.10-1.1.3.138-universal.jar
expect: mods_failed == 0
reject-log: (VerifyError|NoClassDefFoundError|NoSuchMethodError)
control-log: Loading \d+ legacy mod
```

In a client: a 1.7.10 or 1.12.2 mod with its own shaders and vertex arrays still draws. (The message of a1bc84bce0
says a delete of an emulated vertex array reached a real one: wrong. The names start at 0x50000000, so real GL ignored it; the entry leaked and `glIsVertexArray` said no.)
