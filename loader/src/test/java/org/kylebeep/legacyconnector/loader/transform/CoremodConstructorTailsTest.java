package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A coremod's call inserted at the end of a constructor (Player API's afterLocalConstructing) runs at the end of the shim class's constructors. */
class CoremodConstructorTailsTest {
    private static final String OWNER = "net/minecraft/client/entity/EntityPlayerSP";
    private static final String DESC = "(Lnet/minecraft/client/Minecraft;I)V";

    /** {@code <init>(Minecraft, int)}: super(), this.x = dim, [inserted], return. */
    private static ClassNode player(boolean inserted, boolean branch) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", null);
        MethodNode init = (MethodNode) c.visitMethod(Opcodes.ACC_PUBLIC, "<init>", DESC, null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ILOAD, 2);
        init.visitFieldInsn(Opcodes.PUTFIELD, OWNER, "dimension", "I");
        if (inserted) {
            Label skip = new Label();
            if (branch) {
                init.visitVarInsn(Opcodes.ILOAD, 2);
                init.visitJumpInsn(Opcodes.IFEQ, skip);
            }
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitVarInsn(Opcodes.ALOAD, 1);
            init.visitVarInsn(Opcodes.ILOAD, 2);
            init.visitMethodInsn(Opcodes.INVOKESTATIC, "api/Api", "afterLocalConstructing", "(Ljava/lang/Object;Lnet/minecraft/client/Minecraft;I)V", false);
            if (branch) init.visitLabel(skip);
        }
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(4, 3);
        return c;
    }

    @Test
    void aStraightLineCallBeforeTheReturnIsATail() {
        List<String> why = new ArrayList<>();
        var tails = CoremodConstructorTails.find(player(false, false), player(true, false), why);
        assertEquals(1, tails.size(), why.toString());
        assertEquals(DESC, tails.get(0).desc());
        assertEquals(4, tails.get(0).code().size());

        ClassNode mixin = new ClassNode();
        mixin.name = "mcc_coremod/jx/EntityPlayerSPAdditions";
        CoremodConstructorTails.apply(mixin, OWNER, tails.get(0), 0, code -> { });
        MethodNode body = mixin.methods.stream().filter(m -> m.name.equals("mcc$ctorTail$0")).findFirst().orElseThrow();
        assertEquals(DESC, body.desc);
        MethodNode handler = mixin.methods.stream().filter(m -> m.name.equals("mcc$ctorTail$0$inject")).findFirst().orElseThrow();
        assertEquals("Lorg/spongepowered/asm/mixin/injection/Inject;", handler.visibleAnnotations.get(0).desc);
        assertTrue(handler.visibleAnnotations.get(0).values.toString().contains("<init>"));
        boolean takes = false, calls = false;
        for (var i : handler.instructions) {
            if (i instanceof MethodInsnNode m && m.name.equals(CoremodConstructorTails.TAKE) && m.owner.equals(OWNER)
                    && m.desc.equals("(Ljava/lang/String;)[Ljava/lang/Object;") && m.getPrevious() instanceof org.objectweb.asm.tree.LdcInsnNode ldc && DESC.equals(ldc.cst)) takes = true;
            if (i instanceof MethodInsnNode m && m.name.equals("mcc$ctorTail$0") && m.owner.equals(mixin.name)) calls = true;
        }
        assertTrue(takes && calls, "the handler takes the legacy arguments from the shim object and runs the tail");
    }

    @Test
    void codeAfterTheSuperCallRunsFirst() {
        // Player API: this.api = create(this) right after super(), afterLocalConstructing(...) before the return
        ClassNode after = player(true, false);
        var init = after.methods.get(0);
        AbstractInsnNode superCall = null;
        for (var i : init.instructions) if (i instanceof MethodInsnNode m && m.name.equals("<init>")) superCall = i;
        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "api/Api", "create", "(Ljava/lang/Object;)Lapi/Api;", false));
        head.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "api", "Lapi/Api;"));
        init.instructions.insert(superCall, head);
        List<String> why = new ArrayList<>();
        var tails = CoremodConstructorTails.find(player(false, false), after, why);
        assertEquals(1, tails.size(), why.toString());
        List<String> calls = new ArrayList<>();
        for (var i : tails.get(0).code()) if (i instanceof MethodInsnNode m) calls.add(m.name);
        assertEquals(List.of("create", "afterLocalConstructing"), calls);
        assertEquals(8, tails.get(0).code().size());
    }

    private static InsnList newMap(String field) {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(Opcodes.ALOAD, 0));
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/google/common/collect/Maps", "newHashMap", "()Ljava/util/HashMap;", false));
        l.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, field, "Ljava/util/Map;"));
        return l;
    }

    /** Nether API's TransformerBiome: this.blocks = newHashMap(), this.entities = newHashMap() inserted around the constructor's first instruction. */
    @Test
    void fieldsFilledBeforeTheSuperCallAreFilled() {
        for (boolean afterFirst : new boolean[] {true, false}) {
            for (boolean tail : new boolean[] {false, true}) {
                ClassNode after = player(tail, false);
                var code = after.methods.get(0).instructions;
                AbstractInsnNode first = code.getFirst(); // aload 0 of the super call (no debug label), or the place before it (a label is first)
                InsnList maps = newMap("blocks");
                maps.add(newMap("entities"));
                if (afterFirst) code.insert(first, maps);
                else code.insertBefore(first, maps);
                List<String> why = new ArrayList<>();
                var tails = CoremodConstructorTails.find(player(false, false), after, why);
                assertEquals(1, tails.size(), why.toString());
                List<String> does = new ArrayList<>();
                for (var i : tails.get(0).code()) {
                    if (i instanceof FieldInsnNode f) does.add(f.name);
                    if (i instanceof MethodInsnNode m) does.add(m.name);
                }
                List<String> expected = new ArrayList<>(List.of("newHashMap", "blocks", "newHashMap", "entities"));
                if (tail) expected.add("afterLocalConstructing");
                assertEquals(expected, does);
                assertEquals(Opcodes.ALOAD, tails.get(0).code().getFirst().getOpcode(), "whole statements");
            }
        }
    }

    @Test
    void anArgumentOfTheSuperCallIsNotAPieceOfItsOwn() {
        ClassNode before = new ClassNode(), after = new ClassNode();
        for (ClassNode c : List.of(before, after)) {
            c.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, OWNER, null, "a/Base", null);
            MethodNode init = (MethodNode) c.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/String;)V", null, null);
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitVarInsn(Opcodes.ALOAD, 1);
            if (c == after) init.visitMethodInsn(Opcodes.INVOKESTATIC, "api/Api", "other", "(Ljava/lang/String;)Ljava/lang/String;", false);
            init.visitMethodInsn(Opcodes.INVOKESPECIAL, "a/Base", "<init>", "(Ljava/lang/String;)V", false);
            init.visitInsn(Opcodes.RETURN);
        }
        List<String> why = new ArrayList<>();
        assertTrue(CoremodConstructorTails.find(before, after, why).isEmpty());
        assertTrue(why.get(0).contains("changed before its end"), why.toString());
    }

    @Test
    void anythingElseIsLeftAlone() {
        List<String> why = new ArrayList<>();
        assertTrue(CoremodConstructorTails.find(player(false, false), player(true, true), why).isEmpty());
        assertTrue(why.get(0).contains("branches"), why.toString());

        // a change before the end
        ClassNode after = player(false, false);
        var init = after.methods.get(0);
        for (var i : init.instructions.toArray()) if (i.getOpcode() == Opcodes.ILOAD) init.instructions.insert(i, new org.objectweb.asm.tree.InsnNode(Opcodes.NOP));
        why.clear();
        assertTrue(CoremodConstructorTails.find(player(false, false), after, why).isEmpty());
        assertTrue(why.get(0).contains("changed before its end"), why.toString());

        // an unchanged constructor says nothing
        why.clear();
        assertTrue(CoremodConstructorTails.find(player(false, false), player(false, false), why).isEmpty());
        assertTrue(why.isEmpty());
    }

    private static final String SHIM = "legacyconnector/v1_7_10/";

    /** {@code <init>(<args>)}: super(), [Api.created(this, 1st argument)], return, of a class {@code owner}. */
    private static void constructor(ClassNode c, String desc, boolean inserted) {
        MethodNode init = (MethodNode) c.visitMethod(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 1);
        init.visitFieldInsn(Opcodes.PUTFIELD, c.name, "type", "Ljava/lang/String;");
        if (inserted) {
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitVarInsn(Opcodes.ALOAD, 1);
            init.visitMethodInsn(Opcodes.INVOKESTATIC, "api/Api", "created", "(Ljava/lang/Object;Ljava/lang/String;)V", false);
        }
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(4, 6);
    }

    private static ClassNode source(String name, boolean inserted, String... descs) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String d : descs) constructor(c, d, inserted);
        return c;
    }

    private static ShimIndex shim(String name, String superName, String... methods) {
        ClassInfo entity = new ClassInfo(SHIM + "net/minecraft/entity/Entity", "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC);
        entity.methods.put(CoremodConstructorTails.TAKE + "(Ljava/lang/String;)[Ljava/lang/Object;", Opcodes.ACC_PUBLIC);
        entity.methods.put("mcc$legacyConstructorArgs()[Ljava/lang/Object;", Opcodes.ACC_PROTECTED);
        ClassInfo c = new ClassInfo(SHIM + name, superName, List.of(), Opcodes.ACC_PUBLIC);
        for (String m : methods) c.methods.put(m, Opcodes.ACC_PUBLIC);
        return new ShimIndex(new HashMap<>(Map.of(entity.name, entity, c.name, c)));
    }

    private static Function<String, String> places(ShimIndex shim, String name) {
        return CoremodConstructorTails.places(shim, SHIM + name, CoremodInPlaceSwaps.selector(LegacyVersion.V1_7_10, shim));
    }

    @Test
    void theShimsOwnConstructorGivesItsArguments() {
        String name = "net/minecraft/util/DamageSource", one = "(Ljava/lang/String;)V", two = "(Ljava/lang/String;JLnet/minecraft/util/DamageSource;)V";
        String linked = "<init>(Ljava/lang/String;JL" + SHIM + name + ";)V";
        ShimIndex shim = shim(name, "java/lang/Object", "<init>" + one, linked);
        List<String> why = new ArrayList<>();
        var tails = CoremodConstructorTails.find(source(name, false, one, two), source(name, true, one, two), places(shim, name), why);
        assertEquals(2, tails.size(), why.toString()); // each constructor runs its own code
        assertEquals(List.of("<init>" + one, linked), tails.stream().map(CoremodConstructorTails.Tail::place).toList());

        ClassNode mixin = new ClassNode();
        mixin.name = "mcc_coremod/jx/DamageSourceAdditions";
        CoremodConstructorTails.apply(mixin, name, tails.get(1), 0, code -> { });
        MethodNode handler = mixin.methods.stream().filter(m -> m.name.equals("mcc$ctorTail$0$inject")).findFirst().orElseThrow();
        assertEquals("(Ljava/lang/String;JLnet/minecraft/util/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", handler.desc);
        assertTrue(handler.visibleAnnotations.get(0).values.toString().contains(linked));
        List<Integer> loads = new ArrayList<>();
        List<String> calls = new ArrayList<>();
        for (var i : handler.instructions) {
            if (i instanceof VarInsnNode v) loads.add(v.var);
            if (i instanceof MethodInsnNode m) calls.add(m.name + m.desc);
        }
        assertEquals(List.of(0, 1, 2, 4), loads, "a long takes two slots");
        assertEquals(List.of("mcc$ctorTail$0" + two), calls, "nothing is asked of the shim object");
    }

    @Test
    void aClassWithoutThatConstructorIsReported() {
        String name = "net/minecraft/util/DamageSource", desc = "(Ljava/lang/String;)V";
        List<String> why = new ArrayList<>();
        assertTrue(CoremodConstructorTails.find(source(name, false, desc), source(name, true, desc), places(shim(name, "java/lang/Object", "<init>()V"), name), why).isEmpty());
        assertTrue(why.toString().contains("no such constructor"), why.toString());
    }

    @Test
    void aShimClassThatGivesTheArgumentsKeepsDoingSo() {
        String player = "net/minecraft/entity/player/EntityPlayerMP", entity = SHIM + "net/minecraft/entity/Entity", desc = "(Ljava/lang/String;)V";
        assertEquals(CoremodConstructorTails.GIVEN, places(shim(player, entity, "<init>" + desc, "mcc$legacyConstructorArgs()[Ljava/lang/Object;"), player).apply(desc));
        // Entity's own method gives nothing: its other subclasses run the code in their constructor
        assertEquals("<init>" + desc, places(shim("net/minecraft/entity/item/EntityItem", entity, "<init>" + desc), "net/minecraft/entity/item/EntityItem").apply(desc));
    }

    @Test
    void aHookAPlaceOfTheRuntimeCallsDoesNotRunTwice() {
        String name = "net/minecraft/util/EntityDamageSource", desc = "(Ljava/lang/String;Lnet/minecraft/entity/Entity;)V";
        ShimIndex shim = shim(name, "java/lang/Object", "<init>(Ljava/lang/String;L" + SHIM + "net/minecraft/entity/Entity;)V");
        List<String> why = new ArrayList<>();
        assertTrue(CoremodConstructorTails.find(source(name, false, desc), source(name, true, desc), places(shim, name), why).isEmpty());
        assertTrue(why.toString().contains("a place of its own"), why.toString());
    }

    /** Every place of the runtime at an insertion into a constructor is in the list (a missing one would run its hook twice), and none is left over. */
    @Test
    void theListOfPlacesIsTheRuntimes() throws Exception {
        Path runtime = null;
        for (Path p = Path.of("").toAbsolutePath(); p != null && runtime == null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("src/main/java/org/kylebeep/legacyconnector/v1_7_10/bridge"))) runtime = p.resolve("src/main/java/org/kylebeep/legacyconnector");
        }
        assertNotNull(runtime, "the runtime's sources");
        Pattern key = Pattern.compile("\"([^\"]*<init>\\([^\"]*#(?:tail|after:)[^\"]*)\"");
        Set<String> found = new TreeSet<>(), left = new TreeSet<>(CoremodConstructorTails.REPLAYED);
        List<Path> files;
        try (var walk = Files.walk(runtime)) {
            files = walk.filter(p -> p.getFileName().toString().endsWith(".java")).toList();
        }
        for (Path p : files) {
            String text = Files.readString(p);
            if (!text.contains("CoremodSites")) continue;
            Matcher m = key.matcher(text);
            while (m.find()) found.add(m.group(1).replaceFirst("@\\d+$", ""));
        }
        assertTrue(found.size() > 5, "the search finds the places: " + found);
        for (String f : found) {
            // a key may start with a constant in the source (RP + "<init>(...)#tail")
            List<String> same = CoremodConstructorTails.REPLAYED.stream().filter(r -> r.endsWith(f)).toList();
            assertFalse(same.isEmpty(), "add to CoremodConstructorTails.REPLAYED: " + f);
            left.removeAll(same);
        }
        assertEquals(Set.of(), left, "no place of the runtime has these keys");
    }
}
