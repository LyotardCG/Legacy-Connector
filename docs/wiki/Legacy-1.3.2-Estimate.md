# Legacy 1.3.2: estimate

Estimate for Minecraft 1.3.1 / 1.3.2 mods, started on request on 2026-12-21 (outside the roadmap order, like 1.2.5 and 1.7.2). Back to [Home](Home.md). Status and results: [Legacy 1.3.2](Legacy-1.3.2.md).
Model: [Legacy 1.2.5](Legacy-1.2.5.md) (a source version renamed onto 1.4.7's obfuscation, no shim of its own), neighbours [Legacy 1.4.7 estimate](Legacy-1.4.7-Estimate.md).

## What a 1.3.2 mod is

- **Still obfuscated, still flat.** The 1.3.x mods are compiled against the notch names of their release (`aaa`, `net.minecraft.src.*` for the classes MCP kept), distributed as a jar for `mods/`
  (ModLoader scans it) or as a Forge/FML mod. Names are re-randomised with every release, so a 1.3.2 jar does not link as 1.4.7 or 1.2.5 without a rename. A 1.4.7 mod is the same kind of file.
- **Two loader families, both seen in 1.3.2 jars.** (a) ModLoader `BaseMod` (`mod_*` in the default package), lower-case hooks like 1.4.7; (b) Forge 4.x/FML 2.x for 1.3.2: `cpw.mods.fml`
  with `@Mod` (`@Mod.Init`, `@Mod.PreInit`, `@Mod.PostInit`), `net.minecraftforge.*` (the 1.2.5-era top-level `forge/` package is gone), `@NetworkMod` and `IPacketHandler` on packet 250.
  1.4.7 has the same two families, so the 1.4.7 layer is the natural host (it already has `@Mod`, `ITickHandler`, `NetworkRegistry`, `IPacketHandler`, `ModLoader`/`BaseMod`).
- **One game, not two.** 1.3 merged the client and the server into one game with an integrated server (the client is always "single player over a local server thread"). So, unlike 1.2.5 (client and
  server obfuscated separately, `Mc125Builds` choosing a build), a 1.3.2 jar names one set of classes. Ornithe's Calamus/Feather publish 1.3.2 as ONE merged mapping (no `-client`/`-server`).
- **Ids and sheets.** Numeric block (0 to 4095 with Forge) and item ids, 4-bit metadata, textures as indices into `terrain.png`/`items.png` plus mod sheets (`ITextureProvider`, `MinecraftForgeClient.preloadTexture`):
  the 1.4.7 model, unchanged. 1.3 brought `Icon` only to 1.5; not relevant here.

## Deltas against 1.2.5 and 1.4.7

| Area | 1.2.5 | 1.3.2 | 1.4.7 |
|---|---|---|---|
| Obfuscation | client and server separate | one merged set | one merged set |
| Game / server | `SingleWorldRemote` (client world looks remote) | integrated server: `isRemote` is correct on both sides | same |
| Forge | 3.x, package `forge.*`, FML 2.2 bundled | 4.x, `net.minecraftforge.*`, FML | 5.x/6.x |
| ModLoader | `ModLoader`/`BaseMod`, ModLoaderMP `BaseModMp` | ModLoader 1.3.2 (MP merged into the base game: `ModLoaderMp` mostly gone, `receiveCustomPacket`) | same names |
| `onItemUse`, inventory, `EntityPlayer` | pre-1.3 shapes | 1.3 shapes (hit position, `ItemInWorldManager`, inventory changes) | same as 1.3.2 |
| Packets | 230 (`Packet230ModLoader`) and 250 | 250 | 250 |
| Block ids | up to 4095 only with Forge | same | same |

So 1.3.2 is much closer to 1.4.7 than 1.2.5 was: the signature changes 1.2.5 had to bridge (`onItemUse` and friends, 1.3) are already 1.3 shape; what is left is the 1.3.2 to 1.4.7 names and
the 1.4 changes. The world height is 256 in all three (Anvil since 1.2.1).

## What can be reused unchanged

- The join machinery: `mapping/Mc125Mappings` (class and member join on Feather names, with the same curated alias and review files) and `transform/Notch125To147` (rename, bridge methods
  for changed override signatures, call adapters). 1.3.2 only adds a second input set (Calamus `1.3.2`, Feather `1.3.2+build.31`, both merged) and a second table (`mappings/1.3.2/notch-to-147.tsv`, client rows only).
- Everything after the rename: a 1.3.2 jar is a 1.4.7 jar, hosted on the 1.7.10 shim and the `v1_6_4` forward layer (`ForwardRedirects`, `Redirects147`, `SpriteSheets147`, ModLoader/BaseMod, FML).
- Detection can use the join table itself as the fingerprint (its `M`/`F` rows hold every obfuscated 1.3.2 member), so no extra derived data is committed.

## What is new

- `LegacyVersion.V1_3_2` (source version, hosted as 1.4.7), `Mc132Jars` (folder `mods/1.3.2/`, declared version, fingerprint), `-Dlegacyconnector.mc132`, `versions.minecraft132`.
- 1.3.1 is NOT 1.3.2: the obfuscation differs between the two (Calamus has `1.3.1` as well). The same table builder can produce a 1.3.1 table later; 1.3.1 jars are reported as "other release" for now.

## Risks

1. **Behaviour drift** between 1.3.2 and 1.4.7 in what the join cannot see (renamed-but-same-signature members the Feather names do not connect, changed call order of hooks like `onTick`). Measured by the link probe; behaviour needs a server run per mod.
2. **Forge 4 API** (`net.minecraftforge.*` 4.x signatures for events and `ForgeHooks`) against the 1.4.7/1.6.4 shim: most is common, a few members of Forge 4.0 may be absent and will show as unresolved in the probe.
3. **Few mods and few archives.** 1.3.2 was a short-lived version (1.3.2 July 2012 to 1.4.2 October 2012), so the corpus is small (MCArchive lists it; a handful of popular mods) and many of them are client-side or base-class jar mods the layer cannot take ("Dropped N modified Minecraft class(es)").
4. **Merged jar with two Calamus bases**: if a jar mixes client and server classes the single table still answers (both sides share one set of names); the risk is classes that exist only in the old server that the merged mapping omits.

Effort: a day for the pipeline (this run), a few days of probe-driven fixes in the join tables; larger wins only come from the 1.4.7 layer.
