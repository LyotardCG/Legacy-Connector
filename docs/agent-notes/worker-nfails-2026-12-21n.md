# nfails (2026-12-21): "fails" entries of 1.7.10 and 1.12.2

- Rate from the newest probe on branch `site-data`, not from master's `docs/data/mods.json`; corpus and client rows outrank newer probe rows and stay "fails" although the mod links today.
- A jar that bundles an old Mixin, Nashorn, JOML... in a probe set decided what those classes have for every other jar (`Hierarchy.isRuntimeLibrary` now lets the host's copy win). It produced false failures and also hid real ones.
- `addContainer(URI)` of Mixin 0.7 tweakers does nothing on purpose: the translated configs are registered through the mod file.
- Left: CompatLib 1.8.9 (a mod's own enum constant of a shim enum), SwanSong (`Vector3d.set(Vector4dc)`, `glVertexAttribPointer` with a ShortBuffer), JAXB (`JAXBContext`), LWJGL 2 debug callbacks (ARB/AMD) and GLSync on 1.12.2, the GTNH family rows of one old corpus run (needs a new corpus run).
- Nothing here was run in a game; the changes are linked and unit tested only.
