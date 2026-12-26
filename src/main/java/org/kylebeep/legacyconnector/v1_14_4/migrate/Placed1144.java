package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * A block entity with its own {@code setPosition(pos)}: up to 1.14 a chunk told every block entity its level and then its position, and mods set up what
 * depends on the position there (1.15 joined the two in {@code setLevelAndPosition}, 1.17 fixed the position when the object is made).
 * {@code BlockEntitySetPosition1144Mixin} calls the old method after {@code setLevel}. Put on such a class by forward/1.16.5/mc-bridges.tsv (the method lived
 * that long); only the classes of 1.13 and 1.14 mods are asked.
 */
public interface Placed1144 {
    void setPosition(BlockPos pos);

    ClassValue<Boolean> ASKED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return toldByTheChunk(LegacyCallers.sourceVersion(type));
        }
    };

    static boolean toldByTheChunk(String sourceVersion) {
        return sourceVersion.matches("1\\.1[34](\\..*)?");
    }
}
