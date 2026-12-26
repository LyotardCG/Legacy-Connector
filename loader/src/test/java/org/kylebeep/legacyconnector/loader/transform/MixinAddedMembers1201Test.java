package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A member a mixin adds under a name 1.21.1's class has by now ({@link MixinAddedMembers1201}); the mixins are made here, the game's members are the real index. */
class MixinAddedMembers1201Test implements Opcodes {
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    private static final String PROPERTIES = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";

    private final List<String> notes = new ArrayList<>();

    private static ClassNode type(String name, int access, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = access;
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of(interfaces));
        return n;
    }

    private static ClassNode mixin(String name, String target, String... interfaces) {
        ClassNode n = type(name, ACC_PUBLIC, interfaces);
        AnnotationNode a = new AnnotationNode(MIXIN + "Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static List<AnnotationNode> marks(String... names) {
        List<AnnotationNode> out = new ArrayList<>();
        for (String s : names) out.add(new AnnotationNode(MIXIN + s + ";"));
        return out;
    }

    private static FieldNode field(ClassNode n, String name, String desc, String... marks) {
        FieldNode f = new FieldNode(ACC_PRIVATE, name, desc, null, null);
        f.visibleAnnotations = marks(marks);
        n.fields.add(f);
        return f;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc, String... marks) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.visibleAnnotations = marks(marks);
        if ((access & ACC_ABSTRACT) == 0) {
            Type r = Type.getReturnType(desc);
            if (r.getSort() != Type.VOID) m.instructions.add(new InsnNode(r.getSort() == Type.FLOAT ? FCONST_0 : r.getSort() == Type.OBJECT ? ACONST_NULL : ICONST_0));
            m.instructions.add(new InsnNode(r.getOpcode(IRETURN)));
            m.maxLocals = 8;
            m.maxStack = 2;
        }
        n.methods.add(m);
        return m;
    }

    private static MethodInsnNode call(ClassNode n, int op, String owner, String name, String desc) {
        MethodNode m = method(n, ACC_PUBLIC, "caller" + n.methods.size(), "()V");
        MethodInsnNode c = new MethodInsnNode(op, owner, name, desc, op == INVOKEINTERFACE);
        m.instructions.insert(c);
        m.instructions.insert(new VarInsnNode(ALOAD, 0));
        return c;
    }

    /** Runs the pass; {@code srg}: "class.member" to the name the jar has for it. An unrelated SRG field makes the jar one of SRG names. */
    private int run(Map<String, String> srg, Set<String> gameNames, ClassNode... classes) {
        ClassNode other = mixin("m/Other", "net/minecraft/world/item/Item");
        field(other, "lc$none", "I", "Shadow");
        List<ClassNode> nodes = new ArrayList<>(List.of(classes));
        nodes.add(other);
        Map<String, byte[]> raw = new HashMap<>();
        for (ClassNode n : nodes) {
            Map<Object, String> kept = new HashMap<>();
            for (FieldNode f : n.fields) {
                kept.put(f, f.name);
                f.name = n == other ? "field_1_a" : srg.getOrDefault(n.name + "." + f.name, f.name);
            }
            for (MethodNode m : n.methods) {
                kept.put(m, m.name);
                m.name = srg.getOrDefault(n.name + "." + m.name, m.name);
            }
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            raw.put(n.name, w.toByteArray());
            for (FieldNode f : n.fields) f.name = kept.get(f);
            for (MethodNode m : n.methods) m.name = kept.get(m);
        }
        var names = MixinAddedMembers1201.RawNames.of(raw);
        assertTrue(names.srgNamed());
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes) {
            h.add(n);
            names.translated(n.name, n);
        }
        return MixinAddedMembers1201.apply(nodes, h, names, () -> gameNames, Map.of(), notes);
    }

    @Test
    void fieldNamedLikeOneOfAnAncestorOfTheTarget() {
        ClassNode block = mixin("m/BlockMixin", BLOCK);
        FieldNode f = field(block, "properties", PROPERTIES, "Unique");
        MethodNode get = method(block, ACC_PUBLIC, "ownProperties", "()" + PROPERTIES);
        FieldInsnNode read = new FieldInsnNode(GETFIELD, "m/BlockMixin", "properties", PROPERTIES);
        get.instructions.insert(read);
        // another mixin of the mod that means the added field, one that means the game's, an accessor, and a mixin that extends the first
        ClassNode second = mixin("m/Second", BLOCK);
        FieldNode shadow = field(second, "properties", PROPERTIES, "Shadow");
        ClassNode third = mixin("m/Third", BLOCK);
        FieldNode games = field(third, "properties", PROPERTIES, "Shadow");
        ClassNode accessor = mixin("m/Access", BLOCK);
        accessor.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        MethodNode getter = method(accessor, ACC_PUBLIC | ACC_ABSTRACT, "getProperties", "()" + PROPERTIES, "gen/Accessor");
        ClassNode sub = mixin("m/Sub", "net/minecraft/world/level/block/SlabBlock");
        sub.superName = "m/BlockMixin";
        MethodNode use = method(sub, ACC_PRIVATE, "use", "()V");
        FieldInsnNode inherited = new FieldInsnNode(GETFIELD, "m/Sub", "properties", PROPERTIES);
        use.instructions.insert(inherited);
        run(Map.of("m/Third.properties", "field_149771_c"), Set.of(), block, second, third, accessor, sub);
        String to = "properties$lc$BlockMixin";
        assertEquals(to, f.name);
        assertEquals(to, read.name);
        assertEquals(to, shadow.name);
        assertEquals("properties", games.name);
        assertEquals(List.of("value", to), getter.visibleAnnotations.get(0).values);
        assertEquals(to, inherited.name);
        assertTrue(notes.stream().anyMatch(n -> n.contains("BlockBehaviour")), notes.toString());
    }

    @Test
    void fieldWithoutAClashStays() {
        ClassNode block = mixin("m/BlockMixin", BLOCK);
        // the JVM finds a field by name and type
        FieldNode otherType = field(block, "properties", "I", "Unique");
        FieldNode free = field(block, "noSuchField", PROPERTIES, "Unique");
        FieldNode shadow = field(block, "properties", PROPERTIES, "Shadow");
        assertEquals(0, run(Map.of("m/BlockMixin.shadow", "x"), Set.of(), block));
        assertEquals("properties", otherType.name);
        assertEquals("noSuchField", free.name);
        assertEquals("properties", shadow.name);
    }

    @Test
    void privateMethodNamedLikeTheGamesAndAnOverrideWithItsSrgName() {
        ClassNode living = mixin("m/LivingMixin", LIVING);
        MethodNode own = method(living, ACC_PRIVATE, "baseTick", "()V");
        MethodInsnNode call = call(living, INVOKESPECIAL, "m/LivingMixin", "baseTick", "()V");
        ClassNode override = mixin("m/OverrideMixin", LIVING);
        MethodNode meant = method(override, ACC_PUBLIC, "baseTick", "()V");
        run(Map.of("m/OverrideMixin.baseTick", "func_70030_z"), Set.of("baseTick"), living, override);
        assertEquals("baseTick$lc$LivingMixin", own.name);
        assertEquals("baseTick$lc$LivingMixin", call.name);
        assertEquals("baseTick", meant.name);
    }

    @Test
    void duckMethodASubclassOfTheTargetHas() {
        ClassNode duck = type("m/Duck", ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT);
        method(duck, ACC_PUBLIC | ACC_ABSTRACT, "getMaxHealth", "()F");
        ClassNode entity = mixin("m/EntityMixin", ENTITY, "m/Duck");
        MethodNode m = method(entity, ACC_PUBLIC, "getMaxHealth", "()F");
        ClassNode user = type("m/User", ACC_PUBLIC);
        MethodInsnNode call = call(user, INVOKEINTERFACE, "m/Duck", "getMaxHealth", "()F");
        run(Map.of(), Set.of(), duck, entity, user);
        String to = "getMaxHealth$lc$Duck";
        assertEquals(to, m.name);
        assertEquals(to, call.name);
        MethodNode old = duck.methods.get(0), added = duck.methods.get(1);
        assertEquals("getMaxHealth", old.name);
        assertEquals(to, added.name);
        assertEquals(0, added.access & ACC_ABSTRACT);
        MethodInsnNode forwards = null;
        for (var in : added.instructions) if (in instanceof MethodInsnNode i) forwards = i;
        assertNotNull(forwards);
        assertEquals("getMaxHealth", forwards.name);
    }

    @Test
    void publicMethodsNotKnownToBeTheModsOwnStay() {
        ClassNode entity = mixin("m/EntityMixin", ENTITY);
        // Forge patched it into the class: maybe the override the mod meant
        MethodNode forge = method(entity, ACC_PUBLIC, "getPersistentData", "()Lnet/minecraft/nbt/CompoundTag;");
        MethodNode vanilla = method(entity, ACC_PUBLIC, "isSwimming", "()Z");
        MethodNode string = method(entity, ACC_PUBLIC, "toString", "()Ljava/lang/String;");
        run(Map.of(), Set.of("isSwimming"), entity);
        assertEquals("getPersistentData", forge.name);
        assertEquals("isSwimming$lc$EntityMixin", vanilla.name);
        assertEquals("toString", string.name);
        assertTrue(notes.stream().anyMatch(n -> n.contains("getPersistentData") && n.contains("left as it is")), notes.toString());
    }

    @Test
    void classMixinOfAClassThatIsAnInterfaceNow() {
        ClassNode tags = mixin("m/TagCollectionMixin", "org/kylebeep/legacyconnector/v1_17_1/migrate/TagCollection1171");
        field(tags, "registry", "Lnet/minecraft/core/Registry;", "Unique");
        Mixin1201.Stats st = new Mixin1201.Stats();
        st.source = "1.15.2";
        Mixin1201.apply(tags, Map.of(), new Mc1201Hierarchy().add(tags), Mc1201Tables.forSource("1.15.2"), st);
        assertTrue(st.droppedClasses.contains("m/TagCollectionMixin"), st.repair.notes.toString());
        assertTrue(st.dropped.get(0).contains("LegacyTagCollection1152"), st.dropped.toString());
        assertFalse(Mixin1201.isMixin(tags));
    }
}
