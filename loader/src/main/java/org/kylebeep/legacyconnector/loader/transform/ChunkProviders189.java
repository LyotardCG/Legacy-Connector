package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * 1.8's {@code IChunkProvider} was the generator of a dimension as well as the chunks of a world; 1.9 split the generator off as
 * {@code IChunkGenerator}. A class of a 1.8 jar that implements it gets the shim's {@code IChunkProvider189}, which is both and maps the 1.12 members
 * to the 1.8 ones, so the mod's object itself is the generator the layer hosts (casts to the mod's class keep working).
 */
final class ChunkProviders189 {
    static final String PROVIDER = "legacyconnector/v1_12_2/net/minecraft/world/chunk/IChunkProvider";
    static final String BOTH = "legacyconnector/v1_12_2/net/minecraft/world/gen/IChunkProvider189";

    private ChunkProviders189() {}

    static boolean apply(ClassNode node, LegacyVersion source) {
        if (source != LegacyVersion.V1_8_9 || (node.access & Opcodes.ACC_INTERFACE) != 0) return false;
        int i = node.interfaces == null ? -1 : node.interfaces.indexOf(PROVIDER);
        if (i < 0) return false;
        node.interfaces.set(i, BOTH);
        if (node.signature != null) node.signature = node.signature.replace("L" + PROVIDER + ";", "L" + BOTH + ";");
        return true;
    }
}
