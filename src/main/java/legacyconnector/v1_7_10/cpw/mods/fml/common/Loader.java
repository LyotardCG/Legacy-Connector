package legacyconnector.v1_7_10.cpw.mods.fml.common;

import org.kylebeep.legacyconnector.core.flags.Flags;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710;

public class Loader {
    public static final String MC_VERSION = "1.7.10";
    private static final Loader INSTANCE = new Loader();
    /** Read reflectively by mods that show it (Custom Main Menu's #mcpversion#). */
    /** FML's game directory field; mods (CodeChickenCore's CommonUtils.getMinecraftDir) read it by reflection. */
    private static final File minecraftDir = FMLPaths.GAMEDIR.get().toFile();
    private static String mcpversion = "9.05";

    public String getFMLVersionString() {
        return "7.10.99.99";
    }

    /**
     * FML 1.5.2 {@code getCrashInformation()}: the "FML" section of a crash report, one line per mod with its id, name and version (the original listed the mod
     * states too). Empty before the mods are known, as FML answered before its setup.
     */
    public String getCrashInformation() {
        StringBuilder out = new StringBuilder();
        for (ModContainer mod : getIndexedModList().values()) {
            if (out.length() > 0) out.append('\n');
            out.append('\t').append(mod.getModId()).append(' ').append(mod.getName()).append(' ').append(mod.getVersion());
        }
        return out.toString();
    }

    /** FML's private game directory field; CodeChickenCore reads it reflectively (CommonUtils.getMinecraftDir). */

    public static Loader instance() {
        return INSTANCE;
    }

    /**
     * True for legacy mods (by legacy id), for platform ids legacy code probes for, and for modern NeoForge mods
     * whose id equals the normalized legacy id (so {@code isModLoaded("Baubles")} finds a modern "baubles").
     */
    /** Mod containers of legacy coremods (FML registered them as mods; mods check their ids). */
    private static final List<ModContainer> MCC$CORE_CONTAINERS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static volatile LoaderState mcc$state = LoaderState.LOADING;

    /** Lifecycle buses of coremod containers that registered handlers (Binnie Patcher registers ore dictionary entries this way). */
    private static final List<com.google.common.eventbus.EventBus> MCC$CORE_BUSES = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final java.util.Set<com.google.common.eventbus.EventBus> MCC$LATE_BUSES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static {
        MCC$CORE_BUSES.add(LoadController.mcc$master());
        MCC$LATE_BUSES.add(LoadController.mcc$master());
    }
    /** FML's load controller (mods reach the lifecycle bus through it by reflection). */
    private final LoadController modController = new LoadController();

    public static void mcc$registerCoreModBus(ModContainer container) {
        try {
            com.google.common.eventbus.EventBus bus = new com.google.common.eventbus.EventBus(container.getModId());
            if (container.registerBus(bus, new LoadController())) {
                MCC$CORE_BUSES.add(bus);
                var after = container.getDependencies();
                if (after != null && !after.isEmpty()) MCC$LATE_BUSES.add(bus);
            }
        } catch (RuntimeException | LinkageError e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/CoreMods").warn("Coremod container {} could not register its event bus: {}", container.getModId(), e.toString());
        }
    }

    public static void mcc$postToCoreModBuses(Object event) {
        mcc$postToCoreModBuses(event, false);
        mcc$postToCoreModBuses(event, true);
    }

    /** {@code afterMods}: what hears an event after the mods did (listeners on FML's own bus, containers that ask to be sorted after a mod), else the other containers. */
    public static void mcc$postToCoreModBuses(Object event, boolean afterMods) {
        for (com.google.common.eventbus.EventBus bus : MCC$CORE_BUSES) {
            if (MCC$LATE_BUSES.contains(bus) != afterMods) continue;
            try {
                bus.post(event);
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/CoreMods").warn("A coremod container failed handling {}: {}", event.getClass().getSimpleName(), e.toString());
            }
        }
    }

    /** The coremods' containers. */
    public static List<ModContainer> mcc$coreContainers() {
        return java.util.Collections.unmodifiableList(MCC$CORE_CONTAINERS);
    }

    public static void mcc$addCoreModContainer(ModContainer container) {
        if (container != null && container.getModId() != null) MCC$CORE_CONTAINERS.add(container);
    }

    public static boolean mcc$isLoading() {
        return mcc$state.ordinal() >= LoaderState.CONSTRUCTING.ordinal() && mcc$state.ordinal() <= LoaderState.POSTINITIALIZATION.ordinal();
    }

    public static void mcc$setState(LoaderState state) {
        mcc$state = state;
    }

    /**
     * Mods find an API through its package ({@code Package.getPackage(name).getAnnotation(API.class)}), which only exists
     * once a class of the package has loaded; the API's owner had usually loaded it by then in 1.7.10. Loading every
     * API package-info first makes the check independent of the order mods load in.
     */
    private static volatile boolean mcc$apiPackagesLoaded;

    public static void mcc$loadApiPackages(ClassLoader loader) {
        if (mcc$apiPackagesLoaded) return;
        mcc$apiPackagesLoaded = true;
        for (String pkg : Flags.LEGACY_API_PACKAGES.get("").split(",")) {
            if (pkg.isEmpty()) continue;
            try {
                Class.forName(pkg + ".package-info", false, loader);
            } catch (ClassNotFoundException | LinkageError ignored) {
                // a stripped or absent package-info: the API is checked by mod id only
            }
        }
    }

    public static boolean isModLoaded(String modname) {
        if (modname == null) return false;
        for (ModContainer c : MCC$CORE_CONTAINERS) if (modname.equals(c.getModId())) return true;
        String lower = modname.toLowerCase(Locale.ROOT);
        if (lower.equals("forge") || lower.equals("fml") || lower.equals("mcp") || lower.equals("minecraft")) return true;
        // a declared version bridge: a hosted release of the mod for another version answers this version's add-ons (by data)
        if (org.kylebeep.legacyconnector.core.crossversion.VersionBridges.loaded("1.7.10", modname)) return true;
        // a mod of the same name for another legacy version is not this one (its integration would crash on it), unless its API is the same there:
        // then every call links through the cross-version bridge
        if (LegacyMods.onlyOtherVersions(modname, "1.7.10")) return LegacyMods.crossVersionLinkable(modname, "1.7.10");
        var record = LegacyMods.byLegacyId(modname);
        if (record != null) {
            // a mod that crashed while constructing or in preInit is disabled and its content hidden: other mods' integration must skip it, as
            // it would for an absent mod (its blocks and items are null); one that stopped later is partly loaded and still counts
            return !org.kylebeep.legacyconnector.core.LegacyLifecycle.hasFailed(record)
                    || org.kylebeep.legacyconnector.core.LegacyLifecycle.isPartlyLoaded(record);
        }
        if (LegacyMods.presentOnDisk(modname, "1.7.10")) return true;
        // Legacy libraries replaced by a modern mod (LibraryBridges in the loader) count as loaded.
        for (String bridged : LegacyMods.bridgedIds("1.7.10")) {
            if (!bridged.isEmpty() && bridged.equalsIgnoreCase(modname)) return true;
        }
        // A modern mod of the same id is not the legacy one: legacy integrations call the legacy API (ChromatiCraft registered its
        // Forestry bee frame for ATM10's modern Forestry and failed on the missing forestry.api classes). Bridged APIs are above.
        // Last: a loaded mod's display name, which FML never matched (see ModDisplayNames: the layer deliberately differs here).
        String byName = mcc$idForDisplayName(modname);
        if (byName != null && !byName.equals(modname)) {
            var active = LegacyModContainer1710.active();
            org.kylebeep.legacyconnector.v1_7_10.bridge.ModDisplayNames.logMatch(active == null ? null : active.getModId(), modname, byName);
            return isModLoaded(byName);
        }
        return false;
    }

    /** Display name -> mod id of the mods hosted on this shim and the coremods' containers, rebuilt when that set changes. */
    private static volatile Map<String, String> mcc$namesIndex = Map.of();
    private static volatile long mcc$namesStamp = -1L;

    /**
     * The mod id of the one loaded mod (hosted on this shim, or a coremod's container) whose display name is exactly {@code name}; null when
     * none or several carry it. O(1) once the mods are constructed (mods look up thousands of absent names).
     */
    private static String mcc$idForDisplayName(String name) {
        // the containers appear while the mods are constructed: until then the index is rebuilt on each call, afterwards once per state
        LoaderState state = mcc$state;
        long stamp = ((long) state.ordinal() << 32) | MCC$CORE_CONTAINERS.size();
        Map<String, String> index = mcc$namesIndex;
        if (stamp != mcc$namesStamp || state.ordinal() <= LoaderState.CONSTRUCTING.ordinal()) {
            Map<String, String> idToName = new LinkedHashMap<>();
            for (LegacyModRecord r : LegacyMods.ordered()) {
                if (r.platformData instanceof LegacyModContainer1710) idToName.putIfAbsent(r.legacyId, r.name());
            }
            for (ModContainer c : MCC$CORE_CONTAINERS) if (c.getModId() != null) idToName.putIfAbsent(c.getModId(), c.getName());
            index = org.kylebeep.legacyconnector.v1_7_10.bridge.ModDisplayNames.index(idToName);
            mcc$namesIndex = index;
            mcc$namesStamp = stamp;
        }
        // an id match was answered by the checks before isModLoaded's fallback: only a display-name match counts here
        String id = org.kylebeep.legacyconnector.v1_7_10.bridge.ModDisplayNames.resolve(name, java.util.Set.of(), index);
        return id == null || id.equalsIgnoreCase(name) ? null : id;
    }

    /** Minecraft's entry in the mod list. */
    public MinecraftDummyContainer getMinecraftModContainer() {
        return (MinecraftDummyContainer) pseudo("Minecraft");
    }

    private static volatile ModClassLoader mcc$modClassLoader;

    /** The class loader of the legacy mods (mods load each other's classes by name through it). */
    public ClassLoader getModClassLoader() {
        if (mcc$modClassLoader == null) {
            synchronized (Loader.class) {
                if (mcc$modClassLoader == null) mcc$modClassLoader = new ModClassLoader(Loader.class.getClassLoader());
            }
        }
        return mcc$modClassLoader;
    }

    public File getConfigDir() {
        return FMLPaths.CONFIGDIR.get().toFile();
    }

    public List<ModContainer> getModList() {
        return new ArrayList<>(getIndexedModList().values());
    }

    public List<ModContainer> getActiveModList() {
        return getModList();
    }

    private static final Map<String, ModContainer> PSEUDO = new java.util.concurrent.ConcurrentHashMap<>();

    /** The containers of declared version bridges, by the old release's mod id. */
    private static final Map<String, ModContainer> MCC$BRIDGED = new java.util.concurrent.ConcurrentHashMap<>();

    private static ModContainer mcc$container(String id, String name, String version) {
        ModMetadata md = new ModMetadata();
        md.modId = id;
        md.name = name;
        md.version = version;
        DummyModContainer c = new DummyModContainer(md);
        c.mcc$source = new java.io.File(id.equals("Minecraft") ? "minecraft.jar" : "minecraftforge-universal.jar");
        return c;
    }

    private static ModContainer pseudo(String id) {
        return PSEUDO.computeIfAbsent(id, k -> {
            if (k.equals("Minecraft")) return new MinecraftDummyContainer(MC_VERSION);
            return mcc$container(k, k, switch (k) {
                case "Forge" -> "10.13.4.1614";
                case "FML" -> "7.10.99.99";
                case "mcp" -> "9.05";
                case "Minecraft" -> "1.7.10";
                default -> {
                    var record = LegacyMods.byLegacyId(k);
                    yield record == null || record.modVersion() == null || record.modVersion().isBlank() ? "1.0.0" : record.modVersion();
                }
            });
        });
    }

    /** Mod container -> the mod's instance (FML's registry of {@code @Mod} objects). */
    /** 1.4.7: the same pairs the other way round, mod instance to container. */
    public com.google.common.collect.BiMap<Object, ModContainer> getReversedModObjectList() {
        return getModObjectList().inverse();
    }

    public com.google.common.collect.BiMap<ModContainer, Object> getModObjectList() {
        com.google.common.collect.BiMap<ModContainer, Object> map = com.google.common.collect.HashBiMap.create();
        for (ModContainer c : getModList()) {
            Object mod = c.getMod();
            if (mod != null && !map.containsValue(mod)) map.put(c, mod);
        }
        return map;
    }

    /** The indexed mod list: every id {@link #isModLoaded} says yes to has a container (any case; mods of another legacy version whose API links too). */
    private static final class IdMap extends LinkedHashMap<String, ModContainer> {
        @Override
        public ModContainer get(Object key) {
            ModContainer c = super.get(key);
            if (c != null || !(key instanceof String s)) return c;
            for (var e : entrySet()) if (e.getKey().equalsIgnoreCase(s)) return e.getValue();
            if (!isModLoaded(s)) return null;
            // a display name isModLoaded accepted: the named mod's own container
            String byName = mcc$idForDisplayName(s);
            ModContainer named = byName == null ? null : super.get(byName);
            return named != null ? named : pseudo(s);
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }
    }

    public Map<String, ModContainer> getIndexedModList() {
        Map<String, ModContainer> out = new IdMap();
        for (LegacyModRecord r : LegacyMods.ordered()) {
            if (r.platformData instanceof LegacyModContainer1710 c) out.put(r.legacyId, c);
        }
        for (ModContainer c : MCC$CORE_CONTAINERS) out.putIfAbsent(c.getModId(), c);
        // Forge itself and the libraries bridged to modern mods are "mods" too (mods read their versions).
        for (String id : new String[] {"Forge", "FML", "mcp", "Minecraft"}) out.computeIfAbsent(id, Loader::pseudo);
        for (String bridged : LegacyMods.bridgedIds("1.7.10")) {
            if (!bridged.isEmpty()) out.computeIfAbsent(bridged, Loader::pseudo);
        }
        // a declared version bridge answers for the old release of its mod, so it is in the list as that release was
        for (var bridge : org.kylebeep.legacyconnector.core.crossversion.VersionBridges.active("1.7.10")) {
            out.put(bridge.legacyId(), MCC$BRIDGED.computeIfAbsent(bridge.legacyId(), id -> mcc$container(id, bridge.legacyName(), bridge.legacyVersion())));
        }
        // While the coremods run (before any mod container exists) isModLoaded already answers true for the legacy mods found on disk:
        // the index must hold an entry for each, or code that tests isModLoaded and then reads the container dereferences null.
        for (String present : LegacyMods.presentIdsOnDisk("1.7.10")) out.computeIfAbsent(present, Loader::pseudo);
        ModMetadata.mcc$linkFamilies(out);
        return out;
    }

    public ModContainer activeModContainer() {
        ModContainer active = LegacyModContainer1710.active();
        return active != null ? active : mcc$otherVersionActive();
    }

    private static final java.util.Map<org.kylebeep.legacyconnector.core.LegacyModRecord, ModContainer> MCC_OTHER_VERSION =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * No 1.7.10 mod is active, but a legacy mod of another version is in its lifecycle step (a 1.12.2 add-on whose preInit starts the API of
     * a hosted 1.7.10 mod): Forge answered the mod that ran the code, so the 1.7.10 view of it is answered (its id, name and version).
     */
    private static ModContainer mcc$otherVersionActive() {
        var running = org.kylebeep.legacyconnector.core.LegacyLifecycle.activeOutside("1.7.10");
        if (running == null) return null;
        return MCC_OTHER_VERSION.computeIfAbsent(running, r -> {
            ModMetadata md = new ModMetadata();
            md.modId = r.legacyId;
            md.name = r.name();
            try {
                md.version = r.modVersion();
            } catch (RuntimeException e) {
                md.version = ""; // no version known: the answer must never throw into the code that asked (a static initializer)
            }
            return new DummyModContainer(md);
        });
    }

    public String getMCVersionString() {
        return "Minecraft " + MC_VERSION;
    }

    public String getMCPVersionString() {
        return "MCP 9.05";
    }

    public boolean hasReachedState(LoaderState state) {
        return mcc$state.ordinal() >= state.ordinal() && mcc$state != LoaderState.ERRORED;
    }

    public boolean isInState(LoaderState state) {
        return mcc$state == state;
    }

    public LoaderState getLoaderState() {
        return mcc$state;
    }

    /**
     * The state a mod is in. The layer's own containers (coremods, mods of other versions or of the pack) go through no legacy lifecycle: they are AVAILABLE,
     * FML's answer for a mod it has no state of.
     */
    public LoaderState.ModState getModState(ModContainer mod) {
        return new LoadController().getModState(mod);
    }
}
