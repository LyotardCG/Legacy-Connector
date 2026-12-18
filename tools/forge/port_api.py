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
    (r'\bNeoForge\.EVENT_BUS\b', 'MinecraftForge.EVENT_BUS'),
    (r'net\.neoforged\.bus\.api\.', 'net.minecraftforge.eventbus.api.'),
    (r'net\.neoforged\.neoforge\.', 'net.minecraftforge.'),
    (r'net\.neoforged\.fml\.', 'net.minecraftforge.fml.'),
    (r'\bnet\.neoforged\.neoforgespi\.', 'net.minecraftforge.forgespi.'),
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
    (r'\bEnchantments\.FORTUNE\b', 'Enchantments.BLOCK_FORTUNE'),
    (r'\bEnchantments\.LOOTING\b', 'Enchantments.MOB_LOOTING'),
    (r'\bEnchantments\.EFFICIENCY\b', 'Enchantments.BLOCK_EFFICIENCY'),
    (r'\bEnchantments\.INFINITY\b', 'Enchantments.INFINITY_ARROWS'),
    (r'\bEnchantments\.POWER\b', 'Enchantments.POWER_ARROWS'),
    (r'\bEnchantments\.PUNCH\b', 'Enchantments.PUNCH_ARROWS'),
    (r'\bEnchantments\.FLAME\b', 'Enchantments.FLAMING_ARROWS'),
    (r'\bEnchantments\.LUCK_OF_THE_SEA\b', 'Enchantments.FISHING_LUCK'),
    (r'\bEnchantments\.LURE\b', 'Enchantments.FISHING_SPEED'),
    (r'\bEnchantments\.PROTECTION\b', 'Enchantments.ALL_DAMAGE_PROTECTION'),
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
