package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge's model API of 1.8 to 1.11 on 1.12's: Guava's Function and Optional against java.util's, and the interfaces 1.9 and 1.12 merged. */
class ModelApiForward1112Test implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/";
    private static final String MODEL = S + "net/minecraftforge/client/model/IModel";
    private static final String STATE = S + "net/minecraftforge/common/model/IModelState";
    private static final String LOADER = S + "net/minecraftforge/client/model/ModelLoader";
    private static final String BAKED = S + "net/minecraft/client/renderer/block/model/IBakedModel";
    private static final String FORMAT = S + "net/minecraft/client/renderer/vertex/VertexFormat";
    private static final String GROUP = S + "net/minecraftforge/client/model/obj/OBJModel$Group";
    private static final String BAKE = "(L" + STATE + ";L" + FORMAT + ";L%s;)L" + BAKED + ";";
    private static final String G = "com/google/common/base/", GFUN = G + "Function", GOPT = G + "Optional", JFUN = "java/util/function/Function", JOPT = "java/util/Optional";
    private static final String HELP = "org/kylebeep/legacyconnector/v1_11_2/bridge/Redirects1112.";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String itf : List.of(MODEL, STATE, BAKED, S + "net/minecraftforge/registries/IForgeRegistry$AddCallback",
                S + "net/minecraftforge/registries/IForgeRegistryInternal", S + "net/minecraftforge/registries/IForgeRegistryEntry")) shim.put(itf, new ClassInfo(itf, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        for (String c : List.of(LOADER, FORMAT, GROUP, S + "net/minecraftforge/client/model/ItemLayerModel", S + "net/minecraft/client/renderer/texture/TextureAtlasSprite",
                S + "net/minecraftforge/registries/RegistryManager")) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_12_2);
    }

    private static ClassNode mod(String... itf) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of(itf));
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        for (AbstractInsnNode i : body) m.instructions.add(i);
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        return m;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
        return out;
    }

    @Test void aModelThatBakesWithGuavasFunctionIsBakedByTheShim() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(MODEL);
        method(n, ACC_PUBLIC, "bake", BAKE.formatted(GFUN));
        h.addLocal(ClassInfo.of(n));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
        MethodNode bridge = find(n, "bake", BAKE.formatted(JFUN));
        assertNotNull(bridge);
        assertEquals(List.of(HELP + "guavaFunction(Ljava/lang/Object;)Ljava/lang/Object;", "mod/Thing.bake" + BAKE.formatted(GFUN)), calls(bridge));
    }

    @Test void aModelStateConvertsItsOptionalsBothWays() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(STATE);
        method(n, ACC_PUBLIC, "apply", "(L" + GOPT + ";)L" + GOPT + ";");
        h.addLocal(ClassInfo.of(n));
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        MethodNode bridge = find(n, "apply", "(L" + JOPT + ";)L" + JOPT + ";");
        assertNotNull(bridge);
        assertEquals(List.of(HELP + "guavaOptional(Ljava/lang/Object;)Ljava/lang/Object;", "mod/Thing.apply(L" + GOPT + ";)L" + GOPT + ";",
                HELP + "javaOptional(Ljava/lang/Object;)Ljava/lang/Object;"), calls(bridge));
    }

    @Test void callsOfTheOldShapesReachTheShim() {
        Hierarchy h = hierarchy();
        ClassNode n = mod();
        MethodNode m = method(n, ACC_PUBLIC | ACC_STATIC, "use", "()Ljava/lang/Object;",
                new MethodInsnNode(INVOKEINTERFACE, STATE, "apply", "(L" + GOPT + ";)L" + GOPT + ";", true),
                new MethodInsnNode(INVOKESTATIC, LOADER, "defaultTextureGetter", "()L" + GFUN + ";", false),
                new MethodInsnNode(INVOKEINTERFACE, MODEL, "bake", BAKE.formatted(GFUN), true));
        h.addLocal(ClassInfo.of(n));
        assertEquals(3, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
        String toJava = HELP + "javaOptional(Ljava/lang/Object;)Ljava/lang/Object;", toGuava = HELP + "guavaOptional(Ljava/lang/Object;)Ljava/lang/Object;";
        assertEquals(List.of(toJava, STATE + ".apply(L" + JOPT + ";)L" + JOPT + ";", toGuava, LOADER + ".defaultTextureGetter()L" + JFUN + ";",
                HELP + "guavaFunction(Ljava/lang/Object;)Ljava/lang/Object;", MODEL + ".bake" + BAKE.formatted(JFUN)), calls(m));
    }

    @Test void anInterfaceAndABridgeLeftTwiceByAMergeAreListedOnce() {
        ClassNode n = mod(BAKED, BAKED, STATE);
        MethodNode declared = method(n, ACC_PUBLIC, "handleItemState", "()L" + BAKED + ";");
        method(n, ACC_PUBLIC | ACC_SYNTHETIC | ACC_BRIDGE, "handleItemState", "()L" + BAKED + ";");
        MethodNode other = method(n, ACC_PUBLIC | ACC_SYNTHETIC | ACC_BRIDGE, "other", "()L" + BAKED + ";");
        assertEquals(2, MergedTypes.apply(n));
        assertEquals(List.of(BAKED, STATE), n.interfaces);
        assertEquals(List.of(declared, other), n.methods);
        assertEquals(0, MergedTypes.apply(n));
    }

    @Test void theOldModelInterfacesAreRenamedForEverySourceVersion() {
        for (LegacyVersion v : List.of(LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2)) {
            assertEquals("net/minecraftforge/client/model/IModel", ForwardRenames.forVersion(v).get("net/minecraftforge/client/model/IRetexturableModel"), v.id());
        }
        var renames = ForwardRenames.forVersion(LegacyVersion.V1_8_9);
        assertEquals("net/minecraft/client/renderer/block/model/IBakedModel", renames.get("net/minecraftforge/client/model/IFlexibleBakedModel"));
        assertEquals("net/minecraftforge/common/model/TRSRTransformation", renames.get("net/minecraftforge/client/model/TRSRTransformation"));
        // the smart models are shim interfaces under their own names: the layer asks for them
        assertTrue(!renames.containsKey("net/minecraftforge/client/model/ISmartItemModel"));
    }

    @Test void aGroupOfAnObjModelTakesGuavasOptional() {
        for (LegacyVersion v : List.of(LegacyVersion.V1_11_2, LegacyVersion.V1_10_2, LegacyVersion.V1_9_4, LegacyVersion.V1_8_9)) {
            Hierarchy h = hierarchy();
            ClassNode n = mod();
            MethodNode m = method(n, ACC_PUBLIC | ACC_STATIC, "use", "()Ljava/lang/Object;",
                    new MethodInsnNode(INVOKEVIRTUAL, GROUP, "applyTransform", "(L" + GOPT + ";)Ljava/util/LinkedHashSet;", false));
            h.addLocal(ClassInfo.of(n));
            assertEquals(1, BridgeMethods.apply(n, h, v), v.id());
            assertEquals(List.of(HELP + "javaOptional(Ljava/lang/Object;)Ljava/lang/Object;", GROUP + ".applyTransform(L" + JOPT + ";)Ljava/util/LinkedHashSet;"), calls(m));
        }
    }

    @Test void aLambdaOfTheOldShapeIsMadeInTheNewOne() {
        Hierarchy h = hierarchy();
        ClassNode n = mod();
        Type old = Type.getMethodType("(L" + GOPT + ";)L" + GOPT + ";");
        String lambda = "(Ljava/util/List;L" + GOPT + ";)L" + GOPT + ";";
        InvokeDynamicInsnNode made = new InvokeDynamicInsnNode("apply", "(Ljava/util/List;)L" + STATE + ";", new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",
                false), old, new Handle(H_INVOKESTATIC, "mod/Thing", "lambda$0", lambda, false), old);
        method(n, ACC_PUBLIC | ACC_STATIC, "hide", "(Ljava/util/List;)L" + STATE + ";", new VarInsnNode(ALOAD, 0), made);
        method(n, ACC_PRIVATE | ACC_STATIC, "lambda$0", lambda, new VarInsnNode(ALOAD, 1));
        h.addLocal(ClassInfo.of(n));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
        Type now = Type.getMethodType("(L" + JOPT + ";)L" + JOPT + ";");
        assertEquals(now, made.bsmArgs[0]);
        assertEquals(now, made.bsmArgs[2]);
        Handle body = (Handle) made.bsmArgs[1];
        MethodNode shaped = find(n, body.getName(), body.getDesc());
        assertNotNull(shaped);
        assertEquals("(Ljava/util/List;L" + JOPT + ";)L" + JOPT + ";", shaped.desc);
        assertEquals(List.of(HELP + "guavaOptional(Ljava/lang/Object;)Ljava/lang/Object;", "mod/Thing.lambda$0" + lambda, HELP + "javaOptional(Ljava/lang/Object;)Ljava/lang/Object;"), calls(shaped));
        assertEquals(0, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
    }

    /** {@code (page, id, maps) -> ...} as a registry's add callback: typed for its own entries, and 1.12 passes the values in another order. */
    @Test void aCallbackLambdaWithItsOwnTypeAndOrder() throws Exception {
        String registries = S + "net/minecraftforge/registries/", callback = registries + "IForgeRegistry$AddCallback", entry = registries + "IForgeRegistryEntry";
        Hierarchy h = hierarchy();
        ClassNode n = mod();
        Type old = Type.getMethodType("(L" + entry + ";ILjava/util/Map;)V"), own = Type.getMethodType("(Lmod/Thing;ILjava/util/Map;)V");
        InvokeDynamicInsnNode made = new InvokeDynamicInsnNode("onAdd", "()L" + callback + ";", new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",
                false), old, new Handle(H_INVOKESTATIC, "mod/Thing", "lambda$0", own.getDescriptor(), false), own);
        method(n, ACC_PUBLIC | ACC_STATIC, "callback", "()L" + callback + ";", made);
        h.addLocal(ClassInfo.of(n));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
        String now = "(L" + registries + "IForgeRegistryInternal;L" + registries + "RegistryManager;IL" + entry + ";L" + entry + ";)V";
        assertEquals(Type.getMethodType(now), made.bsmArgs[0]);
        Handle body = (Handle) made.bsmArgs[1];
        MethodNode shaped = find(n, body.getName(), now);
        assertNotNull(shaped);
        assertEquals(List.of(HELP + "slaveMaps(Ljava/lang/Object;)Ljava/util/Map;", "mod/Thing.lambda$0" + own.getDescriptor()), calls(shaped));
        List<Integer> read = new ArrayList<>();
        for (AbstractInsnNode i : shaped.instructions) if (i instanceof VarInsnNode v) read.add(v.var);
        assertEquals(List.of(3, 2, 0), read);
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, shaped);
    }

    @Test void aStaticCallNeedsNothingBelowItsArguments() throws Exception {
        String layer = S + "net/minecraftforge/client/model/ItemLayerModel", sprite = S + "net/minecraft/client/renderer/texture/TextureAtlasSprite";
        String old = "(IL" + sprite + ";L" + FORMAT + ";L" + GOPT + ";)Lcom/google/common/collect/ImmutableList;";
        Hierarchy h = hierarchy();
        ClassNode n = mod();
        MethodNode m = method(n, ACC_PUBLIC | ACC_STATIC, "quads", old, new VarInsnNode(ILOAD, 0), new VarInsnNode(ALOAD, 1), new VarInsnNode(ALOAD, 2), new VarInsnNode(ALOAD, 3),
                new MethodInsnNode(INVOKESTATIC, layer, "getQuadsForSprite", old, false));
        m.maxLocals = 4;
        m.maxStack = 4;
        h.addLocal(ClassInfo.of(n));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_11_2));
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, m); // throws when the stack does not fit
    }
}
