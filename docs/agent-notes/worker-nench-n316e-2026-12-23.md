# Worker nench, 2026-12-23: The Betweenlands, dungeon position and frame rate (#316, branch b21-n316e)

Read from the code, the mod's classes (3.9.6) and the reporter's evidence archive. Compiled with javac against partly older classes; `OwnRandomsTest` passes.
`RegionChunksTest` could not start in that setup. No Gradle, server or client run.

## A. Position

The Beam Origin stands at dungeon position + 12 in x and z; the dungeon position is a grid point (step 3, 0 to 30) of the populated chunk minus 16. That leaves one
chunk for each place seen:

| Beam Origin | worlds | populated chunk |
|---|---|---|
| 730, 254 | native, 4 of 4 | 44, 15 |
| 727, 250 | 7 of 9 | 44, 14 |
| 730, 248 | 1 | 44, 15 |
| 734, 257 | 1 | 45, 15 |

- **Cause 1, the order (not cured).** The mod builds in the first chunk of the clearing that is populated and finds the stored location in the others. Three places
  come from three chunks being first. The chunk steps run when a chunk's terrain is ready, and that depends on the worker threads.
  Waiting for neighbours needs a ticket for each of them (else a chunk that is never asked for holds the others for ever), chains of 3 chunks for a 2x2 pattern and
  8 for a 3x3 pattern, and does not run with C2ME's chunk system. It would not give the native place either: that depends on the player's way.
- **Cause 2, what a populator sees (cured).** 730, 248 and 730, 254 are the same chunk with other random numbers. In 1.12.2 dimensions "is this loaded" and block reads
  two or more chunks away gave the state another thread had reached. The mod asks both all the time and draws random numbers according to the answer. It is not
  proven that this alone made the difference in that world: the blocks of neighbours populated earlier count too.
- **Not a cause:** seeds (formulas are Forge's), a shared random (population holds the generator's write lock), location storage (asked under the same lock).

| Lane | far reads | "loaded" far away | random moved by a far read |
|---|---|---|---|
| 1.7.10, 1.7.2, 1.2.5 to 1.6.4 | not affected (`GenerationFarReads`); dimension columns are now exact, not one per 4x4 | not affected (answers by distance) | **fixed** |
| 1.12.2, 1.8.9 to 1.11.2 | **fixed** (all dimensions) | **fixed** (dimensions a mod generates) | **fixed** (the far terrain is new there) |
| Beta 1.7.3 | not affected (terrain from a second source) | not checked | not affected |
| 1.13.2 to 1.20.1, Fabric | not affected: they use the game's own features and seeds; the order is as open as in the game itself | same | same |

Left: `world.getChunk(x, z).getBlockState` two or more chunks away still reads the chunk as it is (1.12.2).

Existing worlds: nothing already generated changes. New chunks can get other decoration than before with the same seed, most in 1.12.2 dimensions; a structure
that first asks whether everything it covers is loaded can be refused there where it was built before (in 1.12's order the far chunk came later). 1.12.2 generators in the overworld that look far away now see rock, not air.

## B. Frame rate

The archive has no samples, only the shares of some groups, and they overlap. In ms per frame (share times mean, two runs each):

| Group | 672 looking | 695 looking | 672 removed | 695 removed |
|---|---|---|---|---|
| whole frame | 8.2 | 7.9 | 5.4 | 6.4 |
| chunk layers (`renderSectionLayer`) | 1.5 | 1.7 | 1.3 | 1.7 |
| block entities | 3.3 | 2.5 | 0.9 | 1.2 |
| `RenderBeamOrigin` (its mirror world included) | 2.2 | 1.4 | 0 | 0 |
| batches drawn before a GL state change | 0.7 | 0.8 | 0.4 | 0.6 |
| rune door layers | 0.5 | 0.6 | 0.5 | 0.7 |
| sky and rift, together | 1.2 | 1.2 | 1.2 | 1.2 |

Native: 1.6 ms for everything. The biggest single group is the game's own chunk drawing, which alone takes as long as the whole native frame; Sodium replaces it (not measured
here). A rune door draws 12 small batches with state changes between them, ten doors 120 uploads a frame. No single method can be named from these numbers, so nothing
was changed. Needed: the stacks themselves (a JFR recording or a collapsed-stack file of the render thread) for "looking" and "removed", once with Sodium.

## Checks owed

- Server: two or more fresh worlds with one seed and the same way to the clearing, `LC_POPULATE_AUDIT=1`: compare the lines `populate order` and the place. Expected: the
  place is one per first chunk of the clearing; the order may still differ.
- Suites with 1.12.2 generators (Tinkers' slime islands, a city or dungeon mod) and mob counts in The Betweenlands: far answers changed. Generation time as well.
  The suites `owed-samegen1122` and `owed-samegen1710` (b21-ntools, not run yet) cover the generators, two worlds compared, and the time per dimension; not The Betweenlands and its mobs.
