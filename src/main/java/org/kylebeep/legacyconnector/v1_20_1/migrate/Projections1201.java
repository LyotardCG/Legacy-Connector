package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;
import org.kylebeep.legacyconnector.core.LegacyEnums;

/**
 * Forge's {@code StructureTemplatePool.Projection.create(name, id, processors)} (MCP {@code JigsawPattern.PlacementBehaviour}), which Forge had from 1.14
 * to 1.20.1: how the pieces of a pool sit on the ground. NeoForge 1.21.1 does not let a mod declare one ({@code EnumExtensions1201}), so the constant is
 * added at run time, and the codec, which looked the constants up once, is given lookups that know it: a started structure is saved and read with it.
 */
public final class Projections1201 {
    private Projections1201() {}

    public static synchronized StructureTemplatePool.Projection create(String name, String id, ImmutableList<StructureProcessor> processors) {
        StructureTemplatePool.Projection made = LegacyEnums.create(StructureTemplatePool.Projection.class, name, new Class<?>[] {String.class, ImmutableList.class},
                new Object[] {id, processors});
        if (made == null) throw new IllegalStateException("Could not add the pool projection " + name + " (see the log for the cause)");
        if (StructureTemplatePool.Projection.byName(id) != made) refresh(StructureTemplatePool.Projection.CODEC);
        return made;
    }

    private static void refresh(StringRepresentable.EnumCodec<StructureTemplatePool.Projection> codec) {
        Object fresh = StringRepresentable.fromEnum(StructureTemplatePool.Projection::values);
        try {
            for (Class<?> c = codec.getClass(); c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    ReflectionCompat.set(f, codec, f.get(fresh));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not teach the pool projection codec its new constant", e);
        }
    }
}
