#!/usr/bin/env python3
"""Groups the translation audit worklist into fix packages (docs/wiki/Diagnostics.md, docs/agent-notes/audit-worklist-*.md).

usage: audit_packages.py <version>=<records.json>[,<records.json>...] ... [--md out.md] [--top 8]
e.g.    audit_packages.py 1.7.10=out/1.7.10-00.json,out/1.7.10-01.json 1.12.2=out/1.12.2-00.json

A package is a set of related members (PACKAGES: regexes over "Class.member" of the audit member, first match wins). Per package and
version the script prints the number of distinct mods and sites of every member, and the package's mod total (a mod counts once per
package). Rows come from audit_report.rank, so the loader's allowlist is already applied.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse, collections, pathlib, re, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import audit_report  # noqa: E402

# (id, title, regex over "<Simple.Class.member>" ; kinds are not part of the key)
FIELD_KINDS = {"field-read-never-updated", "field-write-never-read", "vfield-read-never-updated", "vfield-read-constant", "vfield-write-dropped"}
ENTITY = r"(Entity(?!Renderer|FX)\w*|PathNavigate\w*|PathEntity|EntityAI\w*|InventoryPlayer|FoodStats|PlayerCapabilities|EntityTrackerEntry|IThrowableEntity|IExtendedEntityProperties|IEntityMultiPart|EntityDamageSource|DamageSource|IMob|IAnimals)"
# (id, title, regex over "<Class.member>", only for these kinds ("f" = field kinds, "m" = the rest, "" = both))
PACKAGES = [
    ("P1", "Entity, AI and pathing hooks the hosts never fire", "^" + ENTITY + r"\.", "m"),
    ("P4", "Entity, living and player fields (animation, movement, riding)", "^" + ENTITY + r"\.", "f"),
    ("P2", "Block hooks (redstone, explosions, picking, rotation, plants, rendering flags)", r"^(Block\w*|IPlantable|IGrowable|ICrop\w*|BlockFluidBase)\.", ""),
    ("P3", "Render-state fields, lightmap/AO and renderer stubs (client)", r"^(RenderBlocks|Render\w*|IItemRenderer|TextureFX|TextureUtil|TextureAtlasSprite|TextureMap|EntityRenderer|VertexBuffer|OpenGlHelper|VertexFormatElement|TileEntitySpecialRenderer|TileEntityRendererDispatcher|Tessellator|Model\w*|IModelCustom|ActiveRenderInfo|EntityFX|WorldRenderer|ItemRenderer|Framebuffer|LoadingScreenRenderer|ColorizerFoliage|ColorizerGrass|IIcon|ISimpleBlockRenderingHandler|IBlockRenderer)\.", ""),
    ("P5", "World storage, chunk providers, teleporters, dimensions, biomes", r"^(IChunkProvider|ChunkProvider\w*|Teleporter|WorldProvider|MapGen\w*|BiomeGenBase|BiomeDecorator|WorldChunkManager|ISaveHandler|ISaveFormat|AnvilChunkLoader|ExtendedBlockStorage|StructureComponent|StructureStart|StructureVillagePieces\w*|Village\w*|DimensionManager|WorldType|BiomeEvent\w*|WorldInfo|Chunk\w*)\b", ""),
    ("P6", "Fluid tank and liquid interfaces", r"^(IFluidTank|ITankContainer|IFluidTankProperties|IFluidHandler\w*|FluidTank|Fluid|FluidStack|IFluidBlock|ILiquidTank|FluidRegistry|FluidContainerRegistry)\.", ""),
    ("P7", "Item, armor, enchantment, potion and energy-item hooks", r"^(Item\w*|ISpecialArmor|IEnergy\w*|Enchantment\w*|Potion\w*|CreativeTabs|IBauble\w*|ToolMaterial|EnumRarity)\.", ""),
    ("P8", "Tile entity, world-view, container and packet plumbing", r"^(TileEntity\w*|IWorldEventListener|IWorldAccess|IUnlistedProperty|IBlockAccess|IWorldNameable|Container\w*|Slot\w*|INetworkManager|Packet\w*|ISidedInventory|IInventory|ExtendedBlockState|NetHandler\w*|NetworkManager|ICrafting|InventoryCrafting|IRecipe|ShapedRecipes|ShapelessRecipes|RecipeSorter|ModContainer|SimpleNetworkWrapper)\.", ""),
    ("P9", "GUI, input, audio and options (client)", r"^(Gui\w*|PositionedSound|ISound\w*|SoundManager|Keyboard|Mouse|Minecraft|GameSettings|KeyBinding|FontRenderer|ScaledResolution|ServerData|LanguageManager|Display|PlayerControllerMP|ResourcePackRepository|BossStatus|ClientCommandHandler|IConfigElement|Configuration)\.", ""),
    ("P10", "NEI and JEI API stubs", r"^$never$", ""),
    ("P11", "World and server plumbing (entity lists, light, explosions, players)", r"^(World\w*|Explosion|ServerConfigurationManager|PlayerList|PlayerManager|MinecraftServer|ForgeChunkManager|ChunkCoordIntPair|MovingObjectPosition|RayTraceResult|ForgeHooks|CommandBlockLogic|Profiler|EnumFacing|ForgeDirection)\.", ""),
    ("P12", "Commands", r"^(ICommand\w*|CommandBase|CommandHandler)\.", ""),
    ("P13", "FML and Forge plumbing (loading, registries, events, crash, reflection targets)", r"^(FMLCommonHandler|ProgressManager|FMLClientHandler|GameData|FMLControlledNamespacedRegistry|EntityRegistry|LoadController|EventBus|ASMEventHandler|RenderingRegistry|FMLModContainer|ForgeVersion|ForgeModContainer|DummyModContainer|FMLLaunchHandler|LaunchClassLoader|FMLDeobfuscatingRemapper|IModGuiFactory|IFMLLoadingPlugin|OreDictionary|ICrashCallable|IEarlyMixinLoader|ILateMixinLoader|GL11Guard|LanguageRegistry|GameRegistry|NBT\w*|ObfuscationReflectionHelper|ReflectionHelper)\b", ""),
    ("P15", "Other mods' API interfaces the layer does not call (Waila, Forestry, MineTweaker, ...)", r"^$never$", ""),
    ("P16", "Reflection onto members the shim lacks or only fakes", r"^$never$", ""),
    ("P14", "Other", r".*", ""),
]
_COMPILED = [(i, t, re.compile(rx), kinds) for i, t, rx, kinds in PACKAGES]
HOST_ROOTS = ("net/minecraft/", "net/minecraftforge/", "cpw/mods/fml/", "org/lwjgl/", "launchwrapper/", "net/minecraft/launchwrapper/", "java/", "javax/", "paulscode/", "io/netty/", "com/mojang/", "scala/", "com/google/", "org/apache/")


def simple(member):
    """'v1_7_10:net/minecraft/entity/Entity.canTriggerWalking()Z' -> 'Entity.canTriggerWalking' (fields: 'Class.field')."""
    m = member.split(":", 1)[-1]
    m = re.sub(r"  \[.*$", "", m)
    head = re.split(r"[(\[ ]", m, maxsplit=1)[0]
    head = head.split(":")[0]
    cls, _, name = head.rpartition(".")
    cls = cls.rsplit("/", 1)[-1]
    name = name.split("|")[0].replace("mcc$get$", "").replace("mcc$set$", "")
    return f"{cls.rsplit('$', 1)[-1] if '$' in cls and not cls.endswith('$') else cls}.{name}"


def package_of(member, kind=""):
    key = simple(member)
    if kind.startswith("reflection-"):
        return "P16"
    if "codechicken/nei" in member or "mezz/jei" in member:
        return "P10"
    field = kind in FIELD_KINDS
    for pid, _, rx, kinds in _COMPILED:
        if pid == "P14" or kinds == "f" and not field or kinds == "m" and field:
            continue
        if rx.search(key):
            return pid
    path = member.split(":", 1)[-1]
    if not path.startswith(HOST_ROOTS) and not path.startswith(("legacyconnector",)):
        return "P15"
    return "P14"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("inputs", nargs="+")
    ap.add_argument("--md")
    ap.add_argument("--top", type=int, default=8)
    a = ap.parse_args()
    per = {}
    for spec in a.inputs:
        ver, _, files = spec.partition("=")
        mods = audit_report.load(files.split(","))
        per[ver] = (mods, audit_report.rank(mods))
    titles = {i: t for i, t, *_ in PACKAGES}
    agg = collections.defaultdict(lambda: collections.defaultdict(lambda: collections.defaultdict(lambda: [set(), 0, set()])))
    for ver, (mods, rows) in per.items():
        for kind, member, names, sites, _ in rows:
            if kind in ("field-write-self-read", "override-shim-only"):
                continue
            pid = package_of(member, kind)
            e = agg[pid][ver][(simple(member), kind)]
            e[0].update(names)
            e[1] += sites
            e[2].add(member)
    out = []
    order = sorted(agg, key=lambda p: -sum(len(set().union(*[e[0] for e in v.values()])) for v in agg[p].values()))
    for pid in order:
        out.append(f"## {pid} {titles[pid]}\n")
        for ver in per:
            ents = agg[pid].get(ver)
            if not ents:
                continue
            allmods = set().union(*[e[0] for e in ents.values()])
            out.append(f"**{ver}**: {len(ents)} members, {len(allmods)} distinct mods, {sum(e[1] for e in ents.values())} sites\n")
            out.append("| Member | Kind | Mods | Sites | Example mods |\n|---|---|---:|---:|---|")
            for (name, kind), e in sorted(ents.items(), key=lambda kv: (-len(kv[1][0]), -kv[1][1]))[: a.top]:
                out.append(f"| `{name}` | {kind} | {len(e[0])} | {e[1]} | {', '.join(sorted(e[0])[:3])} |")
            out.append("")
    text = "\n".join(out)
    if a.md:
        pathlib.Path(a.md).write_text(text, encoding="utf-8")
    else:
        print(text)


if __name__ == "__main__":
    main()
