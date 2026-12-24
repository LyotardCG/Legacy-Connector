package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.19.2 {@code BlockModel} subclass baking its own quads overrides {@code bake(bakery, owner, sprites, state, location, guiLight)}: with the
 * 1.19.2 chain's tables it gets 1.21.1's five-argument bake, which calls its own with the bakery behind the baker and the owner model's name.
 */
class BlockModelBakeBridge1192Test implements Opcodes {
    private static final String MODEL = "net/minecraft/client/renderer/block/model/BlockModel";
    private static final String COMPAT = "org/kylepitcock/legacyconnector/v1_20_1/migrate/MixinTargetClientCompat";

    @Test
    void aModelSubclassOfA1192JarIsAskedThroughTheFiveArgumentBake() {
        String tail = "L" + MODEL + ";Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;";
        String ret = "Lnet/minecraft/client/resources/model/BakedModel;";
        String old = "(Lnet/minecraft/client/resources/model/ModelBakery;" + tail + "Lnet/minecraft/resources/ResourceLocation;Z)" + ret;
        String now = "(Lnet/minecraft/client/resources/model/ModelBaker;" + tail + "Z)" + ret;
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/OwnQuadsModel";
        n.superName = MODEL;
        MethodNode bake = new MethodNode(ACC_PUBLIC, "bake", old, null, null);
        bake.instructions.add(new InsnNode(ACONST_NULL));
        bake.instructions.add(new InsnNode(ARETURN));
        n.methods.add(bake);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        MethodNode bridge = null;
        for (MethodNode m : n.methods) if (m.name.equals("bake") && m.desc.equals(now)) bridge = m;
        assertNotNull(bridge, "the five-argument bake must be bridged");
        int bakery = 0, name = 0, own = 0;
        for (AbstractInsnNode in : bridge.instructions) {
            if (!(in instanceof MethodInsnNode c)) continue;
            if (c.owner.equals(COMPAT) && c.name.equals("bakeryOf")) bakery++;
            if (c.owner.equals(COMPAT) && c.name.equals("modelNameOf")) name++;
            if (c.owner.equals(n.name) && c.name.equals("bake") && c.desc.equals(old)) own++;
        }
        assertEquals(1, bakery, "the bakery comes from the baker");
        assertEquals(1, name, "the location is the owner model's name");
        assertEquals(1, own, "the bridge calls the model's own bake");
    }
}
