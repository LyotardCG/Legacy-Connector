package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.phys.Vec3;

/** Stands in for {@code BlockPattern.PortalInfo} of 1.14 and 1.15: where an entity leaves a portal, its speed, and how far it is turned (degrees). */
public class LegacyPatternPortalInfo1152 {
    public final Vec3 pos;
    public final Vec3 speed;
    public final int angle;

    public LegacyPatternPortalInfo1152(Vec3 pos, Vec3 speed, int angle) {
        this.pos = pos;
        this.speed = speed;
        this.angle = angle;
    }
}
