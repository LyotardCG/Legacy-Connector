# Worker nseen, 2026-12-23: players in the tracker's set of connections

- Crash: a 1.16.5 mixin on `ChunkMap$TrackedEntity.updatePlayer` (head, always cancels) replaces the tracking test for every entity and keeps the result in
  `@Shadow Set<ServerPlayer> seenBy`. Since 1.17 the set holds `ServerPlayerConnection`; the erased type is the same, so neither the link check nor the shadow
  check saw it. It showed when `ChunkMap.checkerboardDistance(pos, x, z)` was put back: until then the handler was dropped.
- Cure: `$get$seenBy` / `$set$seenBy` rows in `forward/1.16.5/mc-calls.tsv` -> `TrackedPlayers1165` (live view, `ConvertedSet1165`); shadows of
  `Mixin1201.REKEYED_FIELDS` go through their rows even though name and type still match; reflection through `FieldAccessRows1201.REKEYED`.
  The same rule now also covers `@Shadow` of the colour handler maps, whose accessors already had it.

Follow-up (b21-nseen2):

- `PlayerMap.getPlayers(long)` as a stream (1.14.4 to 1.17.1): row in `forward/1.17.1/mc-calls.tsv`, which the older chains pass.
- 1.13.2 `EntityTrackerEntry.trackingPlayers` (`field_73134_o`): `$get$` / `$set$` rows on `ServerEntity`, answered from the chunk map's entry of the
  entity. None of 303 1.13.2 jars reads it.
- Hooks on the tracker's calls with its players (`TrackedPlayerHooks1165`): the send in `broadcast` moved from `ServerGamePacketListenerImpl` to
  `ServerPlayerConnection` (Immersive Portals 1.15.2 redirects it; its redirect in `broadcastAndSend` still fits), and handlers of `Set.add` / `remove` /
  `contains` get players and the converting view. Only for jars whose stages have the `seenBy` row.
- Colour maps: of about 6100 jars and nested jars, one shadows `BlockColors.blockColors` (Forgified Fabric API for 1.20.1, `fabric-rendering-v1`). It looks blocks
  up by delegate; the raw 1.21.1 map has blocks as keys and answered null, the view answers. The others use accessors (had the view already) or do not
  touch the map.
- Mods up to 1.16.5 in the corpus that read `seenBy`: CustomPlayerModels 1.14, The Midnight 1.14, JoJo 1.16.5 (direct reads), Immersive Portals 1.15.2 and
  PortalMod 1.16.5 (shadows). All go through the row.
- Not done: local captures of the loop's player in `broadcast` (a connection now); no jar in the corpus does it.

## Server checks owed

```checks
check: tracker-mixin-1165
jar: 1.16.5 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/release-062/run-screenshots/mods/1.16.5/portalmod-1.3.2-forge-1.16.5.jar
expect: mods_failed == 0
reject-log: cannot be cast to class net.minecraft.server.network.ServerPlayerConnection
```

The crash needs a player in the world: the client scenario `portalmod1165-light` is the real check.
