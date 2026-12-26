package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Loss row 67: a 1.16 mixin of {@code DimensionType.registerBuiltin} and {@code defaultDimensions} (AE2 8.4.7's {@code DimensionTypeMixin}, shaped as the
 * loader sees it after stage A) moves onto the layer's stand-ins of both methods (two C rows of one class), and its constructor invoker of the 1.16
 * dimension type calls the constructor row's factory first, as a private plain method of the mixin.
 */
class DimensionMixins1165Test {
    private static final String DIMENSION_TYPE = "net/minecraft/world/level/dimension/DimensionType";
    private static final String STAND_IN = "org/kylebeep/legacyconnector/v1_16_5/world/DimensionTypes1165";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String CTOR = "(Ljava/util/OptionalLong;ZZZZDZZZZILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;F)";

    private static MethodNode inject(String name, String desc, String selector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        return m;
    }

    private static ClassNode ae2Shape() {
        ClassNode node = new ClassNode();
        node.name = "test/DimensionTypeMixin";
        node.access = Opcodes.ACC_PUBLIC;
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(DIMENSION_TYPE)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode create = new MethodNode(Opcodes.ACC_STATIC, "create", CTOR + "L" + DIMENSION_TYPE + ";", null, null);
        create.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        create.instructions.add(new InsnNode(Opcodes.ATHROW));
        AnnotationNode invoker = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        invoker.values = new ArrayList<>(List.of("value", "<init>"));
        create.visibleAnnotations = new ArrayList<>(List.of(invoker));
        node.methods.add(create);
        node.methods.add(inject("addRegistryDefaults", "(Lnet/minecraft/core/RegistryAccess;" + CIR + ")V",
                "registerBuiltin(Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/core/RegistryAccess;"));
        node.methods.add(inject("buildDimensionRegistry", "(Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;J" + CIR + ")V",
                "defaultDimensions(Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;J)Lnet/minecraft/core/MappedRegistry;"));
        return node;
    }

    @Test
    void bothInjectorsMoveOntoTheLayersStandInsAndTheInvokerBuildsTheType() {
        ClassNode node = ae2Shape();
        // the handler calls the invoker (AE2 builds its type there)
        MethodInsnNode own = new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, "create", node.methods.get(0).desc);
        node.methods.get(1).instructions.insert(own);
        Mixin1201.standInBeforeMove(node, DIMENSION_TYPE, new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5"));
        MethodNode create = node.methods.get(0);
        assertTrue(create.visibleAnnotations.isEmpty(), "the invoker is plain code");
        assertTrue((create.access & Opcodes.ACC_PRIVATE) != 0, "and private, called only by the handlers");
        // a name of its own: the stand-in has a create of the same descriptor, which Mixin takes for an overwrite (server run: "cannot reduce visibility")
        assertEquals("lc$standIn$create", create.name);
        assertEquals("lc$standIn$create", own.name, "the handler's call of the invoker follows");
        MethodInsnNode call = null;
        for (var in : create.instructions) if (in instanceof MethodInsnNode c) call = c;
        assertEquals(STAND_IN, call.owner);
        assertEquals("create", call.name);

        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
        assertEquals(List.of("registerBuiltin"), node.methods.get(1).visibleAnnotations.get(0).values.get(1));
        assertEquals(List.of("defaultDimensions"), node.methods.get(2).visibleAnnotations.get(0).values.get(1));
    }

    @Test
    void aHookOfThe116ServerConstructorFollowsItOntoTheWorldStem() {
        // Oh The Biomes You'll Go adds its features to every biome at the end of the server's constructor, and reads none of its parameters
        String server = "net/minecraft/server/MinecraftServer";
        String old = "Ljava/lang/Thread;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"
                + "Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/server/packs/repository/PackRepository;Ljava/net/Proxy;Lcom/mojang/datafixers/DataFixer;"
                + "Lorg/kylebeep/legacyconnector/v1_16_5/migrate/ServerResources1165;Lcom/mojang/authlib/minecraft/MinecraftSessionService;"
                + "Lcom/mojang/authlib/GameProfileRepository;Lnet/minecraft/server/players/GameProfileCache;Lnet/minecraft/server/level/progress/ChunkProgressListenerFactory;";
        ClassNode node = ae2Shape();
        node.name = "test/MinecraftServerMixin";
        node.superName = "java/lang/Object";
        node.version = Opcodes.V17;
        node.invisibleAnnotations.get(0).values.set(1, new ArrayList<>(List.of(Type.getObjectType(server))));
        node.methods.clear();
        // a selector keeps the name of a class the layer replaces with one of its own; the handler is already moved
        MethodNode hook = inject("addFeatures", "(" + old + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V",
                "<init>(" + old.replace("org/kylebeep/legacyconnector/v1_16_5/migrate/ServerResources1165", "net/minecraft/server/ServerResources") + ")V");
        hook.access = Opcodes.ACC_PRIVATE;
        hook.instructions.clear();
        // reads its world data, so the handler keeps its parameters and a wrapper hands them over
        hook.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 4));
        hook.instructions.add(new InsnNode(Opcodes.POP));
        hook.instructions.add(new InsnNode(Opcodes.RETURN));
        hook.maxLocals = 14;
        hook.maxStack = 1;
        node.methods.add(hook);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(node, java.util.Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertEquals(0, st.repair.dropped);
        MethodNode wrapper = node.methods.stream().filter(m -> m != hook).findFirst().orElseThrow();
        assertTrue(wrapper.desc.startsWith("(Ljava/lang/Thread;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"
                + "Lnet/minecraft/server/packs/repository/PackRepository;Lnet/minecraft/server/WorldStem;"), wrapper.desc);
        List<String> calls = new ArrayList<>();
        for (var in : wrapper.instructions) if (in instanceof MethodInsnNode c) calls.add(c.name);
        assertEquals(List.of("registriesOf", "worldDataOf", "resourcesOf", "sessionServiceOf", "profilesOf", "profileCacheOf", "addFeatures"), calls);
    }

    /** Abnormals Core's EndBiomeProviderMixin: shadows of 1.16's fields, a hook of the constructor and one of the old getNoiseBiome. */
    @Test
    void aMixinOfTheOldEndBiomeSourceMovesAsAWhole() {
        String source = "net/minecraft/world/level/biome/TheEndBiomeSource", biome = "Lnet/minecraft/world/level/biome/Biome;";
        ClassNode node = ae2Shape();
        node.name = "test/EndBiomeSourceMixin";
        node.superName = "net/minecraft/world/level/biome/BiomeSource";
        node.version = Opcodes.V17;
        node.invisibleAnnotations.get(0).values.set(1, new ArrayList<>(List.of(Type.getObjectType(source))));
        node.methods.clear();
        for (String[] f : new String[][] {{"biomes", "Lnet/minecraft/core/Registry;"}, {"highlands", biome}, {"midlands", biome}, {"barrens", biome}}) {
            var field = new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE, f[0], f[1], null, null);
            field.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
            node.fields.add(field);
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PROTECTED, "<init>", "(Ljava/util/List;)V", null, null);
        ctor.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        ctor.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
        ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "<init>", "(Ljava/util/List;)V", false));
        ctor.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(ctor);
        MethodNode init = inject("init", "(Lnet/minecraft/core/Registry;JLorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", "<init>");
        MethodNode add = inject("addEndBiomes", "(III" + CIR + ")V", "getNoiseBiome(III)" + biome);
        init.access = add.access = Opcodes.ACC_PRIVATE;
        node.methods.add(init);
        node.methods.add(add);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(node, java.util.Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertEquals(List.of("org/kylebeep/legacyconnector/v1_16_5/world/EndBiomeSource1165"), Mixin1201.targetsOf(node));
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals(4, node.fields.size());
        assertTrue(node.methods.contains(init) && node.methods.contains(add));
        assertEquals(1, init.visibleAnnotations.size());
        assertEquals(1, add.visibleAnnotations.size());

        // a hook of a method the class still has keeps the game's class
        ClassNode other = ae2Shape();
        other.invisibleAnnotations.get(0).values.set(1, new ArrayList<>(List.of(Type.getObjectType(source))));
        other.methods.clear();
        other.methods.add(inject("codec", "(" + CIR + ")V", "codec"));
        assertEquals(false, Mixin1201.moveWhole(other, new Mixin1201.Stats(), java.util.Map.of()));
        assertEquals(List.of(source), Mixin1201.targetsOf(other));
    }

    /** Abnormals Core's AdvancementBuilderMixin: the point where 1.16 made the builder, with the values read before it. */
    @Test
    void aHookOfTheOldAdvancementReaderMovesToTheLayersWithItsLocals() {
        String builder = "net/minecraft/advancements/Advancement$Builder";
        ClassNode node = ae2Shape();
        node.name = "test/AdvancementBuilderMixin";
        node.superName = "java/lang/Object";
        node.version = Opcodes.V17;
        node.invisibleAnnotations.get(0).values.set(1, new ArrayList<>(List.of(Type.getObjectType(builder))));
        node.methods.clear();
        MethodNode hook = inject("modifyBuilder", "(Lcom/google/gson/JsonObject;Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyDeserializationContext;" + CIR
                + "Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/advancements/DisplayInfo;Lnet/minecraft/advancements/AdvancementRewards;Ljava/util/Map;"
                + "Lcom/google/gson/JsonArray;[[Ljava/lang/String;)V", "fromJson");
        List<Object> values = hook.visibleAnnotations.get(0).values;
        ((AnnotationNode) ((List<?>) values.get(3)).get(0)).values = new ArrayList<>(List.of("value", "NEW", "target", builder));
        values.add("locals");
        values.add(new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT"});
        node.methods.add(hook);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(node, java.util.Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertEquals(List.of(), st.dropped);
        assertEquals(List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/AdvancementJson1201"), Mixin1201.targetsOf(node));
        AnnotationNode at = (AnnotationNode) ((List<?>) values.get(3)).get(0);
        assertEquals(builder, at.values.get(at.values.indexOf("target") + 1), "the point is still the game's builder");
        assertTrue(node.methods.contains(hook) && hook.visibleAnnotations.size() == 1);
    }

    /** BYG 1.3.5's shape: the head of both generator methods, selected by name only. */
    @Test
    void theGeneratorHooksOfTheNetherAndTheEndMoveOntoTheStandIns() {
        ClassNode node = ae2Shape();
        node.methods.clear();
        String handler = "(Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;J" + CIR + ")V";
        node.methods.add(inject("nether", handler, "defaultNetherGenerator"));
        node.methods.add(inject("end", handler, "defaultEndGenerator"));
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
        assertEquals(List.of("defaultNetherGenerator"), node.methods.get(0).visibleAnnotations.get(0).values.get(1));
        assertEquals(List.of("defaultEndGenerator"), node.methods.get(1).visibleAnnotations.get(0).values.get(1));
    }

    @Test
    void aMixinOfAnotherDimensionTypeMethodStays() {
        ClassNode node = ae2Shape();
        node.methods.add(inject("other", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", "createDragonFight()Z"));
        Mixin1201.standInBeforeMove(node, DIMENSION_TYPE, new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5"));
        assertNotEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(DIMENSION_TYPE), Mixin1201.targetsOf(node));
    }
}
