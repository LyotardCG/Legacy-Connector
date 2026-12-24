package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_20_1.net.minecraftforge.registries.MissingMappingsEvent;
import legacyconnector.v1_20_1.net.minecraftforge.registries.RegistryManager;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.20.1's missing-mappings step. Forge kept a snapshot of every registry's names in {@code level.dat} ({@code fml} / {@code Registries}); opening a
 * world whose snapshot names entries the game no longer has posted {@link MissingMappingsEvent} per registry, and each {@code remap} became a registry alias
 * (saved with the snapshot, so chunks written before the rename keep reading the new entry). NeoForge 1.21.1 keeps no snapshot and has no event: mods
 * that renamed or merged blocks, items, fluids or block entities between versions lost those entries in old worlds (they read as air or nothing).
 *
 * <p>Here, on opening a world: the snapshot in {@code level.dat} (Forge's own, for a world first played on Forge, or the one this class writes) is read;
 * its saved aliases are applied; the names the running registries lack are posted as the event on the game bus; remaps become NeoForge registry aliases
 * ({@code IRegistryExtension.addAlias}), which every lookup by name follows. On saving: the names of the translated mods' namespaces and the aliases are
 * written back in Forge's format. Aliases are taken off again when the server stops, so the next world starts from its own save.</p>
 *
 * <p>Differences: {@code fail()} is logged as an error and the world still opens (Forge refused to load it); names left unhandled are logged as a warning
 * (Forge offered to continue on a screen). Only the translated mods' namespaces are written to the snapshot (Forge wrote every registry).</p>
 */
public final class MissingMappings1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MissingMappings");
    public static final String FML = "fml";
    public static final String REGISTRIES = "Registries";
    private static final Set<String> GAME_NAMESPACES = Set.of("minecraft", "forge", "neoforge");

    /** Aliases this class put into registries for the open world, taken off when it closes. */
    private static final Map<Registry<?>, Set<ResourceLocation>> ADDED = new IdentityHashMap<>();
    /** The open world's aliases (applied from its save and made by remaps), written back with the snapshot. */
    private static final Map<ResourceLocation, Map<ResourceLocation, ResourceLocation>> ALIASES = new LinkedHashMap<>();
    /** Names (with ids) of the translated mods' namespaces per registry; built once (built-in registries are frozen after mod loading). */
    private static volatile Map<ResourceLocation, ListTag> names;

    private MissingMappings1201() {
    }

    /** {@code CommonHooks.readAdditionalLevelSaveData}: the world's {@code level.dat} root, read before any chunk loads. */
    public static void onLevelRead(CompoundTag root) {
        if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active()) return;
        try {
            clear();
            apply(root.getCompound(FML).getCompound(REGISTRIES), event -> {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                // Forge 1.16.5-1.18.2 mods: the same names as RegistryEvent.MissingMappings on their own buses, before the remaps are read
                org.kylepitcock.legacyconnector.v1_18_2.migrate.MissingMappings1182.post(event, org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds());
            });
        } catch (Throwable t) {
            LOG.error("Reading the registry snapshot of the world failed; missing entries are not remapped", t);
        }
    }

    /** {@code CommonHooks.writeAdditionalLevelSaveData}: adds the snapshot to the {@code fml} compound NeoForge just wrote. */
    public static void onLevelWrite(CompoundTag root) {
        if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active()) return;
        try {
            if (!root.contains(FML, Tag.TAG_COMPOUND)) root.put(FML, new CompoundTag());
            root.getCompound(FML).put(REGISTRIES, snapshot(org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds()));
        } catch (Throwable t) {
            LOG.error("Writing the registry snapshot of the world failed", t);
        }
    }

    /** The server stopped: the world's aliases come off the registries. */
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        clear();
    }

    /** Applies a snapshot ({@code Registries} compound): saved aliases, then one event per registry with names the game lacks, then the remaps. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void apply(CompoundTag registries, Consumer<MissingMappingsEvent> post) {
        for (String registryName : registries.getAllKeys()) {
            ResourceLocation rn = ResourceLocation.tryParse(registryName);
            Registry<Object> registry = rn == null ? null : (Registry<Object>) BuiltInRegistries.REGISTRY.get(rn);
            if (registry == null) continue;
            CompoundTag data = registries.getCompound(registryName);
            ListTag aliases = data.getList("aliases", Tag.TAG_COMPOUND);
            for (int i = 0; i < aliases.size(); i++) {
                CompoundTag a = aliases.getCompound(i);
                ResourceLocation from = ResourceLocation.tryParse(a.getString("K"));
                ResourceLocation to = ResourceLocation.tryParse(a.getString("V"));
                if (from != null && to != null) alias(rn, registry, from, to);
            }
            IForgeRegistry<Object> forge = RegistryManager.ACTIVE.getRegistry(rn);
            List<MissingMappingsEvent.Mapping<?>> missing = new ArrayList<>();
            ListTag ids = data.getList("ids", Tag.TAG_COMPOUND);
            for (int i = 0; i < ids.size(); i++) {
                CompoundTag e = ids.getCompound(i);
                ResourceLocation key = ResourceLocation.tryParse(e.getString("K"));
                if (key == null || registry.containsKey(registry.resolve(key))) continue;
                missing.add(new MissingMappingsEvent.Mapping<>(forge, registry, key, e.getInt("V")));
            }
            if (missing.isEmpty()) continue;
            missing.sort(null);
            try {
                post.accept(new MissingMappingsEvent((ResourceKey) ResourceKey.createRegistryKey(rn), forge, missing));
            } catch (Throwable t) {
                LOG.error("A listener of the missing entries of {} failed", rn, t);
            }
            int remapped = 0;
            List<ResourceLocation> failed = new ArrayList<>();
            List<ResourceLocation> left = new ArrayList<>();
            for (MissingMappingsEvent.Mapping<?> m : missing) {
                switch (m.getAction()) {
                    case REMAP -> {
                        ResourceLocation to = registry.getKey(m.getTarget());
                        if (to != null && alias(rn, registry, m.getKey(), to)) remapped++;
                    }
                    case FAIL -> failed.add(m.getKey());
                    // the game's own renames between versions are its data fixers' work, not a mod's
                    case DEFAULT, WARN -> {
                        if (!GAME_NAMESPACES.contains(m.getKey().getNamespace())) left.add(m.getKey());
                    }
                    case IGNORE -> {
                    }
                }
            }
            LOG.info("World registry snapshot: {} name(s) of {} are gone, {} remapped by their mods", missing.size(), rn, remapped);
            if (!left.isEmpty()) LOG.warn("Entries of {} missing from this world's mods (they load as nothing): {}", rn, sample(left));
            if (!failed.isEmpty()) LOG.error("Mods asked to refuse this world for missing entries of {} (it opens anyway): {}", rn, sample(failed));
        }
    }

    /** The snapshot to save: per registry the names of the given namespaces (with their ids) and the world's aliases. */
    public static CompoundTag snapshot(Set<String> namespaces) {
        Map<ResourceLocation, ListTag> n = names;
        if (n == null) names = n = collectNames(namespaces);
        CompoundTag out = new CompoundTag();
        Set<ResourceLocation> regs = new java.util.LinkedHashSet<>(n.keySet());
        regs.addAll(ALIASES.keySet());
        for (ResourceLocation rn : regs) {
            CompoundTag data = new CompoundTag();
            ListTag ids = n.get(rn);
            data.put("ids", ids == null ? new ListTag() : ids); // only written to disk, never changed
            ListTag aliases = new ListTag();
            for (Map.Entry<ResourceLocation, ResourceLocation> a : ALIASES.getOrDefault(rn, Map.of()).entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putString("K", a.getKey().toString());
                t.putString("V", a.getValue().toString());
                aliases.add(t);
            }
            data.put("aliases", aliases);
            out.put(rn.toString(), data);
        }
        return out;
    }

    /** Takes the open world's aliases off the registries. */
    public static void clear() {
        synchronized (ADDED) {
            for (Map.Entry<Registry<?>, Set<ResourceLocation>> e : ADDED.entrySet()) {
                Map<ResourceLocation, ResourceLocation> map = aliasMap(e.getKey());
                if (map != null) e.getValue().forEach(map::remove);
            }
            ADDED.clear();
            ALIASES.clear();
        }
    }

    /** For tests: forget the collected names. */
    static void resetNames() {
        names = null;
    }

    private static boolean alias(ResourceLocation rn, Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        if (from.equals(to)) return false;
        synchronized (ADDED) {
            ALIASES.computeIfAbsent(rn, k -> new LinkedHashMap<>()).put(from, to);
            Map<ResourceLocation, ResourceLocation> map = aliasMap(registry);
            boolean had = map != null && map.containsKey(from);
            try {
                registry.addAlias(from, to);
            } catch (IllegalArgumentException e) {
                LOG.debug("Alias {} -> {} of {} not added: {}", from, to, rn, e.getMessage());
                return false;
            }
            if (!had) ADDED.computeIfAbsent(registry, k -> new HashSet<>()).add(from);
            return true;
        }
    }

    private static Map<ResourceLocation, ListTag> collectNames(Set<String> namespaces) {
        Map<ResourceLocation, ListTag> out = new LinkedHashMap<>();
        for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
            ListTag ids = collect(registry, namespaces);
            if (!ids.isEmpty()) out.put(registry.key().location(), ids);
        }
        return out;
    }

    private static <T> ListTag collect(Registry<T> registry, Set<String> namespaces) {
        ListTag ids = new ListTag();
        for (ResourceLocation key : registry.keySet()) {
            if (!namespaces.contains(key.getNamespace())) continue;
            CompoundTag e = new CompoundTag();
            e.putString("K", key.toString());
            e.putInt("V", registry.getId(key));
            ids.add(e);
        }
        return ids;
    }

    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, ResourceLocation> aliasMap(Registry<?> registry) {
        if (registry instanceof org.kylepitcock.legacyconnector.mixin.BaseMappedRegistryAliasesAccessor a) return a.legacyconnector$aliases();
        try {
            var f = net.neoforged.neoforge.registries.BaseMappedRegistry.class.getDeclaredField("aliases");
            f.setAccessible(true);
            return (Map<ResourceLocation, ResourceLocation>) f.get(registry);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static String sample(List<ResourceLocation> keys) {
        return keys.size() <= 12 ? keys.toString() : keys.subList(0, 12) + " and " + (keys.size() - 12) + " more";
    }
}
