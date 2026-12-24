package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.util.CheckClassAdapter;

/** {@link RecipeViewerPlugins1201}: a recipe viewer plugin's annotation moves to a generated lazy subclass that names it; other classes stay. */
class RecipeViewerPlugins1201Test implements Opcodes {

    private static ClassNode plugin(boolean annotated, String ctorDesc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_SUPER;
        n.name = "mod/integrations/ViewerPlugin";
        n.superName = "java/lang/Object";
        if (annotated) {
            n.visibleAnnotations = new ArrayList<>();
            n.visibleAnnotations.add(new AnnotationNode(RecipeViewerPlugins1201.ANNOTATION));
        }
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", ctorDesc, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxStack = 1;
        init.maxLocals = 2;
        n.methods.add(init);
        return n;
    }

    @Test
    void thePluginAnnotationMovesToALazySubclassNamingThePlugin() {
        ClassNode n = plugin(true, "()V");
        ClassNode lazy = RecipeViewerPlugins1201.wrap(n);
        assertTrue(n.visibleAnnotations.isEmpty(), "the viewer no longer builds the mod's class itself");
        assertEquals(n.name + RecipeViewerPlugins1201.SUFFIX, lazy.name);
        assertEquals(RecipeViewerPlugins1201.LAZY, lazy.superName);
        assertEquals(RecipeViewerPlugins1201.ANNOTATION, lazy.visibleAnnotations.get(0).desc);
        assertTrue((lazy.access & ACC_PUBLIC) != 0);
        MethodNode init = lazy.methods.get(0);
        assertEquals("()V", init.desc, "the viewer builds it with no arguments");
        LdcInsnNode name = assertInstanceOf(LdcInsnNode.class, init.instructions.get(1));
        assertEquals("mod.integrations.ViewerPlugin", name.cst);

        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        lazy.accept(w);
        java.io.StringWriter problems = new java.io.StringWriter();
        CheckClassAdapter.verify(new ClassReader(w.toByteArray()), false, new java.io.PrintWriter(problems));
        assertTrue(problems.toString().isEmpty(), problems.toString());

        assertNull(RecipeViewerPlugins1201.wrap(n), "a second pass adds nothing");
    }

    /** ATM7 client run 21: a hosted JEI 9 looks its VanillaPlugin up by class and refused to start when that plugin was wrapped. */
    @Test
    void theViewersOwnPluginsStay() {
        ClassNode vanilla = plugin(true, "()V");
        vanilla.name = "mezz/jei/plugins/vanilla/VanillaPlugin";
        assertNull(RecipeViewerPlugins1201.wrap(vanilla));
        assertEquals(1, vanilla.visibleAnnotations.size(), "the annotation stays on the viewer's own plugin");
    }

    @Test
    void otherClassesAndPluginsWithoutANoArgumentConstructorStay() {
        assertNull(RecipeViewerPlugins1201.wrap(plugin(false, "()V")));
        ClassNode needsArgs = plugin(true, "(Ljava/lang/Object;)V");
        assertNull(RecipeViewerPlugins1201.wrap(needsArgs));
        assertEquals(1, needsArgs.visibleAnnotations.size(), "left as the viewer found it");
    }
}
