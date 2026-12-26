package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.Lifecycle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ReflectiveFields1201;

/** A 1.16 mod puts its data loader at a position of the resource manager's list while the reload event is posted (Abnormals Core: before the advancements). */
class ReloadOrder1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Not frozen registry by registry: that fails on a block another test made without registering it. */
    private static final class Access extends RegistryAccess.ImmutableRegistryAccess implements RegistryAccess.Frozen {
        Access(Map<? extends ResourceKey<? extends Registry<?>>, ? extends Registry<?>> all) {
            super(all);
        }
    }

    /** The game's registries, the ones read from data packs empty: enough for the commands to be built. */
    private static RegistryAccess.Frozen registries() {
        Map<ResourceKey<? extends Registry<?>>, Registry<?>> all = new HashMap<>();
        for (Registry<?> r : BuiltInRegistries.REGISTRY) all.put(r.key(), r);
        for (var data : RegistryDataLoader.WORLDGEN_REGISTRIES) all.put(data.key(), new MappedRegistry<>(data.key(), Lifecycle.stable()).freeze());
        return new Access(all);
    }

    @Test
    void aLoaderPutBeforeTheAdvancementsRunsThere() throws ReflectiveOperationException {
        var ctor = ReloadableServerResources.class.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        var resources = (ReloadableServerResources) ctor.newInstance(registries(), FeatureFlags.DEFAULT_FLAGS, Commands.CommandSelection.DEDICATED, 2);
        var event = new AddReloadListenerEvent(resources, RegistryAccess.EMPTY);
        PreparableReloadListener early = (ResourceManagerReloadListener) m -> {}, late = (ResourceManagerReloadListener) m -> {};
        event.addListener(late);
        // the event's field of 1.16.5, as the mod reads it
        var held = legacyconnector.v1_20_1.Early1201.classGetDeclaredField(AddReloadListenerEvent.class, "dataPackRegistries");
        var manager = (ReloadableResourceManager) ((ServerResources1165) legacyconnector.v1_20_1.Early1201.fieldGet(held, event)).getResourceManager();
        for (String field : List.of("listeners", "recentlyRegistered")) {
            @SuppressWarnings("unchecked")
            List<PreparableReloadListener> list = (List<PreparableReloadListener>) ReflectiveFields1201.getPrivateValue(ReloadableResourceManager.class, manager, field);
            list.add(4, early);
        }
        assertEquals(2, event.getListeners().size(), "registered once");
        List<PreparableReloadListener> run = new ArrayList<>(resources.listeners());
        int games = run.size();
        run.addAll(event.getListeners());
        List<PreparableReloadListener> ordered = ReloadOrder1165.order(run);
        assertEquals(games + 2, ordered.size());
        int at = ordered.indexOf(resources.getAdvancements());
        assertSame(event.getListeners().get(1), ordered.get(at - 1), "right before the advancements");
        assertSame(event.getListeners().get(0), ordered.get(ordered.size() - 1), "the others keep their place");
        // the next load, whose mods ask for nothing
        List<PreparableReloadListener> next = List.of(late);
        assertEquals(next, ReloadOrder1165.order(next));
    }
}
