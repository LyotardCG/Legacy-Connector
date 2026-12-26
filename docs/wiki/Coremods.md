# Coremods

Legacy coremods come in two kinds. Coremods that patch *other mods* run as they did (their transformers see the legacy mod classes before translation; see
[Architecture](Architecture.md)). This page is about the second kind, coremods that patch *Minecraft's own classes* (Fisk's Superheroes, Legends,
AppleCore, Quark, RandomThings, Betweenlands, ...). Those classes do not exist at run time (the shim replaces them), so the patch itself cannot run. The layer
replays what the patch did instead. State: experimental; it is keyed by Minecraft method, never by mod.

## How it works

1. **Record (loader, on a cache-miss translation).** Each coremod's ASM transformer is run against its own Minecraft's original classes (the official client
   jar, see `coremods.vanillaJar` and `coremods.downloadVanilla` in [Configuration](Configuration.md); without that jar nothing is recorded), **as Forge
   patched them**: coremods were written against Forge's classes, and a patch whose target is Forge-added code (a Forge method, a call Forge inserted)
   throws on a plain vanilla class. DragonAPI and ChromatiCraft then drop every patch of that class (on 1.7.10's `EntityRenderer` that lost the world
   draw, night vision and far clip hooks). `ForgeJar` takes the Forge universal jar of the legacy version (1.7.10: 10.13.4.1614, 1.12.2: 14.23.5.2860)
   from a launcher's libraries or downloads it once from Forge's Maven (same `coremods.downloadVanilla` switch, only the exact file by SHA-1), and
   `ForgeBinPatches` applies its `binpatches.pack.lzma` (LZMA, Pack200 through the game's Commons Compress, GDiff per class) to the client classes
   before the scan; the result is cached in `.legacyconnector/vanilla/forge-<version>-binpatches.jar`. Without that jar the classes are scanned
   unpatched. A scan that lacked one of the two jars (no internet at the first start) is noted in the cache (`coremod-scan-missed.txt`,
   `CoremodScanNotes`): the game shows a loading warning (only a log line when `coremods.downloadVanilla` is off), the translations are not published to a shared cache, and the first start that finds or
   downloads the jar translates the mods of that Minecraft version again, because what the scan finds is part of each of them. A start waits at most 2 seconds to learn that the download host does not answer. The loader diffs
   every method before and after and records each static hook call the transformer inserted, with a **site key**
   (`<class>.<method><desc>#head-cancel | tail | const:<v> | replace:<call> | after:<insn> | cancel-after:<insn>`), in
   `.legacyconnector/cache/coremod-hooks-<mc>.txt`. Classes, fields and methods a transformer *adds* are recorded in `coremod-structure-<mc>.txt`.
2. **Replay (runtime).** A **place** is a generic mixin or event at the equivalent spot of 1.21.1 that is a no-op unless a hook is listed for its site key.
   When one is, the hook method of the translated mod is bound (parameters by type, to the values the place offers) and applied as cancel, notify, modify or
   replace. A helper of the mod's own at the site (`(ZZ)Z`, `(FF)F`...) combines the hook's answer with the vanilla value.
   - 1.7.10 places: `CoremodSites` (with `CoremodHooks` for the DragonAPI crafting and smelting hooks, which live under `compat/`); `CoremodSitesWorld`, `CoremodSitesMobs` (mob attributes and spawn setup, villager and item sounds, legacy path requests, pane connections), `CoremodSitesClient` (sounds, music, chat, options, slot drawing of hosted legacy GUIs) and `CoremodSitesGen` (the shim's biome layers and generators, sky and precipitation checks, grass spread). Over the local 1.7.10 sets every hook is now replayed, native, or documented with its reason (`tools/dev/agent-tasks/coremod-sites-1710.md`, round 8: 154 of 245 hook methods replayed, 7 places documented; round 8 added `CoremodSitesServer`, `CoremodSitesClientGui`, `CoremodSitesRender` and `CoremodSitesBlockRender`). A key for one occurrence of a repeated place is written `=key@n`; a bare `key@n` never matches.
   - 1.7.10 camera places (`CoremodClientSites`, `ViewportEvent.ComputeCameraAngles`): a hook at the end of `EntityRenderer.orientCamera` turns the view in world
     space (its GL rotation is added to roll, yaw and pitch); a hook right before `orientCamera` (in `setupCameraTransform`) turns it in view space, before
     the camera's own pitch and yaw, so the rotation is composed with the camera's angles exactly and split back into roll, pitch and yaw (Fisk's Superheroes'
     flight bank and camera shake; client scenario `fisk1710-heropack`).
   - 1.7.10 plant growth places (`CoremodSitesPlants`): the random tick of crops, stems, cocoa, nether wart, sugar cane, cactus, saplings and mushrooms asks
     a hook whether the plant may grow and tells it when it grew (AppleCore, answered by mods such as Hunger Overhaul). Which vanilla conditions ALLOW passes
     is the patched 1.7.10 tick's, per plant (light and chance of crops, stems and saplings; the chance of cocoa, nether wart and mushrooms; none for sugar
     cane and cactus); vanilla plants go through `PlantGrowthHookMixin` (NeoForge's `canCropGrow`), `PlantLightHookMixin` (the light read of crops and stems), `SaplingGrowthHookMixin` and
     `MushroomGrowthHookMixin`, a legacy mod's own plant through the shim's `updateTick` (client scenario `applecore1710-growth`).
   - 1.7.10 hunger places (`CoremodSitesFood`): a coremod that reworks hunger (AppleCore) rewrites `FoodStats.onUpdate` around its hooks: ALLOW/DEFAULT/DENY
     in front of the exhaustion, heal and starvation conditions, the deltas read off the objects its hooks answer with, an exhaustion limit from a hook
     (compared with "at least"), and a starvation timer of its own (the field it added, which its API reaches by reflection: `CoremodState`). While such
     a hook is listed `FoodDataTickHook1710Mixin` runs that patched tick over 1.21.1's food data (`CoremodSitesFood.run`); 1.21.1's saturated heal, which
     1.7.10 did not have, stays the game's. A hook object the patched code built from the game's numbers (`new FoodValues(food, modifier)`) is made
     with the hook's own parameter type (`Site.typeOf`). Eating: `FoodData.eat` (both forms) asks the food-added hook, `Player.eat` takes the
     patched `addStats(food item, stack)` way (a vanilla food's legacy view is an `ItemFood`), the cake, the peaceful heal and the item use length have
     places of their own (`FoodDataEatHook1710Mixin`, `PlayerFoodHook1710Mixin`, `CakeEatHookMixin`, `LivingUseLengthHookMixin`). The two 80s of
     `onUpdate` are two places (`HEAL_RATE`, `STARVATION_RATE`, keys with `=`): a coremod that patches both gets each hook once (the heal rate place
     used to take both and chain them). Client scenario `applecore1710-hunger`.
   - Instance hooks: a coremod that called a method on its own handler object (`Handler.get().method(...)`) has that method as its hook; the hook
     list's op column names the getter (`instance:<owner>.<name><desc>`, loader `CoremodHookDiscovery.INSTANCE`), and the place calls the getter for
     the receiver at every call (a handler made late is found). The diff can split such an edit where it kept an instruction of the method between
     the getter and the call; the search goes on into the method's next edits.
   - 1.7.10 collision places (`CoremodSitesCollision`), for coremods that let a block's box reach into other blocks' space (MalisisCore's chunk
     collision): `World.rayTraceBlocks` (start and returns) -> the end of `BlockGetter.clip` on a level, asked once for the game's hit (a miss
     offered as none); the boxes added after the blocks' own in `getCollidingBoundingBoxes` -> appended to `getBlockCollisions` during an
     entity's movement; `ItemBlock.onItemUse`'s may-place -> the legacy item block and `BlockItem.place` before `placeBlock`;
     `Chunk.setBlock`'s may-change -> `LevelChunk.setBlockState` first thing. Not placed: the same coremod's change to
     `NetHandlerPlayServer.processPlayerDigging` (no hook call: it skips the reach check for its blocks, an `instanceof` of its own interface).
     Client scenario `malisis1710` (part 1). A vanilla block asked for its box at a cell that holds another block (a may-place check asks stone's
     box at the air it is about to fill) answers with its own default shape, as 1.7.10's classes did, not with the cell's block.
   - 1.7.10 lightmap places, shared with 1.12.2's (`CoremodLightmap1122`, the `_1710` sites): the sun brightness call of `updateLightmap` (same
     key, hooks that take 1.7.10's world) and the factors on the finished red, green and blue (keyed by the `fconst_0` before each), both in
     `LightTexture.updateLightTexture`. Galacticraft's space light; client scenario `gc1710-lightmap`.
   - Forge's `BlockPane.canPaneConnectTo` replaced whole (CoFH Core) -> `CoremodSitesMobs.PANE_CONNECTS_AT`, at every `attachsTo` call of
     `IronBarsBlock` (placement, by side; neighbour updates), adding connections only. Client scenario `cofh1710-pane`.
   - `ChunkProviderServer.populate`'s check before the mods' world generators (Galacticraft keeps other mods' ores out of its worlds) ->
     `CoremodSitesGen.SKIP_GENERATORS`, asked where the layer runs that pass, in the chunks of mod dimensions.
   - GL calls drawn into `EntityRenderer.setupCameraTransform` (Ars Magica 2 turns the view over while gravity is flipped) ->
     `CoremodSites.Client.PROJECTION_TURN` (right after `gluPerspective`) and `VIEW_SHIFT` (right after the view bob): the hooks draw into a scratch
     pose in the model view mode, and the result is multiplied into `GameRenderer.renderLevel`'s projection matrix and the bobbing pose
     (`GameRendererViewHookMixin`). The culling frustum follows. Client scenario `am2-1710-view`.
   - `EntityRenderer.setupViewBobbing`'s walked distance, sway factor and bob height passed through hooks (Fisk's Superheroes scales the bob by the
     hero's size) -> `CoremodSites.Client.VIEW_BOB_DISTANCE` / `VIEW_BOB_AMOUNT`, on the same reads of 1.21's `bobView`. `getNightVisionBrightness`
     asking a hook whether the effect counts -> `NIGHT_VISION_GATE`; a hook right after `orientCamera` -> `CAMERA_END` (which now also offers the
     renderer). Client scenario `fisk1710-viewbob`.
   - `RenderPlayer.renderFirstPersonArm` hooked the other way round (a head hook answering false leaves the game's arm out, an end hook after it) ->
     `FIRST_PERSON_ARM_DRAWS` / `FIRST_PERSON_ARM_END`, at the first person arm event (with an end hook the layer draws the game's arm there itself,
     so the hook comes after it). `RenderPlayer.doRender`'s sneak offset 0.125 -> `SNEAK_RENDER_OFFSET`, scaling the player renderer's crouch offset.
     `GuiInventory.drawEntityOnScreen`'s scale and x -> `INVENTORY_ENTITY_SCALE` / `INVENTORY_ENTITY_X` (`InventoryScreenEntityHookMixin`); its
     hook right after the scale has no place yet (it reads the player's `yOffset`, which the legacy player view keeps at 0). Client scenario `fisk1710-arm`.
   - `Minecraft.runTick`'s reads of the attack and use keys answered by hooks (Fisk's Superheroes swaps the mouse buttons for some heroes) ->
     `ATTACK_KEY` / `USE_KEY`, on the `keyAttack` / `keyUse` reads of 1.21's `handleKeybinds` (`ClientClickKeysHookMixin`). The creative
     inventory's mouse wheel turn -> `CoremodSitesClientGui.CREATIVE_SCROLL`, on `mouseScrolled` (offering the screen's legacy view, which holds the
     buttons mods added). Client scenario `fisk1710-input`.
   - Hooks first in `NetHandlerPlayClient.handleCustomPayload` / `NetHandlerPlayServer.processVanilla250Packet` (Customizable Player Models runs its
     network there) -> `CoremodSites.Client.CUSTOM_PAYLOAD` / `CoremodSites.SERVER_PAYLOAD`, in `FmlChannelBridge.deliver` for the channels no mod
     registered with FML (the only payloads those methods saw in 1.7.10), before the game's `MC|` channels; a hook's true takes the packet. A
     server-side packet comes with the player's one `NetHandlerPlayServer`, as in 1.7.10 (what a mod or coremod keeps on it, added fields included,
     is there for the next packet; a respawned player takes it over). `Minecraft.loadWorld` -> `WORLD_CHANGE` (`updateLevelInEngines`: joining,
     dimension changes, leaving); `SkinManager.loadSkin(texture, type, callback)`'s head -> `SKIN_LOAD`, in the shim's method. Client scenario
     `cpm1710-load`.
   - Player render hooks on 1.7.10's `RenderPlayer` path (the same mod binds a player's custom model by swapping the legacy biped's parts for its
     own `ModelRenderer` subclasses in `RenderPlayerEvent.Pre`, and tracks the GL colour). A player whose legacy model parts a `Pre` handler replaced
     (`RenderPlayer.mcc$partsReplaced`) is drawn through the legacy `RenderPlayer`, as 1.7.10 drew every player (`LegacyPlayerRendererOverride.drawBound`;
     the modern draw is canceled and the legacy post event posted after it); players nobody bound stay with the modern renderer. On that path:
     `RendererLivingEntity.doRender`'s head -> `LIVING_RENDER_START`; its render pass model draws (the pass, the dyed armour overlay, the glint) ->
     `PASS_MODEL_RENDER[0..2]` and the glint's colours -> `LIVING_COLOR[0..2]` (the glint layer is tinted as in 1.7.10); `RenderPlayer`'s colour
     resets -> `PLAYER_COLOR`, `ARMOR_COLOR` (dyed leather armour is tinted, its overlay drawn), `ARMOR_OVERLAY_COLOR`, `SPECIALS_COLOR`,
     `ARM_COLOR`; `renderEquippedItems` posts `RenderPlayerEvent.Specials.Pre`/`Post` and honours its flags, and the read of `renderCape` ->
     `CAPE_FLAG`; `renderFirstPersonArm`'s head for hooks that answer nothing -> `FIRST_PERSON_ARM_START` (when the arm's part was replaced, the
     arm is drawn through it, 1.7.10's arm); `TileEntitySkullRenderer.func_152674_a` before the head model is drawn and at its end -> `SKULL_MODEL` /
     `SKULL_END`; a player head the modern skull renderer draws asks the same place first (`SkullRenderCoremodHookMixin`), and when a hook replaced
     the head part the head is drawn through the legacy skull renderer (the owner's skin, Steve while there is none, as 1.7.10 drew it); the
     `renderModel` override a transformer adds to `RenderPlayer` (1.7.10's class inherited it; the loader lists such an added `func_` override's hook
     at its head, `CoremodHookDiscovery.inherited`) -> `PLAYER_MODEL_RENDER`, first thing in the shim's `renderModel` (a hook answering true drew
     the model itself: invisible players). The generated additions mixin never copies a method the shim class declares itself, also beside an added
     interface (`CoremodAdditionMixins`): Mixin would take such an override as an implicit overwrite of the shim's method. Partial: the model drawn again with the hurt or the colour multiplier tint (render calls and colours 4 to 7
     of `doRender`) and the held item's colours have no place; the modern renderer does the same effect in one pass (the overlay texture tints the
     one draw, the item renderer tints each layer). Client scenario `cpm1710-model-parts` (the mod's own default model, exported by its editor, with a part and a walking animation of its own, armour, a cape, the player invisible alone and on a team that sees friendly invisibles, and the
     player's head on a block). The shim's `RendererLivingEntity.renderModel` draws an invisible entity the viewer may still see see-through, as 1.7.10 did.
   - `BlockButton`'s arrow check (the class searched, then "pressed all the same" when nothing was found) -> `CoremodSitesGen.BUTTON_PRESS_CLASS` /
     `BUTTON_PRESSED`, deciding 1.21's `ButtonBlock.checkPressed` (`ButtonPressHookMixin`). Client scenario `fisk1710-button`.
   - `ItemRenderer.renderItemInFirstPerson`'s held stack and swing progress reads answered by hooks (Fisk's Superheroes adds its own punch swing) ->
     `HAND_ITEM` / `HAND_SWING`, on the main hand stack and the attack animation of 1.21's `renderHandsWithItems` (`ClientHandCoremodHookMixin`).
     Client scenario `fisk1710-hand`.
   - `EntityPlayer.getItemIcon`'s bow draw times (18 and 13 ticks) answered by hooks (Fisk's Superheroes scales them by a hero's draw speed) ->
     `BOW_FULL_DRAW` / `BOW_HALF_DRAW`, on the bow's `pull` item property, wrapped through `ItemProperties.register` (`CoremodClientSites`): the pull
     is moved into the model bracket 1.7.10 showed for that use time. Client scenario `fisk1710-bow`.
   - `EffectRenderer.renderParticles`' layer step, the texture bound when a layer's batch starts and `getStatistics`' count, answered by hooks (Fisk's
     Superheroes adds a fifth particle layer with its own sheet) -> `PARTICLE_NEXT_LAYER` / `PARTICLE_LAYER_TEXTURE` / `PARTICLE_COUNT`, in the shim's
     `EffectRenderer`: with a step hook, particles of layers past 3 keep their own list, and the unlit pass walks the lists the hooks step to (the
     lit layer 3 keeps its own pass). Client scenario `fisk1710-particles`.
   - `RenderGlobal.doSpawnParticle`'s spell particle size (from the particle's name) and the block of a `blockcrack_` / `blockdust_` particle, answered
     by hooks (Fisk's Superheroes sizes potion swirls by a hero's size and hides its barrier's step particles) -> `POTION_PARTICLE_SCALE` /
     `BLOCK_PARTICLE`, in `LevelRenderer.addParticleInternal` (`ClientParticleCoremodHookMixin`): the potion particle `POTION_PARTICLE_NAME` chose
     on the client is scaled by the factor of its name, and a hook's false drops a block or dust pillar particle. Client scenario
     `fisk1710-spawn-particles`.
   - `Entity.getShadowSize` (tail) and the sneaking eye drop of `EntityPlayerSP` (`ySize` 0.2), answered by hooks (Fisk's Superheroes scales them
     by a hero's size) -> `SHADOW_SIZE` (the shim's `Entity.getShadowSize`; for other entities the shadow source moves by the hooks' change,
     `shadowShift`) and `SNEAK_EYE_DROP` (the crouching eye height `Camera.tick` moves to, its drop scaled by the answer over 0.2). `RenderBiped`'s
     sneaking drop (0.125) -> `BIPED_SNEAK_OFFSET`, in the shim's `RenderBiped.doRender`, which draws sneaking legacy biped mobs that much lower
     as 1.7.10 did (the player's is `SNEAK_RENDER_OFFSET`). Client scenarios `fisk1710-size`, `fisk1710-biped-sneak`.
   - `World.getSkyBlockTypeBrightness` (tail), answered by hooks (Fisk's Superheroes darkens the sky light inside its shadow domes) -> `SKY_LIGHT`,
     on `BlockAndTintGetter.getBrightness` for the client level and the chunk meshing region, and on Sodium's `LevelSlice.getBrightness` (compat
     `SodiumSliceSkyLightMixin`). `ChunkCache`'s hooks of the same method name an interface the coremod adds to `ChunkCache` and end in the
     `World` one. Client scenario `fisk1710-shadow-dome` (with and without Sodium).
   - The base `Block.shouldSideBeRendered` (tail), answered by hooks (Fisk's Superheroes shows the faces a phasing player looks through) ->
     `SIDE_RENDERED`, in the shim's `Block.shouldSideBeRendered` and in 1.21's face culling (`Block.shouldRenderFace`, `BlockFaceCoremodHookMixin`;
     Sodium's `BlockOcclusionCache.shouldDrawSide`, compat `SodiumOcclusionSideMixin`; both applied only when a coremod hooks the site, `LegacyMixinPlugin.ONLY_WITH_HOOK`) for blocks whose legacy class keeps the base method. Client
     scenario `fisk1710-side-rendered`.
   - `GuiInventory.drawEntityOnScreen`, right after the scale: a hook's model lift (Fisk's Superheroes answers `yOffset - 1.62`; only the local client
     player had yOffset 1.62 in 1.7.10, and its legacy view keeps it) -> `INVENTORY_ENTITY_LIFT`, added to the post-scale model translation of
     `renderEntityInInventoryFollowsAngle` (`InventoryScreenEntityHookMixin`). Client scenario `fisk1710-inventory-lift`.
   - Places that 1.21's chunk meshing threads reach (`SKY_LIGHT`, `SIDE_RENDERED`; 1.7.10 meshed on the client thread) run their hooks one call at
     a time, and a hook that fails off the client thread makes the place answer its own value there for 10 s (`CoremodSites.Client.meshing`; logged
     at most once a minute). Client scenario `fisk1710-meshing-guard`.
   - The play connection (`CoremodSitesNet`, the same places as 1.12.2's): `NetHandlerPlayClient`'s join (after the thread check), cleanup, block
     change, chunk data and multi block change (1.7.10 packet objects built from what the 1.21 packet changed, after it was applied;
     `ClientPacketListenerHook1710Mixin`), `EntityClientPlayerMP.respawnPlayer` (`LocalPlayer.respawn`), the world info the server sends a player
     (`ServerConfigurationManager.updateTimeAndWeatherForPlayer`, `PlayerList.sendLevelInfo`) and the start of `ModelRenderer.render` (the shim's).
     The connection offered is the shim's one `NetHandlerPlayClient`, which carries what the coremods added to it (generated mixins). Client
     scenario `xaero1710-net`.
   - 1.12.2 places: `CoremodSites1122` and `CoremodSitesMore1122` (declared with 1.12.2 types on the same lists and binding); 1.12.2 places that 1.21
     handles itself (performance replacements, fixes of 1.12.2 bugs) are in `CoremodNative1122`, the 1.12.2 half of the `NATIVE` map.
     Client places for Galacticraft's fog colour (`ViewportEvent.ComputeFogColor`, `ClientEvents1122`), sky colour (`ClientLevel.getSkyColor`), lightmap sun brightness (`LightTexture` redirect of `getSkyDarken`) and third-person distance (`Camera.getMaxZoom` argument); gated only, not seen in a client.
   - 1.6.4, 1.5.2, 1.4.7: the lists are rewritten to 1.7.10 names by `PreSeventeenKeys` (flat `net.minecraft.src` names and the forward class renames;
     methods MCP renumbered for 1.7, most of `Block` and `Item`, are joined to their 1.7.10 SRG id by class, MCP name and descriptor in
     `PreSeventeenMethods`) and replayed by the `CoremodSites` places: OpenBlocks' in-bed check, Xcraft's harvest bracket
     (`tools/dev/agent-tasks/coremod-sites-pre17.md`).
   - 1.2.5 and Beta 1.7.3 have no coremods (FML's loading plugins came with 1.3.2); their jar mods' edited game classes are whole-class replacements,
     dropped and reported (see [Limits](#limits)).
3. **Structural additions.** An interface that a transformer adds to a Minecraft class and that is a class of a mod jar, with the instance methods the
   transformer added, becomes a generated mixin on the shim class (`CoremodAdditionMixins` writes it into the jar before translation). Added instance
   fields live in `CoremodFields`, per game object (shim chunk and world views are made per lookup, so a field on the view would be lost): the loader
   (`CoremodAddedFields`) turns every direct read and write of such a field in the mod set into a `CoremodFields` call, a constructor initialiser of the
   field (`new X()` or a constant, column 6 of `coremod-structure-<mc>.txt`) is applied on first read, and reflection (`getDeclaredField`/`getField`
   through `ReflectionCompat`, the 1.12.2 `ReflectionHelper`) returns a stand-in `Field` over the same storage. The hook list's column 6 names the
   added field a hook's result is stored into. Methods a jar's own transformer adds without an interface (Inventory Tweaks' `invtweaks$*` container
   methods) go into the same kind of mixin, unless the shim class already declares that name. The linker treats every public instance method of the
   jar's generated mixins as present on the target class and its subclasses (`Hierarchy.addMixinMethod`), so the mod's own calls reach the added method
   instead of a missing-member stub. A coremod jar without `@Mod` gets these mixins too when it is listed by its plugin's mod container
   ([Architecture](Architecture.md), `CoreModContainers`): a game library has no `neoforge.mods.toml` to register them in. Not applied: static members, added constructors, and methods another jar's transformer adds without an interface
   (`tools/dev/agent-tasks/coremod-structural-additions.md` has the table).
   **Constructor insertions** (`CoremodConstructorTails`): code a transformer inserted right after the super constructor call and right before the
   one return of a constructor of a class the shim has runs in the same mixin, the head part first. When the shim class has a constructor with the same
   parameters (`DamageSource(String)`, `PotionEffect(int, int, int, boolean)`, most classes, 1.7.10 and 1.12.2 alike), the code runs at the end of that
   one, with the arguments it was called with. The players are different: their shim objects are views built through the shim's own constructors
   (`EntityPlayerSP(Player)`), so the legacy constructor may never run; the code then runs at the end of every constructor, and the shim object gives the
   legacy arguments (an override of `mcc$legacyConstructorArgs`, asked once per object through `Entity.mcc$takeLegacyConstructorArgs`;
   `EntityPlayerSP`: game, world, session, dimension; `EntityPlayerMP`: server, world, profile, interaction manager). Player API creates its per-player
   object (`clientPlayerAPI = ClientPlayerAPI.create(this)`) there, and every Player API mod hangs on that object. A hook that a place of the runtime
   calls already (`CoremodSites.site` keys of a `<init>`, e.g. `EntityDamageSource`) is left to that place, so it never runs twice:
   `CoremodConstructorTails.REPLAYED` lists these keys, and the test fails when a new place is missing there. Fail closed: straight-line code only,
   reading nothing but `this` and the parameters; for the players one changed constructor per class, with the arguments' count and types checked.
   Anything else is named in the log with its reason ("added code at the end of N constructor(s) of ...; left alone: ..."). Unit test:
   `CoremodConstructorTailsTest`.
   **ASM4 visitors** (`LegacyAsmVisitorApi`): coremod visitors are raised to the host's ASM9 so they pass newer class features on. A method visitor
   written for ASM4 that overrides the old 4-argument `visitMethodInsn` would then never see a method call (ASM5+ calls the 5-argument form); it gets
   a 5-argument override that calls its own, and its `super` calls of the old form go to the new one. Before this, Player API's constructor visitor
   lost its insertion after the super call without a trace.
   **In-place swaps** (`CoremodInPlaceSwaps`, 1.7.10 shim): a transformer that *replaced* a method the shim class declares, rather than inserting a call
   into it, is applied in the same mixin. Player API turns `EntityPlayerSP.onUpdate()` into `ClientPlayerAPI.onUpdate(this)` and keeps the original body
   as an added `localOnUpdate()`. The shim method gets a HEAD injection that runs the transformer's new body (copied as `mcc$api$<name>`) and returns its
   result. The added method that carries the original body, instruction for instruction, arms a one-shot guard (`CoremodSwapGuard`) and calls the shim
   method, whose injection then lets the shim's own body run. A change counts as a replacement when the original body moved into an added method, or
   when the new body keeps none of the old body's calls and field accesses; an insertion stays a hook. Fail closed: a replaced method the shim class
   neither declares nor inherits, or whose moved original differs from the old body, is left alone and named once per class in the log ("swapped in place
   on the shim class: ...; left alone: ..."). A replaced method the shim class only inherits (Player API's `moveEntityWithHeading`, `jump`, `isOnLadder`
   on `EntityPlayerSP`) becomes an override in the mixin with the transformer's body, and its moved original calls the superclass method. The hook list
   keys the hooks of a site a swap takes apart (`swapped:<site>`), so the places keyed by that site do not take them and a dispatch never runs twice; a
   place of the modern game that the shim method never reaches lists the `swapped:` key too (`PANE_CONNECTS_AT`: CoFH Core replaces Forge's
   `BlockPane.canPaneConnectTo` whole, the shim's `BlockPane` declares it, and 1.21's `IronBarsBlock` never calls it). The class swap list (`coremod-swaps-<mc>.txt`) gets an `inplace` line per class with
   the swapped and added overrides a shim superclass declares; at run time the player swap slots dispatch those from the modern player (slots
   `TRAVEL`, `JUMP`, `LADDER`, `ACTION_STATE` on top of tick, living update, sneaking, eye height...: `LivingEntity.travel`, `jumpFromGround`,
   `onClimbable`, `serverAiStep` (1.7.10's `updateEntityActionState`, where the local player's input reaches the move fields and the jump flag), each
   guarded by `SwapGuard` against re-entry), and the start of a game logs which methods are reached from the modern player and which run only when
   legacy code calls them ("Legacy coremod in-place swap: EntityPlayerSP keeps its shim class..."). A coremod jar without `@Mod` gets its mixin through
   its plugin's mod container (`CoreModContainers`, see Structural additions above). Unit test: `CoremodInPlaceSwapsTest` (synthetic Player-API-style
   change, inherited method); client scenario `smartmoving1710` (Player API, Render Player API, Smart Moving, Smart Render: the player API interface,
   walking, jumping, climbing a ladder, crawling through a one-block tunnel, slot counts). Two 1.7.10 rules such a coremod's movement code relies on
   hold on players whose `moveEntity` it swapped: a `posY` field write moves nothing and holds for legacy reads until the next move (1.7.10 took `posY`
   from the box at the end of every move; Smart Moving lowers it after each crawling step), and `width`/`height` read the same in every pose (a
   legacy write's size, else the standing size), so adding to the height and taking it off again ends the size override. The player's legacy
   `isJumping` is the game's own jump flag. A hidden test client (`TestWindow`) never grabs the mouse, so `inGameHasFocus` there is true whenever no
   screen is open, as in a player's focused game.
4. **Guard.** `CoremodHookGuard` reads a hook's own leading checks (`if (entity == null) return false`, `if (!(entity instanceof X)) return false`) and skips
   the call, and the work of building legacy views for it, when the hook would return at once. It exists for hot places such as collision boxes.
   A hook on `World.getCollidingBoundingBoxes` answers only the collision queries of an entity's movement (`Entity.collide`, marked by
   `EntityMoveHookMixin`): 1.7.10 asked that method almost only from `moveEntity`, while the modern game asks for block collisions every tick from an
   item's free-space check, from each node a mob's pathfinder tries, and from spawn and teleport checks, where 1.7.10 read blocks directly. A hook
   that took the method over (block loops plus an entity search per call) ran several times per entity and tick there, and a few hundred items
   stalled the server for seconds; those queries keep the game's answer.
5. **Check.** The hook mixins inject with `require = 0` (a pack without the mods must not fail), so a mixin whose target no longer matches is silent.
   `CoremodMixinCheck1710` and `CoremodMixinCheck1122` look for each merged handler in the target class and report the ones that are missing (client smoke
   test and the server probes below).

## Reading the log

One line at start-up (all versions together):

```
Legacy coremods put N hook(s) into their Minecraft's classes; M hook method(s) are replayed at K place(s) of the modern game, J place(s) have no equivalent yet, H place(s) are performance or bug-fix patches the modern game handles itself
```

- N: static hook calls the transformers inserted (a hook counts once per version list).
- M and K: distinct hook methods bound, and the places that are active. A hook that is replayed does what it did; "applies" in the state files means the
  mixin applies and the hook is called, not that every effect was watched in play.
- J: site keys with no place. Features of those mods that depend on them do nothing; the rest of the mod loads. Set
  `-Dlegacyconnector.coremodHooks.report=full` (Gradle: `-PcoremodReport`) to list every `no place yet` site with its hook methods; without it the list is
  at debug level. "A coremod hook failed" is a warning with the stack trace (at most three per place): a hook threw and the call was skipped.

Measured on the local 1.12.2 set (AppleCore, AutoRegLib, Charm, Quark, RandomThings, server and client): 103 hooks, 53 hook methods at 63 places, 32 places
without equivalent, no hook failure (`tools/dev/agent-tasks/coremod-sites-1122.md`). Fisk's Heroes on a server: 44 hooks visible, 34 hook methods replayed,
one place without equivalent. Every hook of a 70-jar 1.12.2 set, checked offline (`tools/dev/coremod-hooks/`): 580 hooks, 452 replayed, 25 native,
103 bridged (Fluidlogged API, see `Bridges`), none left documented, one row each in `tools/dev/agent-tasks/coremod-hooks-1122-triage.tsv`. 1.6.4 re-scan (OpenBlocks, OpenModsLib, NEI, Tinkers' Construct;
2026-12-10): 1 hook key, replayed (OpenBlocks' in-bed check); 1.5.2 and 1.4.7 are counted from earlier records (no official jars to re-scan), 1.2.5 and
Beta 1.7.3 have none. Counts of the other sets are in `coremod-sites-1710.md` and `coremod-sites-pre17.md`.

## Coremods of 1.8.9 to 1.11.2 jars

These jars are hosted as 1.12.2, so their coremods are run against 1.12.2's classes. SRG ids (`func_78087_a`) are the same in every version that has the
method; obfuscated names are not. `SourceCoremodNames` reads the string constants of a coremod's patching code (nothing is run) and sorts it:

- **Names its targets by SRG id** (Quark, Tough As Nails, Lucraft Core): it is told `runtimeDeobfuscationEnabled = true` and is shown 1.12.2's classes in SRG
  names only, never the obfuscated ones, where a name of its own version would match another member. Its hooks go to the same places as a 1.12.2
  coremod's; class names in the hook descriptors are brought to 1.12.2's (`VertexBuffer` to `BufferBuilder`). A patch that still writes its own
  version's obfuscated names is left out and logged; names it got from FML's remapper (`unmap`) are the hosting version's and are read back.
- **Names them otherwise** (Render Player API, issue 704; also a coremod with more than twice as many obfuscated descriptors as SRG ids, Customizable Player
  Models): told `false`, as in a development environment, and shown 1.12.2's classes under its version's MCP names (since batch 21). Patches that only add code are
  taken; from one that renames or replaces methods only the members it adds are, as before.

Both kinds see the class names of their own version (`VertexBuffer`, `ServerConfigurationManager`) and the old SRG id of a method that only got a new one
(`forward/1.11.2/coremod-methods.tsv`); the result is read back into 1.12.2's names (`SourceCoremodView`).

A method 1.12 dropped and code 1.12 changed inside a method are not found. Suite: `tools/dev/verify.sh coremods1102`.
Not yet run in a game (2026-12-22): checked with made-up coremods in `SourceCoremodSrgNamesTest`.

**1.7.2** jars are hosted as 1.7.10 and sorted the same way, with one difference: only a coremod that writes obfuscated names is told `false`; one that names
members neither way (it patches mod classes) is told the truth as before.

**1.3.2** jars are hosted as 1.4.7, and their coremods know obfuscated names only (`agu` is BlockMobSpawner in 1.3.2, IntCache in 1.4.7). `Notch132View` shows
them 1.4.7's classes under 1.3.2's names, from the join table that also renames the jars, and renames the result back. What the table does not have carries the
prefix `mcc147$`. In a set with jars of both versions the mods' classes are shown the same way (2026-12-22): a 1.4.7 mod's class to a 1.3.2 coremod in 1.3.2's names, a
1.3.2 mod's class to a 1.4.7 coremod in 1.4.7's, and back. Not covered: classes of 1.2.5 and older mods are shown to both as they are. 1.2.5 and older had
no coremods (FML brought them with 1.3). Checked with made-up coremods only.

## What cannot be replayed

Each class below is a reason for "no equivalent"; examples are real sites.

- **Hook hands back or reads a legacy object that the modern game has no counterpart of.** A `DamageSource` subclass (Quark `createPlayerDamage`; the
  modern one is a final class from a registry type), AppleCore's event objects whose fields replace constants, a `BlockPistonStructureHelper` subclass, a
  player object built at login (Betweenlands), the legacy `NBTTagList` of enchantments (modern enchantments are data components).
- **Legacy GL state and vertex buffers.** Hooks that rotate the modelview matrix (Quark `renderNausea`), pose the legacy player model, draw at the matrix of
  a vanilla renderer, or write vertex colours into the chunk mesher's buffer (coloured lights, RandomThings `renderBlock`). The modern renderers use a
  `PoseStack` and other vertex formats, and chunk meshing is usually Sodium's.
- **Post-generation edits of base game structures.** Hooks that edit a legacy village church or the ocean monument after it was built (RandomThings, Charm
  `addComponentParts` events). Modern pieces are jigsaw template pieces; the project's rule is native extension points, not fills.
- **The transformer replaces or empties a whole method**, or rewrites code inline without a static hook call. There is nothing to call (Betweenlands'
  click handlers, the NEI and Xcraft transformers of 1.6.4/1.4.7).
- **Per-packet interception.** SpaceCore's `Packet.processPacket` heads (93 sites): legacy packets travel in the layer's own payload, vanilla ones are
  modern types.
- **Engine fixes the modern game does natively.** CoFH Core's stacking, collision-box and texture-tick patches; the 1.7.10 engine problem no longer exists.
  The 1.7.10 places whose hooks were only performance replacements or fixes of 1.7.10's bugs and limits are listed in `CoremodSitesWorld.NATIVE`
  with what handles them (1.21 itself, or the shim where it stands in for the 1.7.10 class); the start-up line counts them as handled, not missing,
  and the full report lists each one. So is a switch for something 1.21 no longer has: the void fog particles near bedrock
  (`WorldType.hasVoidParticles`, removed in 1.8), where the switched-off result already holds.
- **Pre-1.7 only methods** with no single 1.7.10 counterpart (`World.getBlockId`, a 1.6.4 method whose 1.7.10 version takes other arguments). The numeric-id
  clash reporter in `Block.<init>(int, Material)` is in `NATIVE`: the id facade has no clashes to report.
- **Data model differences** where the hook edits legacy data (the enchantment list above, the peaceful regeneration constants as event objects).

The per-site reasons are in the state files, so a site found there is not worth re-investigating without new information.

## Class swaps (a coremod makes the game construct its subclass)

Some coremods do not patch a method but change which class the game constructs: Galacticraft's transformer makes `PlayerList` build `GCEntityPlayerMP` in place
of `EntityPlayerMP`, `PlayerControllerMP` build `GCEntityClientPlayerMP`, `NetHandlerPlayClient` build `GCEntityOtherPlayerMP`. The
subclass overrides game methods (`move`, `updateRidden`, `dismountRidingEntity`, `attackEntityFrom`, `onUpdate`...) and the mod's own logic lives there.

- **Recording.** The scan (`CoremodClassSwaps`) compares each class before and after the transformers: a `NEW` of a Minecraft class that became a `NEW` of a
  non-Minecraft class with the same constructor descriptor is a swap (kind `new`). A changed superclass of a Minecraft class (kind `super`) is recorded and
  reported only. The list is the state file `coremod-swaps-<mc>.txt` beside `coremod-hooks-<mc>.txt` in `.legacyconnector/cache` (lines
  `kind TAB vanilla TAB mod TAB site TAB ctorDesc`, SRG names), one INFO line at start-up and a section of the full report.
- **Replay** (`core/swap`, 1.7.10 and 1.12.2; `AbstractPlayerSwaps` plus `PlayerSwaps1710` / `PlayerSwaps1122`). The legacy view of a real player is built as an
  instance of the mod subclass with the mod's own constructor, under a view binding that makes the shim's base constructors adopt the modern player (no stand-in
  fake player). Mixins at the head of the modern methods (`PlayerSwap*Mixin`, listed in `Mixin-Audit.md`) ask `PlayerSwapRuntime` whether the view's class
  overrides the slot; if so the override runs, and its `super` call reaches the shim, which marks the forward to the modern method with `SwapGuard`
  (a nested modern call inside the same slot runs natively, so there is no recursion). Tick-like slots have no shim behaviour of their own for a view: while
  `SwapGuard.inside` is set the shim's `onUpdate`/`onLivingUpdate` call the modern `tick`/`aiStep`.
- **Slots** (`SwapSlot`): tick, living update, ride (`updateRidden`), dismount, mount (`startRiding`; 1.7.10 `mountEntity(vehicle)` both ways), move, wake up, hurt,
  knockback, spectator (1.12.2 only), sneaking, inside wall, server world (`isServerWorld` at `isEffectiveAi`, 1.12.2), eye height (inside the final
  `Entity.getEyeHeight()`), bed orientation (`getBedOrientationInDegrees` at `getBedOrientation`, degrees mapped back to the nearest direction), cape
  (`getLocationCape` replaces the cape texture of the `getSkin` result, client), brightness (`getBrightnessForRender` at `EntityRenderer.getPackedLightCoords`),
  clone (1.7.10 `clonePlayer` at `ServerPlayer.restoreFrom`, called on the new player) and portal (1.7.10 `setInPortal` at `setAsInsidePortal`; the shim's
  `super` call replays the game's call with the arguments of the dispatch, `PlayerSwapRuntime.pending`). The start-up report names the overrides of the swapped
  class that are forwarded and the ones with "no place yet". 1.7.10 `isClientWorld` is the server-world slot (the shim now answers like the legacy method: true on the logical server); 1.12.2 `copyFrom` (clone) and `setPortal` are slots like the 1.7.10 ones. New slots are a mixin handler, a
  `SwapGuard.forward` in the shim where its `super` reaches the modern method, and a case in the adapters.
- **Other entities (1.12.2 and 1.7.10).** The slot machinery is not tied to players: `AbstractPlayerSwaps` builds the mod subclass for any entity whose legacy vanilla
  class has a recorded `new` swap, on join (`EntityJoinLevelEvent`) and in `EntityBridge(1122).create`. 1.12.2 picks the class with `VanillaEntities1122`; 1.7.10 with
  `VanillaMobViews.legacyClass` (the typed mob views' chain: zombie, creeper, wolf, ...; the shim `Entity(World)` constructor adopts the modern entity under the view
  binding, as the player constructors do). It is dormant unless a swap names a class other than a player's (`ClassSwaps.NON_PLAYER`), so a pack with only a player
  swap pays nothing. Tick (`ServerLevel`/`ClientLevel.tickNonPassenger`) and living update (`LivingEntity.tick`'s call of `aiStep`) are wrapped at the one call site every
  class passes through; move, sneaking, mount, dismount, knockback, in wall, eye height, server world, bed orientation and portal are the heads on `Entity` and
  `LivingEntity` already there. Hurt and ride are dispatched at the head of every vanilla class that overrides `hurt` / `rideTick` (`PlayerSwapMobHurtMixin`,
  `PlayerSwapMobRideMixin`: the outermost call, so the forwarded call does not run a subclass remainder such as the zombie's reinforcements twice). No local jar has such
  a swap: tested only with a synthetic class (`EntitySwapsTest`, 1.12.2) and compiled; the 1.7.10 mob swap is gated only.
- **Limits.** Only classes constructed through a recorded `new` are swapped. The override's `super` calls are the shim, so a coremod that also edits a base
  method sees its own change twice only if both are replayed. The client slots have not been exercised in a game client.

## Transformers that cannot run offline

The scan shows each Minecraft class to the transformers of that version's jars only. A transformer that fails while Minecraft is scanned is recorded
(`LegacyCoreModTransformers.scanFailures()`); one that gives up by asking the game to exit (it found nothing to patch, or the wrong build of its target:
Logistics Pipes' Thermal Dynamics handler) is warned about once and ignored, the game is not asked to exit. Transformers of 1.4.7 to 1.6.4 that name
obfuscated vanilla classes (`uk`, `c`) get them as bare classes (`notchStub`, the notch tables). The `codechicken.lib.asm` package that CodeChickenCore's and
NEI's transformers use is the real CodeChickenLib one: it runs when the CodeChickenLib jar is in the pack (NEI always needs it); without that jar these
transformers fail at creation.

## Reading the scan when a transformer rewrites every class

A transformer that routes every class through ASM (Galacticraft's reference rewrite) changes bytes everywhere; the scan therefore compares structure (members,
instructions), not bytes (`CoremodHookDiscovery.sameStructure`). Transformers are shown the obfuscated names (`NotchNames`), and the stand-in
`FMLDeobfuscatingRemapper.unmap` maps SRG to the obfuscated names as FML did, since coremods build their tables with it. Before this, runtime recording of such a
coremod found nothing.

## Adding a place

1. Find the site: `./gradlew probeCoremodHooks -PlegacyJar=a.jar,b.jar [-Psites=true] [-PvanillaJar=client-<mc>.jar] [-PforgeJar=forge-<ver>-universal.jar]` lists what each
   transformer changes (added static members are marked). The `-PcoremodReport` server log lists what the running game could not place.
2. Find the equivalent spot of 1.21.1 and write a mixin there (`src/main/java/org/kylebeep/legacyconnector/mixin`, injected with `require = 0`; its
   handler is named `legacyconnector$coremod...`). The handler asks the site (`SITE.listed()`) before doing any work, so a pack without the hook pays one
   boolean read, then calls the site's apply method with the values it has.
3. Declare the site in `CoremodSites` (1.7.10 key) or `CoremodSites1122` (1.12.2 key): `CoremodSites.site(label, Class<?>[] offered, keys...)` names the
   values the hook parameters are bound to and the keys it is listed under. `Site.returns(type)`, `Site.plain()` (keeps a `(II)I` hook from being taken for a value
   joiner) and `Site.named(constant)` (a hook parameter of the mod's own enum type gets the constant the place names) cover the usual shapes; a key ending in
   `=n` addresses the nth occurrence of a repeated instruction.
4. Add the handler to the list of `CoremodMixinCheck1710` or `CoremodMixinCheck1122` so a target that stops matching is reported.
5. Check offline (`py -3 tools/dev/check_mixin_wrap_types.py`: wrap handler types; `py -3 tools/dev/check_mixin_targets.py`: every
   `method =`, `@At` target and ordinal exists in the 1.21.1 bytecode, since `require = 0` skips a miss silently; with `--any`, which `./gradlew check` passes, every mixin, feature mixins without `@CoremodHook` too; the mixins are the classes the `*.mixins.json` configs list, whatever their names and packages, and a `@Pseudo` mixin's targets in other mods are not looked for), then on a server (see [Development](Development.md#coremod-probes)): every mixin applies, no "A coremod hook failed", and the effect where a
   server can drive it. Write the result into the matching state file.
6. A change of the list format or of a key needs no version bump: cached lists are keyed by the loader build's content hash and are rewritten after any loader change.

Rules: the place implements a Minecraft behaviour for any hook listed there, never a mod's behaviour; a hook that needs a mod's own classes is called, not
copied. Plugins are constructed at the first mod construct, before any vanilla `Items` exist, as FML did before Bootstrap.

## Limits

Forge's binary patches are applied before the transformers run only when the Forge universal jar was found (see step 1); without it a transformer
that looks for a Forge-added instruction finds nothing, and the keys are those of the vanilla classes. A place lists the keys of both: Forge adds
locals and turns some tests around, so the same edit has another key on Forge's class (`after:astore 8` becomes `after:astore 9`). Whole-class
replacements are not handled. A cached list is only as good as the jar it was recorded from: after changing the vanilla jar or the transformer, delete
`.legacyconnector/cache`.
