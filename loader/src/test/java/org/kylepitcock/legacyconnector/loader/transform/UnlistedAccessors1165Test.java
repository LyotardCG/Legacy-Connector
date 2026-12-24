package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** BYG 1.3.5 (1.16.5): its ShovelItemAccess is missing from byg.mixins.json; on 1.21.1's Mixin the mod's call to it failed the start. */
class UnlistedAccessors1165Test {
    private static byte[] mixin(String name, boolean accessor, boolean isInterface) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : 0), name, null, "java/lang/Object", null);
        w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getThing", "()Ljava/util/Map;", null, null);
        if (accessor) m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false).visitEnd();
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void anUnlistedAccessorOfTheConfigsPackageIsListed() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("mod/mixin/access/Listed.class", mixin("mod/mixin/access/Listed", true, true));
        classes.put("mod/mixin/access/Unlisted.class", mixin("mod/mixin/access/Unlisted", true, true));
        classes.put("mod/mixin/access/OtherConfigs.class", mixin("mod/mixin/access/OtherConfigs", true, true));
        classes.put("mod/mixin/common/NotAnAccessor.class", mixin("mod/mixin/common/NotAnAccessor", false, false));
        classes.put("mod/other/Elsewhere.class", mixin("mod/other/Elsewhere", true, true));
        String json = "{\"package\":\"mod.mixin\",\"mixins\":[\"access.Listed\"],\"client\":[]}";
        List<String> listed = new ArrayList<>();
        String out = Forge1201Transformer.listUnlistedAccessors(json, classes, Set.of(), Set.of("mod/mixin/access/OtherConfigs"), listed);
        assertEquals(List.of("access.Unlisted"), listed);
        assertEquals(JsonParser.parseString("[\"access.Listed\",\"access.Unlisted\"]"), JsonParser.parseString(out).getAsJsonObject().get("mixins"));
        List<String> none = new ArrayList<>();
        assertSame(out, Forge1201Transformer.listUnlistedAccessors(out, classes, Set.of(), Set.of("mod/mixin/access/OtherConfigs"), none), "nothing more to list: unchanged");
        assertEquals(List.of(), none);
        assertEquals(Set.of("mod/mixin/access/Listed"), Forge1201Transformer.listedMixins(json.getBytes()));
    }

    /** A plugin whose getMixins() returns the given names (string constants) and whose shouldApplyMixin answers false, as Structure Gel's does. */
    private static byte[] plugin(String name, String... mixins) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", new String[] {"org/spongepowered/asm/mixin/extensibility/IMixinConfigPlugin"});
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "getMixins", "()Ljava/util/List;", null, null);
        m.visitCode();
        m.visitTypeInsn(Opcodes.NEW, "java/util/ArrayList");
        m.visitInsn(Opcodes.DUP);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/ArrayList", "<init>", "()V", false);
        for (String mixin : mixins) {
            m.visitInsn(Opcodes.DUP);
            m.visitLdcInsn(mixin);
            m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "add", "(Ljava/lang/Object;)Z", true);
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        MethodVisitor no = w.visitMethod(Opcodes.ACC_PUBLIC, "shouldApplyMixin", "(Ljava/lang/String;Ljava/lang/String;)Z", null, null);
        no.visitCode();
        no.visitInsn(Opcodes.ICONST_0);
        no.visitInsn(Opcodes.IRETURN);
        no.visitMaxs(0, 0);
        no.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /**
     * Structure Gel 2.16 (1.20.1): its json lists no mixin, its plugin's getMixins() returns all of them and shouldApplyMixin answers false. Mixin asks
     * the plugin only about listed mixins, so listing the plugin's accessor got it rejected, the plugin's copy was skipped as a duplicate, and every
     * structure using it failed ("cannot be referenced directly"). An accessor the plugin names stays unlisted; one it never names is listed as before.
     */
    @Test
    void anAccessorTheConfigsPluginSuppliesStaysUnlisted() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("mod/mixin/Plugin.class", plugin("mod/mixin/Plugin", "BlockMixin", "TemplateAccessor"));
        classes.put("mod/mixin/TemplateAccessor.class", mixin("mod/mixin/TemplateAccessor", true, true));
        classes.put("mod/mixin/Forgotten.class", mixin("mod/mixin/Forgotten", true, true));
        String json = "{\"package\":\"mod.mixin\",\"plugin\":\"mod.mixin.Plugin\",\"mixins\":[],\"client\":[]}";
        List<String> listed = new ArrayList<>();
        String out = Forge1201Transformer.listUnlistedAccessors(json, classes, Set.of(), Set.of(), listed);
        assertEquals(List.of("Forgotten"), listed, "the plugin supplies TemplateAccessor itself");
        assertEquals(JsonParser.parseString("[\"Forgotten\"]"), JsonParser.parseString(out).getAsJsonObject().get("mixins"));
    }
}
