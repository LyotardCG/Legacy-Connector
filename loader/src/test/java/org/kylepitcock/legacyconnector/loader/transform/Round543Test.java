package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** #531 audit gaps (DragonFireball constructor, MobEffectInstance.save, Recipe.getId), #541 (MobBucketItem.getFishType override) and #543 (GeckoLib mclib Constant). */
class Round543Test implements Opcodes {
    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static void apply(ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
    }

    private static boolean calls(MethodNode m, String owner, String name) {
        for (var in : m.instructions) if (in instanceof MethodInsnNode c && c.owner.endsWith(owner) && c.name.equals(name)) return true;
        return false;
    }

    @Test
    void dragonFireballConstructorWithThreeDoublesGoesThroughTheHelper() {
        ClassNode n = cls("mod/Spawner", "java/lang/Object");
        MethodNode m = new MethodNode(ACC_PUBLIC, "make", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Ljava/lang/Object;", null, null);
        m.instructions.add(new TypeInsnNode(NEW, "net/minecraft/world/entity/projectile/DragonFireball"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 2));
        m.instructions.add(new InsnNode(DCONST_0));
        m.instructions.add(new InsnNode(DCONST_0));
        m.instructions.add(new InsnNode(DCONST_0));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, "net/minecraft/world/entity/projectile/DragonFireball", "<init>",
                "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;DDD)V", false));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 9;
        m.maxLocals = 3;
        n.methods.add(m);
        apply(n);
        assertEquals(true, calls(m, "migrate/RoundCompat", "newDragonFireball"));
        for (var in : m.instructions)
            if (in instanceof MethodInsnNode c && c.name.equals("<init>")) throw new AssertionError("constructor left: " + c.owner + c.desc);
    }

    @Test
    void effectInstanceSubclassOverridingSaveGetsTheNewSignature() {
        ClassNode n = cls("mod/MagicEffect", "net/minecraft/world/effect/MobEffectInstance");
        MethodNode own = new MethodNode(ACC_PUBLIC, "save", "(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;", null, null);
        own.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        own.instructions.add(new InsnNode(ARETURN));
        own.maxStack = 1;
        own.maxLocals = 2;
        n.methods.add(own);
        apply(n);
        MethodNode bridge = n.methods.stream().filter(m -> m.name.equals("save") && m.desc.equals("()Lnet/minecraft/nbt/Tag;")).findFirst().orElse(null);
        assertNotNull(bridge);
        assertEquals(true, calls(bridge, "migrate/RoundCompat", "emptyTag"));
    }

    @Test
    void mobBucketGetFishTypeOverrideIsKeptOnTheStandIn() throws Exception {
        try (var in = ForwardStage.D_1201.open("mc-calls.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertTrue(t.contains("MobBucketItem\tgetFishType\t()Lnet/minecraft/world/entity/EntityType;\tRoundCompat\tfishType"));
        }
    }

    @Test
    void geckoLibMclibConstantMapsToTheMathValueConstant() throws Exception {
        try (var in = ForwardStage.D_1201.open("lib-classes.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertTrue(t.contains("com/eliotlash/mclib/math/Constant\tsoftware/bernie/geckolib/loading/math/value/Constant"));
        }
    }

    /** A multi-catch of two known exception types whose chains meet in the JDK (Exception and IllegalArgumentException) merges to Exception, not Object. */
    @Test
    void mergeOfKnownExceptionTypesMeetingInTheJdkIsTheirJdkAncestor() {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(cls("lib/EvaluationException", "java/lang/Exception"));
        h.add(cls("lib/PartStateException", "java/lang/IllegalArgumentException"));
        assertEquals("java/lang/Exception", h.commonSuperClass("lib/EvaluationException", "lib/PartStateException", () -> "java/lang/Object"));
        assertEquals("java/lang/Exception", h.commonSuperClass("lib/PartStateException", "lib/EvaluationException", () -> "java/lang/Object"));
    }

    /** A class of a native 1.21.1 library (not a peer) merged with its Minecraft superclass is that class, not Object (Tetra's DisabledSlot and Slot). */
    @Test
    void mergeOfNativeLibraryClassAndItsMinecraftSuperclassIsTheMinecraftClass(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path jar = dir.resolve("native-lib.jar");
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(0);
        w.visit(org.objectweb.asm.Opcodes.V21, org.objectweb.asm.Opcodes.ACC_PUBLIC, "nlib/gui/DisabledSlot", null, "net/minecraft/world/inventory/Slot", null);
        w.visitEnd();
        try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
            out.putNextEntry(new java.util.zip.ZipEntry("nlib/gui/DisabledSlot.class"));
            out.write(w.toByteArray());
            out.closeEntry();
        }
        NativeClasses1201.setJars(java.util.List.of(jar));
        try {
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            assertEquals("net/minecraft/world/inventory/Slot", h.commonSuperClass("nlib/gui/DisabledSlot", "net/minecraft/world/inventory/Slot", () -> "java/lang/Object"));
            assertEquals("net/minecraft/world/inventory/Slot", h.commonSuperClass("net/minecraft/world/inventory/Slot", "nlib/gui/DisabledSlot", () -> "java/lang/Object"));
        } finally {
            NativeClasses1201.setJars(java.util.List.of());
        }
    }

    /** #543: a ternary of a mod subclass and its library superclass (not in the set) merges to the library class, not Object (VerifyError "Bad return type"). */
    @Test
    void mergeOfModClassAndItsUnknownLibrarySuperclassIsTheLibraryClass() {
        ClassNode model = cls("mod/BabyModel", "lib/GeoModel");
        ClassNode mid = cls("mod/Mid", "mod/BabyModel");
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(model);
        h.add(mid);
        assertEquals("lib/GeoModel", h.commonSuperClass("mod/Mid", "lib/GeoModel", () -> "java/lang/Object"));
        assertEquals("lib/GeoModel", h.commonSuperClass("lib/GeoModel", "mod/BabyModel", () -> "java/lang/Object"));
    }

    @Test
    void citadelSendAndItemStackBufferRowsExist() throws Exception {
        try (var in = ForwardStage.D_1201.open("lib-calls.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            for (String m : new String[] {"Citadel\tsendMSGToAll\t(Ljava/lang/Object;)V\tCitadelCompat\tsendMSGToAll", "Citadel\tsendMSGToServer\t(Ljava/lang/Object;)V\tCitadelCompat\tsendMSGToServer",
                    "PacketBufferUtils\treadItemStack\t", "PacketBufferUtils\twriteItemStack\t"})
                org.junit.jupiter.api.Assertions.assertTrue(t.contains(m), m);
        }
    }

    /** #519: Alex's Caves post chains name the 1.20.1 vanilla programs blur and bumpy; 1.21.1 renamed the first and dropped the second. */
    @Test
    void removedVanillaPostProgramsAreRenamedOrShippedInTheModNamespace() {
        String json = "{\"targets\":[\"swap\",\"final\"],\"passes\":[{\"name\":\"blur\",\"intarget\":\"final\",\"outtarget\":\"swap\",\"uniforms\":[{\"name\":\"Radius\",\"values\":[32.0]}]},"
                + "{\"name\":\"bumpy\",\"intarget\":\"swap\",\"outtarget\":\"final\"},{\"name\":\"alexscaves:hologram\",\"intarget\":\"final\",\"outtarget\":\"swap\"}]}";
        var out = org.kylepitcock.legacyconnector.loader.resource.LegacyShaderConverter.restoreRemovedPostPrograms("alexscaves", "assets/alexscaves/shaders/post/irradiated.json", json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        org.junit.jupiter.api.Assertions.assertNotNull(out);
        String main = new String(out.get(0).data(), java.nio.charset.StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertTrue(main.contains("\"name\":\"minecraft:box_blur\""));
        org.junit.jupiter.api.Assertions.assertTrue(main.contains("\"name\":\"alexscaves:bumpy\""));
        org.junit.jupiter.api.Assertions.assertTrue(main.contains("alexscaves:hologram"));
        java.util.Set<String> paths = new java.util.HashSet<>();
        for (var o : out) paths.add(o.path());
        org.junit.jupiter.api.Assertions.assertTrue(paths.contains("assets/alexscaves/shaders/program/bumpy.json") && paths.contains("assets/alexscaves/shaders/program/bumpy.fsh") && paths.contains("assets/alexscaves/shaders/program/bumpy.vsh"));
        org.junit.jupiter.api.Assertions.assertNull(org.kylepitcock.legacyconnector.loader.resource.LegacyShaderConverter.restoreRemovedPostPrograms("x", "p", "{\"passes\":[{\"name\":\"blit\"}]}".getBytes()));
    }

    /** #519: a mixin reads AdvancementWidget.advancement (absent in 1.21.1); the read is answered by the row, not by aconst_null. */
    @Test
    void absentAdvancementWidgetFieldReadIsAnsweredByTheRow() {
        ClassNode n = cls("mod/TabMixin", "java/lang/Object");
        MethodNode m = new MethodNode(ACC_PUBLIC, "hook", "(Lnet/minecraft/client/gui/screens/advancements/AdvancementWidget;)Ljava/lang/Object;", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, "net/minecraft/client/gui/screens/advancements/AdvancementWidget", "advancement", "Lnet/minecraft/advancements/AdvancementHolder;"));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 1;
        m.maxLocals = 2;
        n.methods.add(m);
        apply(n);
        assertEquals(true, calls(m, "migrate/RoundCompat", "widgetAdvancement"));
    }
}
