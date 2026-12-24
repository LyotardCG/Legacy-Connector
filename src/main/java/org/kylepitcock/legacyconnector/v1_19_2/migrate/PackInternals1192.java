package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;

/**
 * Pack internals a mod reads through its own accessor mixins to measure or open a resource itself: a zip pack's {@code zipFile} (1.20.2 moved it into a
 * shared access object that opens it on demand) and the vanilla pack's root folders by pack type (1.19.2's {@code ROOT_DIR_BY_TYPE}; since 1.19.3 the
 * pack's own {@code pathsForType}, a list of roots per type, which is what the accessor's callers read it as).
 */
public final class PackInternals1192 {
    private PackInternals1192() {}

    private static volatile Field zipAccess;
    private static volatile Method openZip;
    private static volatile Field pathsForType;

    /** {@code ((FilePackResources) pack).zipFile}: the pack's zip file, opened as the pack itself opens it (null when it cannot be opened). */
    public static ZipFile zipFile(FilePackResources pack) {
        try {
            Field f = zipAccess;
            Method m = openZip;
            if (f == null || m == null) {
                f = FilePackResources.class.getDeclaredField("zipFileAccess");
                f.setAccessible(true);
                m = f.getType().getDeclaredMethod("getOrCreateZipFile");
                m.setAccessible(true);
                zipAccess = f;
                openZip = m;
            }
            return (ZipFile) m.invoke(f.get(pack));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("FilePackResources' zip file cannot be read", e);
        }
    }

    /** The vanilla pack's root folders by pack type ({@code VanillaPackResources.pathsForType}). */
    @SuppressWarnings("unchecked")
    public static Map<PackType, List<java.nio.file.Path>> rootsByType(VanillaPackResources pack) {
        try {
            Field f = pathsForType;
            if (f == null) {
                f = VanillaPackResources.class.getDeclaredField("pathsForType");
                f.setAccessible(true);
                pathsForType = f;
            }
            return (Map<PackType, List<java.nio.file.Path>>) f.get(pack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("VanillaPackResources.pathsForType cannot be read", e);
        }
    }
}
