package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.annotation.ElementType;
import java.util.Map;
import org.objectweb.asm.Type;

/**
 * Forge 36's {@code ModFileScanData.AnnotationData}, a plain class a mod could extend (a library adding the mod file an annotation was found in). Forge
 * 37 made it a record, final in NeoForge 1.21.1, so a 1.16 subclass failed to load (IncompatibleClassChangeError). A subclass calling its constructor
 * extends this class instead ({@code SuperStandIn1165Pass}); it answers Forge 36's getters and the record's accessors, which the 1.16 getter calls
 * are renamed to. Only the mod's subclass moves: the scan results NeoForge hands out stay records.
 */
public class AnnotationData1165 {
    private final Type annotationType;
    private final ElementType targetType;
    private final Type clazz;
    private final String memberName;
    private final Map<String, Object> annotationData;

    public AnnotationData1165(Type annotationType, ElementType targetType, Type clazz, String memberName, Map<String, Object> annotationData) {
        this.annotationType = annotationType;
        this.targetType = targetType;
        this.clazz = clazz;
        this.memberName = memberName;
        this.annotationData = annotationData;
    }

    public Type getAnnotationType() {
        return annotationType;
    }

    public ElementType getTargetType() {
        return targetType;
    }

    public Type getClassType() {
        return clazz;
    }

    public String getMemberName() {
        return memberName;
    }

    public Map<String, Object> getAnnotationData() {
        return annotationData;
    }

    // the record's accessors (net.neoforged.neoforgespi.language.ModFileScanData.AnnotationData), which the 1.16 getter calls are renamed to

    public Type annotationType() {
        return annotationType;
    }

    public ElementType targetType() {
        return targetType;
    }

    public Type clazz() {
        return clazz;
    }

    public String memberName() {
        return memberName;
    }

    public Map<String, Object> annotationData() {
        return annotationData;
    }

    /** The same annotation as NeoForge's record, for a call that takes one. */
    public net.neoforged.neoforgespi.language.ModFileScanData.AnnotationData toRecord() {
        return new net.neoforged.neoforgespi.language.ModFileScanData.AnnotationData(annotationType, targetType, clazz, memberName, annotationData);
    }
}
