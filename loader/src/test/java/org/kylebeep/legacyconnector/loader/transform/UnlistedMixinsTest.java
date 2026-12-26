package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The loss report counts only mixins the game would have applied. */
class UnlistedMixinsTest {
    private static ClassNode mixin(String name, String parent) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, parent, null);
        c.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        return c;
    }

    private static final String OBJECT = "java/lang/Object";

    /** A config plugin whose getMixins() is these instructions. */
    private static ClassNode plugin(AbstractInsnNode... code) {
        ClassNode plugin = new ClassNode();
        plugin.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Plugin", null, OBJECT, null);
        MethodNode names = new MethodNode(Opcodes.ACC_PUBLIC, "getMixins", "()Ljava/util/List;", null, null);
        for (AbstractInsnNode in : code) names.instructions.add(in);
        names.instructions.add(new InsnNode(Opcodes.ARETURN));
        plugin.methods.add(names);
        return plugin;
    }

    @Test
    void onlyAMixinNothingListsIsUnlisted() {
        List<ClassNode> mixins = List.of(mixin("mod/mixin/Listed", "mod/mixin/Parent"), mixin("mod/mixin/Parent", "mod/mixin/Grandparent"),
                mixin("mod/mixin/Grandparent", OBJECT), mixin("mod/mixin/client/Hud", OBJECT), mixin("mod/mixin/Forgotten", OBJECT), mixin("other/Mixin", OBJECT));
        byte[] config = "{package:'mod.mixin', plugin:'mod.Plugin', mixins:[Listed], client:['client.Hud']}".getBytes();
        List<ClassNode> classes = new ArrayList<>(mixins);
        classes.add(plugin(new InsnNode(Opcodes.ACONST_NULL)));
        assertEquals(Set.of("mod/mixin/Forgotten"), UnlistedMixins.of(List.of(config), classes));
        assertEquals(Set.of(), UnlistedMixins.of(List.of(), classes), "no config: another jar's may list them");
        assertEquals(Set.of(), UnlistedMixins.of(List.of(config, "{".getBytes()), classes), "a config that cannot be read may list anything");
        // a plugin that looks for its mixins itself
        classes.set(classes.size() - 1, plugin(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/Scan", "find", "()Ljava/util/List;", false)));
        assertEquals(Set.of(), UnlistedMixins.of(List.of(config), classes));
        assertEquals(Set.of(), UnlistedMixins.of(List.of(config), mixins), "the plugin class is not in the jar");
    }

    @Test
    void theLossesOfAnUnlistedMixinLeaveTheCount() {
        Mixin1201.Stats st = new Mixin1201.Stats();
        st.dropped.add("mod/mixin/A (target gone)");
        st.repair.dropped = 1;
        st.repair.droppedTargets.add("method\ta\tb\tInject;");
        String counted = st.droppedSummary();
        UnlistedMixins.Mark mark = UnlistedMixins.Mark.of(st);
        st.dropped.add("mod/mixin/Forgotten (target gone)");
        st.repair.dropped++;
        st.repair.atDropped++;
        st.repair.droppedTargets.add("method\tc\td\tInject;");
        st.repair.notes.add("Mixin mod/mixin/Forgotten: x answers a default");
        mark.restore(st, "mod/mixin/Forgotten");
        assertEquals(counted, st.droppedSummary());
        assertEquals(1, st.repair.notes.size());
        st.dropped.add("mod/mixin/Forgotten (no such class)");
        st.refDropped.add("Mixin mod/mixin/Forgotten dropped: no such class");
        UnlistedMixins.forget(st, Set.of("mod/mixin/Forgotten"));
        assertEquals(counted, st.droppedSummary());
    }
}
