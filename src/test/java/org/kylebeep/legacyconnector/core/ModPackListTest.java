package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import legacyconnector.v1_12_2.net.minecraft.client.resources.FallbackResourceManager;
import legacyconnector.v1_12_2.net.minecraft.client.resources.FileResourcePack;
import legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.FMLClientHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * FML's private {@code resourcePackList} holds the pack of every loaded mod before the first preInit. 1.12's resource manager cannot list files, so
 * mods (GeckoLib 3's model cache) take the list by reflection, then the open {@code ZipFile} of each jar's pack, and walk its entries.
 */
class ModPackListTest {
    @TempDir
    Path dir;

    private List<LegacyModRecord> all;
    private Map<String, LegacyModRecord> byId;
    private List<LegacyModRecord> allBefore;
    private Map<String, LegacyModRecord> byIdBefore;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void keep() throws Exception {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(Files.createTempDirectory("game"));
        all = (List<LegacyModRecord>) field(LegacyMods.class, "MODS").get(null);
        byId = (Map<String, LegacyModRecord>) field(LegacyMods.class, "BY_LEGACY_ID").get(null);
        allBefore = new ArrayList<>(all);
        byIdBefore = new HashMap<>(byId);
        all.clear();
        byId.clear();
    }

    @AfterEach
    void restore() {
        all.clear();
        all.addAll(allBefore);
        byId.clear();
        byId.putAll(byIdBefore);
    }

    private static Field field(Class<?> owner, String name) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private LegacyModRecord mod(String version, String id) throws Exception {
        Path jar = dir.resolve(id + ".jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (String name : new String[] {"assets/" + id + "/geo/thing.geo.json", "assets/" + id + "/textures/thing.png", "example/Main.class"}) {
                zip.putNextEntry(new ZipEntry(name));
                zip.write('{');
                zip.closeEntry();
            }
        }
        var meta = new JsonObject();
        meta.addProperty("modernId", id);
        meta.addProperty("name", id);
        meta.addProperty("version", "1.0");
        meta.addProperty("sourcePath", jar.toString());
        var record = new LegacyModRecord(version, id, "example.Main", null, null, meta);
        LegacyMods.add(record);
        return record;
    }

    /** The field of a type, as a mod looks for it when it does not know the obfuscated name. */
    private static Object byType(Class<?> owner, Class<?> type, Object of) throws Exception {
        for (Field f : owner.getDeclaredFields()) {
            if (f.getType() != type) continue;
            f.setAccessible(true);
            return f.get(of);
        }
        throw new NoSuchFieldException(type.getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aModFindsTheFilesOfEveryModThroughFmlsPackList() throws Exception {
        for (String id : new String[] {"packlista", "packlistb"}) {
            var record = mod("1.12.2", id);
            record.platformData = new org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122(record);
        }
        Field list = field(FMLClientHandler.class, "resourcePackList");
        Object before = list.get(FMLClientHandler.instance());
        list.set(FMLClientHandler.instance(), new ArrayList<IResourcePack>()); // there is no client here whose list it would share
        List<IResourcePack> packs = List.of();
        try {
            FMLClientHandler.mcc$addModPacks();
            FMLClientHandler.mcc$addModPacks();
            packs = List.copyOf((List<IResourcePack>) list.get(FMLClientHandler.instance()));
            assertEquals(2, packs.size(), "one pack per mod, once");
            List<String> found = new ArrayList<>();
            for (IResourcePack pack : packs) {
                assertTrue(FMLClientHandler.mcc$isModPack(pack));
                var zip = (ZipFile) byType(FileResourcePack.class, ZipFile.class, pack);
                assertNotNull(zip, "the jar is open already: the mod reads the field without calling the pack first");
                for (String domain : pack.getResourceDomains())
                    zip.stream().map(ZipEntry::getName).filter(n -> n.startsWith("assets/" + domain + "/geo/")).forEach(found::add);
            }
            assertEquals(Set.of("assets/packlista/geo/thing.geo.json", "assets/packlistb/geo/thing.geo.json"), Set.copyOf(found));
        } finally {
            list.set(FMLClientHandler.instance(), before);
            for (IResourcePack pack : packs) ((FileResourcePack) pack).close();
        }
    }

    @Test
    void aClosedPackReadsItsDomainsAgain() throws Exception {
        mod("1.12.2", "packlistc");
        var pack = new FileResourcePack(dir.resolve("packlistc.jar").toFile());
        assertEquals(Set.of("packlistc"), pack.getResourceDomains());
        pack.getResourceDomains().clear(); // the caller's own copy
        assertEquals(Set.of("packlistc"), pack.getResourceDomains());
        pack.close();
        Files.delete(dir.resolve("packlistc.jar"));
        assertEquals(Set.of(), pack.getResourceDomains());
        assertFalse(FMLClientHandler.mcc$isModPack(pack), "a pack a mod adds is served by the layer's lookups");
    }

    @Test
    void aModsOwnPackIsListedInItsDomainButNotServedThere() throws Exception {
        mod("1.12.2", "packlistd");
        var location = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("packlistd", "geo/thing.geo.json");
        try (var own = new FileResourcePack(dir.resolve("packlistd.jar").toFile()); var added = new FileResourcePack(dir.resolve("packlistd.jar").toFile())) {
            var manager = new FallbackResourceManager(new legacyconnector.v1_12_2.net.minecraft.client.resources.data.MetadataSerializer());
            manager.mcc$addServed(own);
            org.junit.jupiter.api.Assertions.assertThrows(java.io.FileNotFoundException.class, () -> manager.getResource(location));
            manager.addResourcePack(added);
            try (var in = manager.getResource(location).getInputStream()) {
                assertEquals('{', in.read());
            }
        }
    }

    @Test
    @SuppressWarnings("rawtypes")
    void the1710ListHoldsTheModsPacksToo() throws Exception {
        var record = mod("1.7.10", "packliste");
        record.platformData = new org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710(record);
        var handler = legacyconnector.v1_7_10.cpw.mods.fml.client.FMLClientHandler.instance();
        List list = (List) field(legacyconnector.v1_7_10.cpw.mods.fml.client.FMLClientHandler.class, "resourcePackList").get(handler);
        int before = list.size();
        legacyconnector.v1_7_10.cpw.mods.fml.client.FMLClientHandler.mcc$addModPacks();
        assertEquals(before + 1, list.size());
        var pack = (legacyconnector.v1_7_10.net.minecraft.client.resources.IResourcePack) list.get(before);
        try {
            assertTrue(pack.resourceExists(new legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation("packliste", "textures/thing.png")));
        } finally {
            if (pack instanceof java.io.Closeable c) c.close();
        }
    }

    /** A pack class of a mod's own ({@code ModContainer.getCustomResourcePackClass}) that is not one of FML's. */
    public static final class CustomPack extends legacyconnector.v1_7_10.net.minecraft.client.resources.FileResourcePack {
        public CustomPack(legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer container) {
            super(container.getSource());
        }
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void a1710PackAddedToFmlsListIsServedAndTheModsOwnAreNot() throws Exception {
        String id = "packlistf";
        mod("1.7.10", id);
        Path addon = dir.resolve("addon.jar");
        Files.copy(dir.resolve(id + ".jar"), addon);
        var handler = legacyconnector.v1_7_10.cpw.mods.fml.client.FMLClientHandler.instance();
        List list = (List) field(legacyconnector.v1_7_10.cpw.mods.fml.client.FMLClientHandler.class, "resourcePackList").get(handler);
        org.junit.jupiter.api.Assertions.assertSame(org.kylebeep.legacyconnector.v1_7_10.client.LegacyResourcePacks.DEFAULT_PACKS, list,
                "the list Minecraft.defaultResourcePacks holds");
        List<Object> before = new ArrayList<>(list);
        var container = new legacyconnector.v1_7_10.cpw.mods.fml.common.DummyModContainer(new legacyconnector.v1_7_10.cpw.mods.fml.common.ModMetadata()) {
            @Override
            public String getModId() {
                return id;
            }

            @Override
            public java.io.File getSource() {
                return dir.resolve(id + ".jar").toFile();
            }

            @Override
            public Class<?> getCustomResourcePackClass() {
                return CustomPack.class;
            }
        };
        try {
            handler.addModAsResource(container);
            assertEquals(CustomPack.class, list.getLast().getClass(), "listed, for mods that search the list");
            var served = org.kylebeep.legacyconnector.v1_7_10.client.LegacyResourcePacks.behindPlayers();
            assertTrue(served.stream().noneMatch(p -> p instanceof CustomPack), "its files are in the game already, translated");
            var first = new legacyconnector.v1_7_10.net.minecraft.client.resources.FileResourcePack(addon.toFile());
            var second = new legacyconnector.v1_7_10.net.minecraft.client.resources.FileResourcePack(addon.toFile());
            list.add(first);
            list.add(second);
            list.add(first);
            served = org.kylebeep.legacyconnector.v1_7_10.client.LegacyResourcePacks.behindPlayers();
            assertEquals(List.of(first, second), served.subList(served.size() - 2, served.size()), "in the order of the list, each once");
            assertEquals(served, org.kylebeep.legacyconnector.v1_7_10.client.LegacyResourcePacks.injected());
            first.close();
            second.close();
        } finally {
            for (Object o : list.toArray()) if (o instanceof CustomPack c) c.close();
            list.clear();
            list.addAll(before);
        }
    }

    @Test
    void takingAPackOutOfItsDomainsLeavesTheOthers() throws Exception {
        mod("1.12.2", "packlistg");
        var manager = new legacyconnector.v1_12_2.net.minecraft.client.resources.SimpleReloadableResourceManager();
        try (var hooked = new FileResourcePack(dir.resolve("packlistg.jar").toFile()); var added = new FileResourcePack(dir.resolve("packlistg.jar").toFile())) {
            manager.reloadResourcePack(added);
            manager.reloadResourcePack(hooked);
            manager.mcc$remove(List.of(hooked));
            assertTrue(manager.mcc$has(added));
            assertFalse(manager.mcc$has(hooked));
        }
    }
}
