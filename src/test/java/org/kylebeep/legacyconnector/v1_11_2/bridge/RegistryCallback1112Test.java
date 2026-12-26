package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.PersistentRegistryManager;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryInternal;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryBuilder;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's own registry with an add callback: the callback runs once per entry and keeps its map in the registry. */
class RegistryCallback1112Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    public static class Page extends IForgeRegistryEntry.Impl<Page> {}

    public static class Leaf extends IForgeRegistryEntry.Impl<Leaf> {}

    /** What the loader's bridge does for a callback of the 1.10 shape. */
    private static final class Added<T extends IForgeRegistryEntry<T>> implements IForgeRegistry.AddCallback<T> {
        final List<Integer> ids = new ArrayList<>();
        final List<T> entries = new ArrayList<>();
        final Map<T, Integer> own = new HashMap<>();
        boolean known;

        @Override
        @SuppressWarnings("unchecked")
        public void onAdd(IForgeRegistryInternal<T> owner, RegistryManager stage, int id, T obj, T oldObj) {
            ids.add(id);
            entries.add(obj);
            known = owner.containsValue(obj);
            own.put(obj, id);
            Redirects1112.slaveMaps(owner).put(new ResourceLocation("callbacktest", "ids"), own);
        }
    }

    private static <T extends IForgeRegistryEntry<T>> void check(IForgeRegistry<T> registry, Added<T> added, T first) {
        registry.register(first);
        assertEquals(List.of(0), added.ids);
        assertEquals(1, added.entries.size());
        assertSame(first, added.entries.get(0));
        assertTrue(added.known, "the entry is in the registry before the callback runs");
        assertSame(added.own, registry.getSlaveMap(new ResourceLocation("callbacktest", "ids"), Map.class));
        assertEquals(List.of(first), registry.getValues());
    }

    @Test
    void aRegistryOfTheBuilder() {
        Added<Page> added = new Added<>();
        IForgeRegistry<Page> pages = new RegistryBuilder<Page>().setName(new ResourceLocation("callbacktest", "pages")).setType(Page.class).setIDRange(0, 1024).add(added).create();
        check(pages, added, new Page().setRegistryName(new ResourceLocation("callbacktest", "first")));
    }

    public static class Note extends IForgeRegistryEntry.Impl<Note> {}

    /** A class that names the interface and has none of its methods, as one compiled against an older Forge. */
    private static Object old(Class<?> callback) throws ReflectiveOperationException {
        var w = new org.objectweb.asm.ClassWriter(0);
        String name = "testmod/Old" + callback.getSimpleName();
        w.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", new String[] {callback.getName().replace('.', '/')});
        var m = w.visitMethod(org.objectweb.asm.Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(org.objectweb.asm.Opcodes.ALOAD, 0);
        m.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        m.visitInsn(org.objectweb.asm.Opcodes.RETURN);
        m.visitMaxs(1, 1);
        m.visitEnd();
        w.visitEnd();
        byte[] bytes = w.toByteArray();
        return new ClassLoader(RegistryCallback1112Test.class.getClassLoader()) {
            Class<?> made() {
                return defineClass(null, bytes, 0, bytes.length);
            }
        }.made().getConstructor().newInstance();
    }

    /** Callbacks that only have an older Forge's method: the registry works without them. */
    @Test
    void callbacksOfAShapeWithoutABridge() throws ReflectiveOperationException {
        IForgeRegistry<Note> notes = new RegistryBuilder<Note>().setName(new ResourceLocation("callbacktest", "notes")).setType(Note.class)
                .addCallback(old(IForgeRegistry.AddCallback.class)).addCallback(old(IForgeRegistry.CreateCallback.class)).create();
        notes.register(new Note().setRegistryName(new ResourceLocation("callbacktest", "first")));
        notes.register(new Note().setRegistryName(new ResourceLocation("callbacktest", "second")));
        assertEquals(2, notes.getValues().size());
    }

    public static class Card extends IForgeRegistryEntry.Impl<Card> {}

    public static class Slip extends IForgeRegistryEntry.Impl<Slip> {}

    /** A callback of the right shape that fails on something it calls: that is the mod's error, and the callback stays. */
    @Test
    void anErrorInsideACallbackIsTold() {
        IForgeRegistry.AddCallback<Card> add = (owner, stage, id, obj, old) -> {
            throw new AbstractMethodError("something the callback called");
        };
        IForgeRegistry<Card> cards = new RegistryBuilder<Card>().setName(new ResourceLocation("callbacktest", "cards")).setType(Card.class).add(add).create();
        for (String name : new String[] {"first", "second"}) {
            org.junit.jupiter.api.Assertions.assertThrows(AbstractMethodError.class, () -> cards.register(new Card().setRegistryName(new ResourceLocation("callbacktest", name))));
        }
        IForgeRegistry.CreateCallback<Slip> create = (owner, stage) -> {
            throw new AbstractMethodError("something the callback called");
        };
        var slips = new RegistryBuilder<Slip>().setName(new ResourceLocation("callbacktest", "slips")).setType(Slip.class).add(create);
        org.junit.jupiter.api.Assertions.assertThrows(AbstractMethodError.class, slips::create);
    }

    @Test
    void aRegistryOfThePersistentRegistryManager() {
        Added<Leaf> added = new Added<>();
        IForgeRegistry<Leaf> leaves = PersistentRegistryManager.createRegistry(new ResourceLocation("callbacktest", "leaves"), Leaf.class, null, 0, 1024, false, added, null, null);
        check(leaves, added, new Leaf().setRegistryName(new ResourceLocation("callbacktest", "first")));
    }
}
