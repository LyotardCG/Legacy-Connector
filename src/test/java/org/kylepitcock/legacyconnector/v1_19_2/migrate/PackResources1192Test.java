package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;

/** 1.21.1's pack methods answered from a 1.18.2 / 1.19.2 pack class's own old ones (the bridges' helpers). */
class PackResources1192Test {
    private static final ResourceLocation A = ResourceLocation.fromNamespaceAndPath("m", "tags/blocks/a.json");

    /** A 1.18.2 pack: getResource opens, hasResource asks, getResources has a depth and a file name filter. */
    private static final class Pack1182 implements PackResources1192.Open, PackResources1192.Has, PackResources1192.Root, PackResources1192.Listing1182 {
        final Map<ResourceLocation, String> files = Map.of(A, "a");

        public InputStream getResource(PackType type, ResourceLocation id) throws FileNotFoundException {
            String s = files.get(id);
            if (s == null) throw new FileNotFoundException(id.toString());
            return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
        }

        public boolean hasResource(PackType type, ResourceLocation id) {
            return files.containsKey(id);
        }

        public InputStream getRootResource(String name) throws FileNotFoundException {
            throw new FileNotFoundException(name);
        }

        public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, int maxDepth, Predicate<String> filter) {
            return files.keySet().stream().filter(id -> id.getNamespace().equals(namespace) && id.getPath().startsWith(path) && filter.test(id.getPath())).toList();
        }
    }

    private static String read(InputStream in) throws Exception {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void a1182PackListsAndOpensThroughItsOldMethods() throws Exception {
        Pack1182 p = new Pack1182();
        List<ResourceLocation> seen = new ArrayList<>();
        List<String> read = new ArrayList<>();
        PackResources1192.list1182(p, PackType.SERVER_DATA, "m", "tags", (id, s) -> {
            seen.add(id);
            try {
                read.add(read(s.get()));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        assertEquals(List.of(A), seen);
        assertEquals(List.of("a"), read);
        assertNull(PackResources1192.supplier(p, PackType.SERVER_DATA, ResourceLocation.fromNamespaceAndPath("m", "none")));
        assertEquals("a", read(PackResources1192.supplier(p, PackType.SERVER_DATA, A).get()));
        assertNull(PackResources1192.root(p, new String[] {"pack.png"}));
    }
}
