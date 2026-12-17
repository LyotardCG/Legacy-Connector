---
name: unfinished-2026-12-10
description: "START HERE when resuming: lightsaber findings and state after workers were stopped on 2026-12-10"
metadata:
  node_type: memory
  type: project
  originSessionId: 25b9c764-ae52-42dc-adc0-dd9c435bc1d2
  modified: 2026-12-10T05:14:41.134Z
---

Workers were stopped on 2026-12-10 (usage nearly out); their committed fixes are on master (7b48261c7). No final reports, so check each issue's latest comment. The last 5 IC2 fixes (#233) got no issue comment.

Lightsabers (#403/#399), investigated, nothing committed:
- Empty Sith tomb chests REPRODUCED (seed 12345, tomb near -4824 -4152, forceload -4900 -4230 -4750 -4080). Deferred stand-ins are filled and the attach step in `World.deferredTile` runs with items, yet the chests and sith coffin end up `Items:[]`: lost at or after the copy. Temporary ZZDBG logging is uncommitted in worktree `.claude/worktrees/lightsabers`.
- Not our bugs (mod's own code): desert temples only give blood orange crystals (`ItemCrystal.getChestGenBase` adds each colour rarity.ordinal() times); force heal heals `amplifier`, which is always 0.
- Combining sabers works on a server (correct NBT and tooltip); likely fixed since the report.
- Two-handed pose needs the mod's coremod hook into ModelBiped, which is not applied.

Related: [[unfinished-2026-12-08]]
