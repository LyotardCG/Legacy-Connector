package org.kylepitcock.legacyconnector.forge.compat;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

/** NeoForge 1.21 keeps aliases on the vanilla registry ({@code Registry.addAlias/resolve}); Forge 1.20.1 keeps them on the ForgeRegistry behind it. */
public final class RegistryAliases {
    private RegistryAliases() {}

    private static ForgeRegistry<?> forge(Registry<?> registry) {
        return RegistryManager.ACTIVE.getRegistry(registry.key().location());
    }

    /** Old id -> new id. A registry Forge does not manage (no ForgeRegistry) takes no alias. */
    public static void add(Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        ForgeRegistry<?> forge = forge(registry);
        if (forge == null) throw new IllegalStateException("not a Forge registry: " + registry.key());
        forge.addAlias(from, to);
    }

    /** The id an alias chain ends at, or {@code id} itself. */
    public static ResourceLocation resolve(Registry<?> registry, ResourceLocation id) {
        ForgeRegistry<?> forge = forge(registry);
        return forge == null ? id : resolve(forge, id);
    }

    private static ResourceLocation resolve(ForgeRegistry<?> forge, ResourceLocation id) {
        ResourceLocation now = id;
        for (int i = 0; i < 32; i++) { // the same loop guard as the registry's own lookups
            var next = forge.aliases.get(now);
            if (next == null || next.equals(now)) return now;
            now = next;
        }
        return now;
    }

    /**
     * A world's registry snapshot names what this version renamed (ids a former build derived): each such name is remapped to its alias's target,
     * so Forge neither reports it missing nor drops its number. Names without an alias stay with Forge and the mods.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void remapMissing(net.minecraftforge.registries.MissingMappingsEvent event) {
        ForgeRegistry<?> active = RegistryManager.ACTIVE.getRegistry(event.getKey().location());
        if (active == null) return;
        for (net.minecraftforge.registries.MissingMappingsEvent.Mapping mapping : (java.util.List<net.minecraftforge.registries.MissingMappingsEvent.Mapping>) event.getAllMappings((net.minecraft.resources.ResourceKey) event.getKey())) {
            ResourceLocation now = resolve(active, mapping.getKey());
            if (!now.equals(mapping.getKey()) && active.containsKey(now)) mapping.remap(active.getValue(now));
        }
    }

    /**
     * A server's registries as this client names them. Some legacy subtypes get their id from a name their mod gives only on one side or only
     * after a first start (core/LearnedNames), so two installs of the same mods can disagree ({@code twilightforest:spawn_12} there,
     * {@code spawn_hydra} here) and Forge refused the connection. Both sides alias the subtype's derived id ({@code tfspawnegg_12}) to the
     * name they use, and the snapshot carries the server's aliases: that id pairs them. Only the numbers matter afterwards.
     */
    public static java.util.Map<ResourceLocation, ForgeRegistry.Snapshot> localNames(java.util.Map<ResourceLocation, ForgeRegistry.Snapshot> remote) {
        remote.forEach((registry, snapshot) -> {
            ForgeRegistry<?> here = RegistryManager.ACTIVE.getRegistry(registry);
            if (here == null) return;
            var names = pair(snapshot.ids.keySet(), snapshot.aliases, here::getKeys, id -> resolve(here, id));
            // all taken out before any goes in: one's new name can be another's old one
            var numbers = new java.util.HashMap<ResourceLocation, Integer>();
            names.forEach((theirs, ours) -> numbers.put(ours, snapshot.ids.removeInt(theirs)));
            numbers.forEach((ours, number) -> snapshot.ids.put(ours, number.intValue()));
            names.forEach((theirs, ours) -> {
                String owner = snapshot.overrides.remove(theirs);
                if (owner != null) snapshot.overrides.put(ours, owner);
            });
            if (!names.isEmpty()) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Names").info("{}: {} legacy id(s) of the server have another name here", registry, names.size());
        });
        return remote;
    }

    /** The server's ids this side does not have, to the id the same content has here; an id nothing pairs is left out. */
    static java.util.Map<ResourceLocation, ResourceLocation> pair(java.util.Set<ResourceLocation> theirIds, java.util.Map<ResourceLocation, ResourceLocation> theirAliases,
            java.util.function.Supplier<java.util.Set<ResourceLocation>> ourIds, java.util.function.UnaryOperator<ResourceLocation> ours) {
        var here = ourIds.get();
        var out = new java.util.HashMap<ResourceLocation, ResourceLocation>();
        var used = new java.util.HashSet<ResourceLocation>();
        // theirs is a derived id that this side only knows as an alias
        for (ResourceLocation id : theirIds) {
            ResourceLocation now = ours.apply(id);
            if (!here.contains(id) && here.contains(now) && used.add(now)) out.put(id, now);
        }
        theirAliases.forEach((derived, theirName) -> {
            if (!theirIds.contains(theirName) || out.containsKey(theirName)) return;
            ResourceLocation now = ours.apply(derived);
            // a name both sides have can still be different subtypes ("spawn_2"): the derived id decides
            if (!now.equals(theirName) && here.contains(now) && (!here.contains(theirName) || !now.equals(derived)) && used.add(now)) out.put(theirName, now);
        });
        // a pairing onto a name another of the server's entries keeps would drop that entry
        while (out.entrySet().removeIf(e -> theirIds.contains(e.getValue()) && !out.containsKey(e.getValue()))) { }
        return out;
    }
}
