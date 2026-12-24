package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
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

/**
 * A mixin extending a mixin of Entity uses its superclass's shadows ({@code this.random}, {@code this.remove()}): those that 1.21.1's Entity lacks with that
 * shape take Entity as owner, so the table rewrites (Random to RandomSource, remove() to discard()) reach them; a shadow 1.21.1 still has stays.
 */
class InheritedShadows1201Test implements Opcodes {
    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String ARROW = "net/minecraft/world/entity/projectile/AbstractArrow";

    @Test
    void inheritedShadowsThe1211TargetLacksTakeTheTargetAsOwner() {
        ClassNode base = mixin("m/EntityMixin", "java/lang/Object", ENTITY);
        base.fields.add(shadow(new FieldNode(ACC_PUBLIC, "random", "Ljava/util/Random;", null, null)));
        base.fields.add(shadow(new FieldNode(ACC_PUBLIC, "tickCount", "I", null, null)));
        MethodNode remove = new MethodNode(ACC_PUBLIC, "remove", "()V", null, null);
        remove.instructions.add(new InsnNode(RETURN));
        base.methods.add(shadowed(remove));
        ClassNode sub = mixin("m/ArrowMixin", base.name, ARROW);
        MethodNode m = new MethodNode(ACC_PRIVATE, "onHit", "()V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, sub.name, "random", "Ljava/util/Random;"));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, sub.name, "tickCount", "I"));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, sub.name, "remove", "()V", false));
        m.instructions.add(new InsnNode(RETURN));
        sub.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(base);
        h.add(sub);
        assertEquals(2, InheritedShadows1201.apply(sub, h));
        List<String> owners = new ArrayList<>();
        for (var in : m.instructions) {
            if (in instanceof FieldInsnNode f) owners.add(f.owner + "." + f.name);
            if (in instanceof MethodInsnNode c) owners.add(c.owner + "." + c.name);
        }
        assertEquals(List.of(ENTITY + ".random", sub.name + ".tickCount", ENTITY + ".remove"), owners);
    }

    @Test
    void aMixinWithoutMixinSuperclassesIsLeftAlone() {
        ClassNode plain = mixin("m/Plain", "java/lang/Object", ENTITY);
        MethodNode m = new MethodNode(ACC_PRIVATE, "x", "()V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, plain.name, "remove", "()V", false));
        m.instructions.add(new InsnNode(RETURN));
        plain.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(plain);
        assertEquals(0, InheritedShadows1201.apply(plain, h));
    }

    private static ClassNode mixin(String name, String superName, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = name;
        n.superName = superName;
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static FieldNode shadow(FieldNode f) {
        f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        return f;
    }

    private static MethodNode shadowed(MethodNode m) {
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        return m;
    }
}
