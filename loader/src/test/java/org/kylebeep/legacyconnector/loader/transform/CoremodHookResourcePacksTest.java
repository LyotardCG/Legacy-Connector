package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The two places of {@code Minecraft.refreshResources} where coremods add resource packs to the list, under the keys the run time offers them
 * ({@code RESOURCE_PACKS}, {@code RESOURCE_PACKS_FORCED}): behind the default packs, and right before each {@code reloadResources(list)}.
 */
class CoremodHookResourcePacksTest {
    private static final String MC = "net/minecraft/client/Minecraft";
    private static final String MANAGER = "Lnet/minecraft/client/resources/IReloadableResourceManager;";
    private static final String METHOD = MC + ".func_110436_a()V#";

    /** The method's instructions around the list, as in 1.7.10 and 1.12.2. A hook takes the list the call was about to get and loads it again. */
    private static ClassNode minecraft(boolean normal, boolean forced) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, MC, null, "java/lang/Object", null);
        MethodNode m = (MethodNode) n.visitMethod(Opcodes.ACC_PUBLIC, "func_110436_a", "()V", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MC, "field_110449_ao", "Ljava/util/List;");
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "com/google/common/collect/Lists", "newArrayList", "(Ljava/lang/Iterable;)Ljava/util/ArrayList;", false);
        m.visitVarInsn(Opcodes.ASTORE, 1);
        if (normal) {
            m.visitVarInsn(Opcodes.ALOAD, 1);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Packs", "normal", "(Ljava/util/List;)V", false);
        }
        repository(m, "func_110613_c", "()Ljava/util/List;");
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "iterator", "()Ljava/util/Iterator;", true);
        m.visitVarInsn(Opcodes.ASTORE, 2);
        m.visitVarInsn(Opcodes.ALOAD, 2);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Iterator", "next", "()Ljava/lang/Object;", true);
        m.visitVarInsn(Opcodes.ASTORE, 3);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitVarInsn(Opcodes.ALOAD, 3);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "add", "(Ljava/lang/Object;)Z", true);
        m.visitInsn(Opcodes.POP);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        repository(m, "func_148530_e", "()Lnet/minecraft/client/resources/IResourcePack;");
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "add", "(Ljava/lang/Object;)Z", true);
        m.visitInsn(Opcodes.POP);
        load(m, forced);
        // the catch block: the player's packs are dropped and the list is loaded again
        m.visitVarInsn(Opcodes.ASTORE, 2);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "clear", "()V", true);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MC, "field_110449_ao", "Ljava/util/List;");
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "addAll", "(Ljava/util/Collection;)Z", true);
        m.visitInsn(Opcodes.POP);
        repository(m, "func_148527_a", "()V");
        load(m, forced);
        m.visitInsn(Opcodes.RETURN);
        return n;
    }

    private static void repository(MethodNode m, String method, String desc) {
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MC, "field_110448_aq", "Lnet/minecraft/client/resources/ResourcePackRepository;");
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/resources/ResourcePackRepository", method, desc, false);
    }

    private static void load(MethodNode m, boolean forced) {
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, MC, "field_110451_am", MANAGER);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        if (forced) m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Packs", "forced", "(Ljava/util/List;)V", false);
        if (forced) m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "net/minecraft/client/resources/IReloadableResourceManager", "func_110541_a", "(Ljava/util/List;)V", true);
    }

    private static List<String> sites(boolean normal, boolean forced) {
        return CoremodHookDiscovery.hooks(minecraft(false, false), minecraft(normal, forced)).stream().map(h -> h.name() + " " + h.site()).toList();
    }

    @Test
    void behindTheDefaultPacks() {
        assertEquals(List.of("normal " + METHOD + "after:astore 1"), sites(true, false));
    }

    @Test
    void beforeTheManagerLoadsTheList() {
        String key = METHOD + "after:getfield " + MC + ".field_110451_am " + MANAGER;
        assertEquals(List.of("forced " + key, "forced " + key + "@2"), sites(false, true));
    }
}
