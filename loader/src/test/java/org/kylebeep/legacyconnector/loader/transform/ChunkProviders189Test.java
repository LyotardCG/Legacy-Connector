package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.8's IChunkProvider as 1.12's generator: the rows of forward/1.8.9 and the interface of the mods' classes, on a fake shim. */
class ChunkProviders189Test implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/";
    private static final String PROVIDER = ChunkProviders189.PROVIDER;
    private static final String GENERATOR = S + "net/minecraft/world/gen/IChunkGenerator";
    private static final String OVERWORLD = S + "net/minecraft/world/gen/ChunkGeneratorOverworld";
    private static final String WORLD = S + "net/minecraft/world/World";
    private static final String CHUNK = S + "net/minecraft/world/chunk/Chunk";
    private static final String PRIMER = S + "net/minecraft/world/chunk/ChunkPrimer";
    private static final String TYPE = S + "net/minecraft/world/WorldType";
    private static final String BIOMES = S + "net/minecraft/world/biome/BiomeProvider";
    private static final String MAPGEN = S + "net/minecraft/world/gen/MapGenBase";
    private static final String EVENT = S + "net/minecraftforge/event/terraingen/ChunkGeneratorEvent";
    private static final String POST = S + "net/minecraftforge/event/terraingen/PopulateChunkEvent$Post";
    private static final String DECORATE = S + "net/minecraftforge/event/terraingen/DecorateBiomeEvent";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_8_9/bridge/Worldgen189";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(WORLD, CHUNK, PRIMER, TYPE, BIOMES, MAPGEN, EVENT, DECORATE, S + "net/minecraft/util/math/BlockPos", S + "net/minecraft/block/Block")) {
            shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        }
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        shim.put(POST, new ClassInfo(POST, EVENT, List.of(), ACC_PUBLIC));
        shim.put(DECORATE + "$Pre", new ClassInfo(DECORATE + "$Pre", DECORATE, List.of(), ACC_PUBLIC));
        int itf = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        shim.put(PROVIDER, new ClassInfo(PROVIDER, "java/lang/Object", List.of(), itf));
        shim.put(GENERATOR, new ClassInfo(GENERATOR, "java/lang/Object", List.of(), itf));
        shim.put(ChunkProviders189.BOTH, new ClassInfo(ChunkProviders189.BOTH, "java/lang/Object", List.of(PROVIDER, GENERATOR), itf));
        shim.put(OVERWORLD, new ClassInfo(OVERWORLD, "java/lang/Object", List.of(GENERATOR), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
    }

    private static ClassNode mod(Hierarchy h, String sup, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Gen";
        n.superName = sup;
        n.interfaces.addAll(List.of(interfaces));
        h.addLocal(ClassInfo.of(n));
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode i : body) m.instructions.add(i);
        m.maxLocals = 8;
        n.methods.add(m);
        return m;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new java.util.ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    private static void run(ClassNode n, Hierarchy h) {
        ForwardRedirects.apply(n, LegacyVersion.V1_8_9);
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        h.addLocal(ClassInfo.of(n));
        ForwardCalls.apply(n, h, LegacyVersion.V1_8_9);
    }

    @Test
    void aModsProviderIsAlsoAGenerator() {
        ClassNode n = mod(hierarchy(), "java/lang/Object", PROVIDER);
        assertFalse(ChunkProviders189.apply(n, null));
        assertFalse(ChunkProviders189.apply(n, LegacyVersion.V1_9_4), "1.9 has IChunkGenerator");
        assertTrue(ChunkProviders189.apply(n, LegacyVersion.V1_8_9));
        assertEquals(List.of(ChunkProviders189.BOTH), n.interfaces);
        assertFalse(ChunkProviders189.apply(n, LegacyVersion.V1_8_9));
    }

    @Test
    void worldTypeHooksGetTheirNewShape() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, TYPE);
        method(n, "getChunkGenerator", "(L" + WORLD + ";Ljava/lang/String;)L" + PROVIDER + ";", new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        method(n, "getChunkManager", "(L" + WORLD + ";)L" + BIOMES + ";", new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        run(n, h);
        assertNotNull(find(n, "getChunkGenerator", "(L" + WORLD + ";Ljava/lang/String;)L" + GENERATOR + ";"));
        assertNotNull(find(n, "getBiomeProvider", "(L" + WORLD + ";)L" + BIOMES + ";"));
    }

    @Test
    void aSubclassOfTheOverworldsGeneratorPopulates() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, OVERWORLD);
        MethodNode populate = method(n, "populate", "(L" + PROVIDER + ";II)V", new VarInsnNode(ALOAD, 0), new VarInsnNode(ALOAD, 1), new VarInsnNode(ILOAD, 2),
                new VarInsnNode(ILOAD, 3), new MethodInsnNode(INVOKESPECIAL, OVERWORLD, "populate", "(L" + PROVIDER + ";II)V", false), new InsnNode(RETURN));
        run(n, h);
        MethodInsnNode sup = calls(populate).get(0);
        assertEquals("(II)V", sup.desc, "super.populate reaches 1.12's method");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        MethodNode bridge = find(n, "populate", "(II)V");
        assertNotNull(bridge);
        assertEquals("(L" + PROVIDER + ";II)V", calls(bridge).get(0).desc);
    }

    @Test
    void callsOnAProviderDispatchOnTheObject() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, "java/lang/Object");
        MethodNode m = method(n, "use", "(L" + PROVIDER + ";)V",
                new MethodInsnNode(INVOKEINTERFACE, PROVIDER, "provideChunk", "(II)L" + CHUNK + ";", true),
                new MethodInsnNode(INVOKEINTERFACE, PROVIDER, "populate", "(L" + PROVIDER + ";II)V", true),
                new MethodInsnNode(INVOKEVIRTUAL, MAPGEN, "generate", "(L" + PROVIDER + ";L" + WORLD + ";IIL" + PRIMER + ";)V", false),
                new FieldInsnNode(GETFIELD, POST, "chunkProvider", "L" + PROVIDER + ";"),
                new MethodInsnNode(INVOKESPECIAL, POST, "<init>", "(L" + PROVIDER + ";L" + WORLD + ";Ljava/util/Random;IIZ)V", false), new InsnNode(RETURN));
        run(n, h);
        List<MethodInsnNode> c = calls(m);
        assertEquals(HELPER + ".provideChunk(Ljava/lang/Object;II)L" + CHUNK + ";", c.get(0).owner + "." + c.get(0).name + c.get(0).desc);
        assertEquals(HELPER + ".populate(Ljava/lang/Object;Ljava/lang/Object;II)V", c.get(1).owner + "." + c.get(1).name + c.get(1).desc);
        assertEquals("(L" + WORLD + ";IIL" + PRIMER + ";)V", c.get(2).desc, "MapGenBase.generate lost the provider");
        assertEquals("eventProvider", c.get(3).name);
        assertEquals("generator", c.get(4).name);
        assertEquals("(L" + GENERATOR + ";L" + WORLD + ";Ljava/util/Random;IIZ)V", c.get(5).desc);
    }

    @Test
    void dimensionsAreRegisteredWithProviderIds() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, "java/lang/Object");
        String dm = S + "net/minecraftforge/common/DimensionManager";
        MethodNode m = method(n, "init", "()V", new MethodInsnNode(INVOKESTATIC, dm, "registerProviderType", "(ILjava/lang/Class;Z)Z", false),
                new MethodInsnNode(INVOKESTATIC, dm, "registerDimension", "(II)V", false), new InsnNode(RETURN));
        run(n, h);
        for (MethodInsnNode c : calls(m)) assertEquals(HELPER, c.owner);
    }

    /** rftools names its blocks with their own setRegistryName and passes them to registerBlock(block): both linked to nothing. */
    @Test
    void namesAndRegistrationReachTheShim() {
        Hierarchy h = hierarchy();
        String block = S + "net/minecraft/block/Block", registry = S + "net/minecraftforge/fml/common/registry/GameRegistry";
        ClassNode n = mod(h, block);
        MethodNode m = method(n, "init", "()V",
                new MethodInsnNode(INVOKEVIRTUAL, n.name, "setRegistryName", "(Ljava/lang/String;)L" + block + ";", false),
                new MethodInsnNode(INVOKEVIRTUAL, n.name, "getRegistryName", "()Ljava/lang/String;", false),
                new MethodInsnNode(INVOKESTATIC, registry, "registerBlock", "(L" + block + ";)L" + block + ";", false), new InsnNode(RETURN));
        run(n, h);
        List<MethodInsnNode> c = calls(m);
        assertEquals("setRegistryName(L" + block + ";Ljava/lang/String;)L" + block + ";", c.get(0).name + c.get(0).desc);
        assertEquals("registryName", c.get(1).name);
        for (MethodInsnNode call : c) assertTrue(call.getOpcode() == INVOKESTATIC && call.owner.contains("/bridge/Redirects1"), call.owner);
    }

    @Test
    void decorationEventsAnswerTheirPosition() {
        Hierarchy h = hierarchy();
        String event = DECORATE + "$Pre", pos = "L" + S + "net/minecraft/util/math/BlockPos;";
        ClassNode n = mod(h, "java/lang/Object");
        MethodNode m = method(n, "on", "(L" + event + ";)V", new FieldInsnNode(GETFIELD, event, "pos", pos), new InsnNode(RETURN));
        run(n, h);
        assertEquals("getPos()" + pos, calls(m).get(0).name + calls(m).get(0).desc);
    }
}
