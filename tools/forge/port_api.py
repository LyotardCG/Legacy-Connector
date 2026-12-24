"""Rewrites upstream source (NeoForge 1.21.1 API) into the Forge 1.20.1 API, for the files the Forge port compiles.

Upstream code is merged as is; this table turns the host-API names that differ between the two hosts into the Forge 1.20.1 ones, so a future
upstream merge needs the same table and no hand edits for these. Every rule is idempotent (running it twice changes nothing). Rules that need
the code's meaning (a changed override, a removed hook) are not here: those are hand edits, recorded in the file itself with "Forge 1.20.1".

  py -3 tools/forge/port_api.py              rewrites every file listed in src/forge/ported-sources.txt
  py -3 tools/forge/port_api.py <file.java>  rewrites those files only
  py -3 tools/forge/port_api.py --selftest
Used as a library by the merge scripts: port_api.rewrite(text).
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

# (pattern, replacement, flags): plain text when the pattern has no regex characters that matter; all are applied as regexes
RULES = [
    # packages and classes renamed by NeoForge
    (r'net\.neoforged\.neoforge\.common\.NeoForge\b', 'net.minecraftforge.common.MinecraftForge'),
    # qualified: a file may import the legacy shim's own MinecraftForge
    (r'(?<![.\w])(?:MinecraftForge|NeoForge)\.EVENT_BUS\b(?=\.addListener\((?:\w+\.)*\w+::)', 'net.minecraftforge.common.MinecraftForge.EVENT_BUS'),
    (r'(?<![.\w])NeoForge\.EVENT_BUS\b', 'net.minecraftforge.common.MinecraftForge.EVENT_BUS'),
    (r'net\.neoforged\.bus\.api\.', 'net.minecraftforge.eventbus.api.'),
    (r'net\.neoforged\.neoforge\.', 'net.minecraftforge.'),
    (r'net\.neoforged\.fml\.', 'net.minecraftforge.fml.'),
    (r'\bnet\.neoforged\.neoforgespi\.', 'net.minecraftforge.forgespi.'),
    (r'\bnet\.neoforged\.api\.', 'net.minecraftforge.api.'),
    (r'\bmezz\.jei\.api\.neoforge\.NeoForgeTypes\b', 'mezz.jei.api.forge.ForgeTypes'),
    (r'(?<![.\w])NeoForgeTypes\b', 'ForgeTypes'),
    # 1.20.2's holders of recipes and advancements: 1.20.1 has the object itself (it knows its id); .id() and .value() are hand edits
    (r'\bnet\.minecraft\.world\.item\.crafting\.RecipeHolder\b', 'net.minecraft.world.item.crafting.Recipe'),
    (r'\bRecipeHolder<\?>', 'net.minecraft.world.item.crafting.Recipe<?>'),
    (r'\bnet\.minecraft\.advancements\.Advancement(?:Holder|Node)\b', 'net.minecraft.advancements.Advancement'),
    (r'\bnet\.minecraft\.advancements\.AdvancementTree\b', 'net.minecraft.advancements.AdvancementList'),
    # Screen: 1.20.2 added the mouse and partial tick to renderBackground and a horizontal amount to mouseScrolled
    (r'public void renderBackground\(GuiGraphics (\w+), int \w+, int \w+, float \w+\)', r'public void renderBackground(GuiGraphics \1)'),
    (r'public boolean mouseScrolled\(double (\w+), double (\w+), double \w+, double (\w+)\)', r'public boolean mouseScrolled(double \1, double \2, double \3)'),
    (r'super\.mouseScrolled\((\w+), (\w+), \w+, (\w+)\)', r'super.mouseScrolled(\1, \2, \3)'),
    # SavedData.save lost its registry lookup argument going back to 1.20.1
    (r'public CompoundTag save\(CompoundTag (\w+), HolderLookup\.Provider \w+\)', r'public CompoundTag save(CompoundTag \1)'),
    # global loot modifiers: 1.21 registers MapCodecs through DeferredHolder, Forge 1.20.1 Codecs through RegistryObject
    (r'\bDeferredHolder<MapCodec<\? extends IGlobalLootModifier>, MapCodec<(\w+)>>', r'RegistryObject<Codec<\1>>'),
    (r'\bMapCodec<\? extends IGlobalLootModifier>', 'Codec<? extends IGlobalLootModifier>'),
    (r'\bMapCodec<(\w+)> CODEC = RecordCodecBuilder\.mapCodec\(', r'Codec<\1> CODEC = RecordCodecBuilder.create('),
    (r'\bNeoForgeRegistries\.Keys\.GLOBAL_LOOT_MODIFIER_SERIALIZERS\b', 'ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS'),
    (r'import net\.minecraftforge\.registries\.NeoForgeRegistries;', 'import net.minecraftforge.registries.ForgeRegistries;'),
    (r'import net\.minecraftforge\.registries\.DeferredHolder;', 'import net.minecraftforge.registries.RegistryObject;'),
    (r'\bnet\.minecraft\.world\.level\.chunk\.status\.ChunkStatus\b', 'net.minecraft.world.level.chunk.ChunkStatus'),
    # 1.20.2 renamed the chunk render dispatcher's sections (1.20.1: ChunkRenderDispatcher.RenderChunk / CompiledChunk)
    (r'\bSectionRenderDispatcher\.RenderSection\b', 'ChunkRenderDispatcher.RenderChunk'),
    (r'\bSectionRenderDispatcher\.CompiledSection\b', 'ChunkRenderDispatcher.CompiledChunk'),
    (r'\bSectionRenderDispatcher\b', 'ChunkRenderDispatcher'),
    (r'\bnet\.minecraft\.client\.gui\.screens\.options\.controls\.', 'net.minecraft.client.gui.screens.controls.'),
    (r'\bnet\.minecraft\.client\.gui\.screens\.options\.', 'net.minecraft.client.gui.screens.'),
    (r'\bChunkWatchEvent\.Sent\b', 'ChunkWatchEvent.Watch'),  # 1.20.1's Watch fires as the chunk goes to the player
    # shortcut: 1.20.1 has no post-damage event; LivingDamageEvent fires with the final amount just before it applies. Fine for hooks that
    # read the hit; a hook that must see the target's health after the hit needs a LivingEntity.actuallyHurt TAIL mixin.
    (r'\bLivingDamageEvent\.Post\b', 'LivingDamageEvent'),
    # 1.21's split tick and frame events: the port posts its own (forge/compat/event/TickEvents)
    (r'\bnet\.minecraftforge\.event\.tick\.(EntityTickEvent|ServerTickEvent|LevelTickEvent|PlayerTickEvent)\b',
     r'org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.\1'),
    (r'\bnet\.minecraftforge\.client\.event\.(ClientTickEvent|RenderFrameEvent)\b', r'org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.\1'),
    # vanilla classes and members renamed between 1.20.1 and 1.21.1
    (r'\bnet\.minecraft\.world\.level\.pathfinder\.PathType\b', 'net.minecraft.world.level.pathfinder.BlockPathTypes'),
    (r'\bexplosion\.center\(\)', 'explosion.getPosition()'),
    (r'\bexplosion\.radius\(\)', 'explosion.radius'),  # public through accesstransformer.cfg
    (r'\bblock\.properties\(\)', 'block.properties'),  # the field, public through accesstransformer.cfg
    (r'\bProperties\.ofFullCopy\(', 'Properties.copy('),
    (r'\.blockInteractionRange\(\)', '.getBlockReach()'),
    (r'\.entityInteractionRange\(\)', '.getEntityReach()'),
    # qualified first: net.minecraft.resources.ResourceLocation.parse( -> new net.minecraft.resources.ResourceLocation(
    (r'\b((?:\w+\.)+)ResourceLocation\.(?:fromNamespaceAndPath|withDefaultNamespace|parse)\(', r'new \1ResourceLocation('),
    (r'\b((?:\w+\.)+)new ResourceLocation\(', r'new \1ResourceLocation('),  # repairs output of the old unqualified-only rule
    (r'\bResourceLocation\.(?:fromNamespaceAndPath|withDefaultNamespace|parse)\(', 'new ResourceLocation('),
    # 1.21 enchantments are data-driven holders looked up in the registry; 1.20.1's are the Enchantments constants themselves
    (r'\b\w+(?:\.\w+\(\w*\))*\.getOrThrow\((Enchantments\.\w+)\)', r'\1'),
    # 1.21 looks enchantments up in the registry (data driven); 1.20.1 has them as constants
    (r'\b\w+(?:\.\w+\(\))*\s*\.lookupOrThrow\((?:net\.minecraft\.core\.registries\.)?Registries\.ENCHANTMENT\)\s*\.get\(((?:[\w.]+\.)?Enchantments\.\w+)\)\.orElse\(null\)', r'\1'),
    (r'(?<!init\.)\bEnchantments\.FORTUNE\b', 'Enchantments.BLOCK_FORTUNE'),
    (r'(?<!init\.)\bEnchantments\.LOOTING\b', 'Enchantments.MOB_LOOTING'),
    (r'(?<!init\.)\bEnchantments\.EFFICIENCY\b', 'Enchantments.BLOCK_EFFICIENCY'),
    (r'(?<!init\.)\bEnchantments\.INFINITY\b', 'Enchantments.INFINITY_ARROWS'),
    (r'(?<!init\.)\bEnchantments\.POWER\b', 'Enchantments.POWER_ARROWS'),
    (r'(?<!init\.)\bEnchantments\.PUNCH\b', 'Enchantments.PUNCH_ARROWS'),
    (r'(?<!init\.)\bEnchantments\.FLAME\b', 'Enchantments.FLAMING_ARROWS'),
    (r'(?<!init\.)\bEnchantments\.LUCK_OF_THE_SEA\b', 'Enchantments.FISHING_LUCK'),
    (r'(?<!init\.)\bEnchantments\.LURE\b', 'Enchantments.FISHING_SPEED'),
    (r'(?<!init\.)\bEnchantments\.PROTECTION\b', 'Enchantments.ALL_DAMAGE_PROTECTION'),
    # NeoForge 1.21 renames of Forge 1.20.1 members
    (r'\bnet\.minecraftforge\.common\.ItemAbilities\b', 'net.minecraftforge.common.ToolActions'),
    (r'\bnet\.minecraftforge\.common\.ItemAbility\b', 'net.minecraftforge.common.ToolAction'),
    (r'\.getItemAbility\(\)', '.getToolAction()'),
    (r'\.getNewAboutToBeSetTarget\(\)', '.getNewTarget()'),
    (r'\.setNewAboutToBeSetTarget\(', '.setNewTarget('),
    (r'\.igniteForSeconds\(', '.setSecondsOnFire('),
    (r'\.getScrollDeltaY\(\)', '.getScrollDelta()'),
    (r'\.getSkin\(\)\.texture\(\)', '.getSkinTextureLocation()'),
    (r'(?:\bnet\.minecraftforge\.event\.entity\.living\.)?\bMobSpawnEvent\.PositionCheck\.Result\.FAIL\b', 'net.minecraftforge.eventbus.api.Event.Result.DENY'),
    (r'(?:\bnet\.minecraftforge\.event\.entity\.living\.)?\bMobSpawnEvent\.PositionCheck\.Result\.SUCCEED\b', 'net.minecraftforge.eventbus.api.Event.Result.ALLOW'),
    (r'(?:\bnet\.minecraftforge\.event\.entity\.living\.)?\bMobSpawnEvent\.PositionCheck\.Result\.DEFAULT\b', 'net.minecraftforge.eventbus.api.Event.Result.DEFAULT'),
    (r'\bAttributeModifier\.Operation\.ADD_VALUE\b', 'AttributeModifier.Operation.ADDITION'),
    (r'\bAttributeModifier\.Operation\.ADD_MULTIPLIED_BASE\b', 'AttributeModifier.Operation.MULTIPLY_BASE'),
    (r'\bAttributeModifier\.Operation\.ADD_MULTIPLIED_TOTAL\b', 'AttributeModifier.Operation.MULTIPLY_TOTAL'),
    (r'\bnet\.minecraft\.world\.entity\.ai\.attributes\.Attributes\.BLOCK_INTERACTION_RANGE\b', 'net.minecraftforge.common.ForgeMod.BLOCK_REACH.get()'),
    (r'\bnet\.minecraft\.world\.entity\.ai\.attributes\.Attributes\.ENTITY_INTERACTION_RANGE\b', 'net.minecraftforge.common.ForgeMod.ENTITY_REACH.get()'),
    (r'\bholder\.isAddedToLevel\(\)|\.isAddedToLevel\(\)', '.isAddedToWorld()'),
    (r'\bnet\.minecraftforge\.common\.NeoForgeMod\b', 'net.minecraftforge.common.ForgeMod'),
    (r'\bIEntityWithComplexSpawn\b', 'IEntityAdditionalSpawnData'),
    # 0.6.0 merge: more 1.21 -> 1.20.1 renames
    (r'\bCODEC\.codec\(\)', 'CODEC'),  # the port's codecs are Codecs already (see the mapCodec rule)
    (r'\.getPartialTick\(\)\.getGameTimeDeltaPartialTick\((?:true|false)\)', '.getPartialTick()'),
    (r'\bgetServerDirectory\(\)\.resolve\(', 'getServerDirectory().toPath().resolve('),
    (r'\bItemStackLinkedSet\.createTypeAndComponentsSet\(\)', 'ItemStackLinkedSet.createTypeAndTagSet()'),
    (r'\bItemStack\.isSameItemSameComponents\(', 'ItemStack.isSameItemSameTags('),
    (r'\.getEffect\(\)\.value\(\)', '.getEffect()'),
    (r'\bsuper\.onAddedToLevel\(\)', 'super.onAddedToWorld()'),
    (r'\bsuper\.onRemovedFromLevel\(\)', 'super.onRemovedFromWorld()'),
    (r'public void onAddedToLevel\(\)', 'public void onAddedToWorld()'),
    (r'public void onRemovedFromLevel\(\)', 'public void onRemovedFromWorld()'),
    (r'\.getSkin\(\)\.model\(\) == net\.minecraft\.client\.resources\.PlayerSkin\.Model\.SLIM', '.getModelName().equals("slim")'),
    (r'\bnet\.minecraftforge\.common\.MinecraftForgeMod\b', 'net.minecraftforge.common.ForgeMod'),
    (r'\bForgeMod\.WATER_TYPE\.value\(\)', 'ForgeMod.WATER_TYPE.get()'),
    (r'\bnet\.minecraft\.world\.item\.Item\.ABSOLUTE_MAX_STACK_SIZE\b', '64'),
    (r'\bExplosion\b(.{0,40})\.center\(\)', r'Explosion\1.getPosition()'),
    (r'\.getExplosion\(\)\.center\(\)', '.getExplosion().getPosition()'),
    # aliases: NeoForge's Registry.addAlias/resolve -> the ForgeRegistry behind it (forge/compat/RegistryAliases)
    (r'\b((?:BuiltInRegistries\.)?(?:[a-z]\w*|ITEM|BLOCK))\.addAlias\((\w+), (\w+)\)', r'org.kylepitcock.legacyconnector.forge.compat.RegistryAliases.add(\1, \2, \3)'),
    (r'\b(\w+)::resolve\b(?=\)\) return;)', r'id -> org.kylepitcock.legacyconnector.forge.compat.RegistryAliases.resolve(\1, id)'),
    # RenderLevelStageEvent: 1.21 hands the model-view matrix, 1.20.1 the pose stack holding it
    (r'(?<!RenderSystem)\.getModelViewMatrix\(\)', '.getPoseStack().last().pose()'),
    # IEventBus: Forge 1.20.1 has no addListener(Class, Consumer) nor addListener(EventPriority, Class, Consumer)
    (r'\.addListener\((EventPriority\.\w+|net\.minecraftforge\.eventbus\.api\.EventPriority\.\w+), ((?:[\w.]+\.)?[A-Z]\w*(?:\.[A-Z]\w*)*\.class),', r'.addListener(\1, false, \2,'),
    (r'\.addListener\(((?:[\w.]+\.)?[A-Z]\w*(?:\.[A-Z]\w*)*\.class),', r'.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, \1,'),
    (r'\b(base|type|renderType)\.sortOnUpload\(\)', r'\1.sortOnUpload'),  # the field, public through accesstransformer.cfg
    (r'\bEnchantingTableBlockEntity\b', 'EnchantmentTableBlockEntity'),
    (r'\bnet\.minecraft\.world\.level\.block\.ColoredFallingBlock\b', 'net.minecraft.world.level.block.SandBlock'),
    (r'\bMinecraft\.getInstance\(\)\.getTimer\(\)\.getGameTimeDeltaPartialTick\(\w+\)', 'Minecraft.getInstance().getFrameTime()'),
    (r'\bnet\.minecraft\.world\.item\.Item\.TooltipContext\.EMPTY, ', ''),
    (r'\bnet\.minecraft\.world\.item\.Item\.TooltipContext\.of\([^()]*(?:\([^()]*\))?\), ', ''),
    (r'\bnet\.minecraft\.world\.phys\.AABB\.INFINITE\b', 'net.minecraftforge.common.extensions.IForgeBlockEntity.INFINITE_EXTENT_AABB'),
    (r'\bNbtAccounter\.unlimitedHeap\(\)', 'NbtAccounter.UNLIMITED'),
    # chunk status: 1.20.1 has one status per chunk (no persisted/loaded split) and ChunkHolder hands futures of Either
    (r'\.setPersistedStatus\(', '.setStatus('),
    (r'\.getPersistedStatus\(\)', '.getStatus()'),
    (r'\b(\w+)\.getLatestChunk\(\)', r'\1.getLastAvailable()'),
    (r'\b(\w+)\.getChunkIfPresentUnchecked\(([^()]*)\)', r'\1.getFutureIfPresentUnchecked(\2).getNow(net.minecraft.server.level.ChunkHolder.UNLOADED_CHUNK).left().orElse(null)'),
    (r'\b(\w+)\.getChunkIfPresent\(([^()]*)\)', r'\1.getFutureIfPresent(\2).getNow(net.minecraft.server.level.ChunkHolder.UNLOADED_CHUNK).left().orElse(null)'),
    (r'\.createBiomes\((\w+), Blender\.empty\(\), (\w+), (\w+)\)', r'.createBiomes(net.minecraft.Util.backgroundExecutor(), \1, Blender.empty(), \2, \3)'),
    (r'\.fillFromNoise\(Blender\.empty\(\), (\w+), (\w+), (\w+)\)', r'.fillFromNoise(net.minecraft.Util.backgroundExecutor(), Blender.empty(), \1, \2, \3)'),
]
_COMPILED = [(re.compile(p), r) for p, r in RULES]
# a simple name imported from a renamed class: the import is rewritten by RULES, its uses here
_SIMPLE = [('import net.minecraft.world.level.pathfinder.BlockPathTypes;', r'(?<![.\w])PathType\b', 'BlockPathTypes')]


def rewrite(text):
    for p, r in _COMPILED:
        text = p.sub(r, text)
    for marker, p, r in _SIMPLE:
        if marker in text:
            text = re.sub(p, r, text)
    return text


def files():
    out = []
    for line in open(os.path.join(ROOT, 'src/forge/ported-sources.txt'), encoding='utf-8'):
        line = line.strip()
        if line.endswith('.java') and not line.startswith('#'):
            p = os.path.join(ROOT, 'src/main/java', line)
            if os.path.isfile(p):
                out.append(p)
    return out


def main(paths):
    changed = 0
    for p in paths:
        s = open(p, encoding='utf-8').read()
        t = rewrite(s)
        if t != s:
            open(p, 'w', encoding='utf-8', newline='').write(t)
            changed += 1
    print(f'{changed} of {len(paths)} files rewritten')


def selftest():
    assert rewrite('var h = sl.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)\n                .get(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT).orElse(null);') == 'var h = net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT;'
    src = ('import net.minecraft.world.level.pathfinder.PathType;\nPathType t = PathType.OPEN; var c = explosion.center();\n'
           'net.neoforged.neoforge.common.NeoForge.EVENT_BUS; ResourceLocation.fromNamespaceAndPath("a", "b");\n')
    out = rewrite(src)
    assert 'BlockPathTypes t = BlockPathTypes.OPEN' in out and 'explosion.getPosition()' in out, out
    q = rewrite('x = net.minecraft.resources.ResourceLocation.parse(s); y = net.minecraft.resources.new ResourceLocation(s);')
    assert q.count('new net.minecraft.resources.ResourceLocation(s)') == 2, q
    assert 'net.minecraftforge.common.MinecraftForge.EVENT_BUS' in out and 'new ResourceLocation("a", "b")' in out, out
    e = rewrite('EnchantmentHelper.getItemEnchantmentLevel(enchants.getOrThrow(Enchantments.FORTUNE), tool)')
    assert e == 'EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool)', e
    assert rewrite(out) == out and rewrite(e) == e, 'not idempotent'
    print('ok')


if __name__ == '__main__':
    if sys.argv[1:] == ['--selftest']:
        selftest()
    else:
        main([os.path.abspath(a) for a in sys.argv[1:]] or files())
