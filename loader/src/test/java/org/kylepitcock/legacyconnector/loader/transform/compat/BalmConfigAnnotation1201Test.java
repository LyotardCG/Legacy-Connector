package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class BalmConfigAnnotation1201Test {
    private static ClassNode config(String autoConfigName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.name = "m/config/ModConfigData";
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of(BalmConfigAnnotation1201.DATA));
        AnnotationNode a = new AnnotationNode(BalmConfigAnnotation1201.AUTOCONFIG);
        a.values = new ArrayList<>(List.of("name", autoConfigName));
        n.visibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** An old Balm config class named by AutoConfig gets Balm 21's {@code @Config} with the same name; the AutoConfig annotation stays. */
    @Test
    void autoConfigNameBecomesBalmConfig() {
        ClassNode n = config("waystones");
        assertEquals(1, BalmConfigAnnotation1201.apply(n));
        assertEquals(2, n.visibleAnnotations.size());
        AnnotationNode balm = n.visibleAnnotations.get(1);
        assertEquals(BalmConfigAnnotation1201.BALM, balm.desc);
        assertEquals(List.of("value", "waystones"), balm.values);
        assertEquals(0, BalmConfigAnnotation1201.apply(n), "added once");
    }

    /** Only classes that implement BalmConfigData: another AutoConfig class is left alone. */
    @Test
    void otherAutoConfigClassesAreLeftAlone() {
        ClassNode n = config("other");
        n.interfaces.clear();
        assertEquals(0, BalmConfigAnnotation1201.apply(n));
        assertEquals(1, n.visibleAnnotations.size());
    }

    /** An untyped list of a category class the config holds (CraftingTweaksConfigData$Common.compressBlacklist) gets @ExpectedType from its signature. */
    @Test
    void listFieldsOfConfigCategoriesGetTheirElementType() {
        ClassNode root = config("craftingtweaks");
        root.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "common", "Lm/config/ModConfigData$Common;", null, null));
        ClassNode common = new ClassNode();
        common.name = "m/config/ModConfigData$Common";
        common.superName = "java/lang/Object";
        common.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "compressBlacklist", "Ljava/util/List;", "Ljava/util/List<Ljava/lang/String;>;", null));
        common.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "wild", "Ljava/util/List;", "Ljava/util/List<*>;", null));
        ClassNode unrelated = new ClassNode();
        unrelated.name = "m/Other";
        unrelated.superName = "java/lang/Object";
        unrelated.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "names", "Ljava/util/List;", "Ljava/util/List<Ljava/lang/String;>;", null));

        assertEquals(1, BalmConfigAnnotation1201.annotateListFields(List.of(root, common, unrelated)));
        AnnotationNode a = common.fields.get(0).visibleAnnotations.get(0);
        assertEquals(BalmConfigAnnotation1201.EXPECTED, a.desc);
        assertEquals(List.of("value", org.objectweb.asm.Type.getType(String.class)), a.values);
        assertEquals(null, common.fields.get(1).visibleAnnotations, "no element class to name");
        assertEquals(null, unrelated.fields.get(0).visibleAnnotations, "not a config class");
    }
}
