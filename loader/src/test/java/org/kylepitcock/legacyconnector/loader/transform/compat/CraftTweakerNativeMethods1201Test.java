package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class CraftTweakerNativeMethods1201Test {
    @Test
    void classParametersBecomeMethodParameters() {
        ClassNode node = new ClassNode();
        AnnotationNode holder = new AnnotationNode("Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod$Holder;");
        AnnotationNode method = new AnnotationNode("Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod;");
        method.visit("name", "get");
        AnnotationNode empty = new AnnotationNode("Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod;");
        empty.visit("name", "size");
        empty.values.add("parameters");
        empty.values.add(new java.util.ArrayList<>());
        method.values.add("parameters");
        method.values.add(new java.util.ArrayList<>(List.of(Type.getObjectType("a/B"), Type.INT_TYPE)));
        holder.visit("value", null);
        holder.values.set(1, new java.util.ArrayList<>(List.of(method, empty)));
        node.visibleAnnotations = new java.util.ArrayList<>(List.of(holder));

        assertEquals(1, CraftTweakerNativeMethods1201.apply(node));
        List<?> params = (List<?>) method.values.get(3);
        AnnotationNode first = (AnnotationNode) params.get(0);
        assertEquals("Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod$MethodParameter;", first.desc);
        assertEquals(List.of("type", Type.getObjectType("a/B"), "name", "arg0"), first.values);
        assertEquals(List.of("type", Type.INT_TYPE, "name", "arg1"), ((AnnotationNode) params.get(1)).values);
        assertEquals(0, CraftTweakerNativeMethods1201.apply(node), "already converted");
    }
}
