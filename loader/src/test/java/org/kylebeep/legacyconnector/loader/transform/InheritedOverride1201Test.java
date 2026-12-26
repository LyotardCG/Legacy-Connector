package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An {@code @Inject} into a method the 1.21.1 class only inherits (a 1.16 mod's head hook of {@code Boat.hurt}; 1.21.1's Boat inherits it from
 * {@code VehicleEntity}): the layer adds a mixin of that class beside the mod's, holding a public override that calls the inherited method, so the
 * injection has a method to land in ({@code Mixin1201.inheritedOverrides}). Injections inside the method body, and methods that are final above, stay out.
 */
class InheritedOverride1201Test implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String BOAT = "net/minecraft/world/entity/vehicle/Boat";
    private static final String VEHICLE = "net/minecraft/world/entity/vehicle/VehicleEntity";
    private static final String HURT = "(Lnet/minecraft/world/damagesource/DamageSource;F)Z";

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode handler(ClassNode n, String desc) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "onHurt", desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 6;
        m.maxStack = 2;
        n.methods.add(m);
        return m;
    }

    private static void inject(MethodNode m, String selector, String at, String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(target == null ? List.of("value", at) : List.of("value", at, "target", target));
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point))));
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(a);
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    @Test
    void headInjectionIntoAnInheritedMethodGetsAnOverrideCallingTheInheritedOne() {
        ClassNode n = mixin("m/BoatMixin", BOAT);
        inject(handler(n, "(Lnet/minecraft/world/damagesource/DamageSource;F" + CIR + ")V"), "hurt" + HURT, "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(1, n.methods.get(0).invisibleAnnotations.size(), "the injection stays");
        assertEquals(List.of("m/BoatMixin$LcInherited1"), st.addedClasses.get("m/BoatMixin"));
        ClassNode added = st.addedNodes.get(0);
        assertEquals(List.of(BOAT), Mixin1201.targetsOf(added));
        assertEquals(VEHICLE, added.superName, "a mixin of Boat extending Boat's superclass, so super calls resolve");
        MethodNode override = added.methods.get(0);
        assertEquals("hurt", override.name);
        assertEquals(HURT, override.desc);
        assertEquals(ACC_PUBLIC, override.access);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : override.instructions) if (in instanceof MethodInsnNode mi) call = mi;
        assertEquals(INVOKESPECIAL, call.getOpcode());
        assertEquals(VEHICLE + ".hurt" + HURT, call.owner + "." + call.name + call.desc);
        assertEquals(IRETURN, override.instructions.getLast().getOpcode());
        // listed after the mod's mixin in its config section
        String json = Mixin1201.config("{\"package\":\"m\",\"mixins\":[\"BoatMixin\"]}", java.util.Set.of(), st.addedClasses, null);
        assertTrue(json.contains("\"BoatMixin\",\"BoatMixin$LcInherited1\""), json);
    }

    @Test
    void injectionInsideTheBodyWithoutARowPlacingThePointGetsNoCopy() {
        // the loader does not read 1.21.1 bodies: a call point no row places in the inherited body stays dropped, with that reason
        ClassNode n = mixin("m/BoatMixin", BOAT);
        inject(handler(n, "(Lnet/minecraft/world/damagesource/DamageSource;F" + CIR + ")V"), "hurt" + HURT, "INVOKE",
                "Lnet/minecraft/world/entity/vehicle/Boat;markHurt()V");
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty(), "no override or copy for an unplaced point inside the body");
        String why = st.repair.droppedTargets + " " + st.repair.notes + " " + st.dropped;
        assertTrue(why.contains("no row places it in the inherited 1.21.1 body"), why);
    }

    @Test
    void quarkStyleRemoveHookOfBoatDamageMovesToTheDiscardAndDestroyCallsOfTheCopiedBody() {
        // 1.16 BoatEntity.attackEntityFrom ended in remove(); 1.21.1's VehicleEntity.hurt discards (creative) or destroys (drops, then kill)
        ClassNode n = mixin("m/BoatMixin", BOAT);
        inject(handler(n, "(" + CIR + ")V"), "hurt" + HURT, "INVOKE", "Lnet/minecraft/world/entity/vehicle/Boat;remove()V");
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped + " " + st.repair.notes);
        List<String> targets = new ArrayList<>();
        for (AnnotationNode a : n.methods.get(0).invisibleAnnotations)
            for (int i = 0; i + 1 < a.values.size(); i += 2)
                if ("at".equals(a.values.get(i)))
                    for (Object o : (List<?>) a.values.get(i + 1)) {
                        AnnotationNode at = (AnnotationNode) o;
                        targets.add((String) at.values.get(at.values.indexOf("target") + 1));
                    }
        assertEquals(List.of("Lnet/minecraft/world/entity/vehicle/VehicleEntity;discard()V",
                "Lnet/minecraft/world/entity/vehicle/VehicleEntity;destroy(Lnet/minecraft/world/damagesource/DamageSource;)V"), targets, st.repair.notes.toString());
        assertEquals(1, st.addedNodes.size(), "the copy of VehicleEntity.hurt is asked for");
        ClassNode added = st.addedNodes.get(0);
        assertTrue(added.methods.isEmpty(), "no super-calling override: the copy replaces it");
        AnnotationNode marker = null;
        for (AnnotationNode a : added.invisibleAnnotations) if (Mixin1201.INHERITED_BODIES.equals(a.desc)) marker = a;
        assertEquals(List.of("hurt" + HURT), marker.values.get(1));
    }

    @Test
    void finalInheritedMethodGetsNoOverride() {
        // Entity.discard() is final in 1.21.1: an override of it in Boat would fail the class
        McHostIndex1201 idx = new McHostIndex1201(new Mc1201Hierarchy());
        assertEquals(null, idx.overridableFrom(BOAT, "discard", "()V"));
        assertEquals(VEHICLE, idx.overridableFrom(BOAT, "hurt", HURT));
        ClassNode n = mixin("m/BoatMixin", BOAT);
        MethodNode h = handler(n, "(" + CI + ")V");
        h.name = "onDiscard";
        inject(h, "discard()V", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty(), "no override of a final method");
    }

    @Test
    void headHookOfTheOldSpawnListLandsInAnOverrideOfTheNewOne() {
        // a 1.16 structure-mob hook: HEAD of NoiseChunkGenerator.getMobsAt(Biome, ...) -> List; 1.21.1's noise generator only inherits
        // ChunkGenerator.getMobsAt(Holder, ...) -> WeightedRandomList. The M row retypes the injection, the override holds it.
        String gen = "net/minecraft/world/level/levelgen/NoiseBasedChunkGenerator";
        String rest = "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/core/BlockPos;";
        String oldDesc = "(Lnet/minecraft/world/level/biome/Biome;" + rest + ")Ljava/util/List;";
        String newDesc = "(Lnet/minecraft/core/Holder;" + rest + ")Lnet/minecraft/util/random/WeightedRandomList;";
        ClassNode n = mixin("m/SpawnMixin", gen);
        MethodNode h = handler(n, "(Lnet/minecraft/world/level/biome/Biome;" + rest + CIR + ")V");
        h.name = "structureMobs";
        inject(h, "getMobsAt" + oldDesc, "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped + " " + st.repair.notes);
        boolean override = false;
        for (ClassNode added : st.addedNodes)
            for (MethodNode m : added.methods) override |= m.name.equals("getMobsAt") && m.desc.equals(newDesc);
        assertTrue(override, "an override of getMobsAt" + newDesc + " in " + st.addedClasses + " " + st.repair.notes);
    }
}
