package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * 1.14's public entity position fields {@code x}, {@code y}, {@code z} (MCP {@code posX/posY/posZ}); 1.15 made them private behind {@code getX()} and
 * {@code setPosRaw} (forward/1.14.4/mc-calls.tsv, {@code $get$}/{@code $set$} rows). A write moves the entity like 1.14's assignment did: the position only,
 * no bounding box update (1.14 code that assigned the fields called {@code setPosition} or relied on the next tick for that too).
 */
public final class Pos1144 {
    private Pos1144() {}

    public static double x(Entity e) {
        return e.getX();
    }

    public static double y(Entity e) {
        return e.getY();
    }

    public static double z(Entity e) {
        return e.getZ();
    }

    public static void setX(Entity e, double v) {
        e.setPosRaw(v, e.getY(), e.getZ());
    }

    public static void setY(Entity e, double v) {
        e.setPosRaw(e.getX(), v, e.getZ());
    }

    public static void setZ(Entity e, double v) {
        e.setPosRaw(e.getX(), e.getY(), v);
    }
}
