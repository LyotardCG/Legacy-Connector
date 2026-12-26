package org.kylebeep.legacyconnector.fabric.v1_19_2;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyMaterial1192;

/** Fabric API's {@code FabricMaterialBuilder} (materials are gone since 1.20): Fabric's names for the methods of the material builder. */
public class LegacyMaterialBuilder extends LegacyMaterial1192.Builder {
    public LegacyMaterialBuilder(MapColor color) {
        super(color);
    }

    public LegacyMaterialBuilder(DyeColor color) {
        this(color.getMapColor());
    }

    public LegacyMaterialBuilder burnable() {
        super.flammable();
        return this;
    }

    public LegacyMaterialBuilder pistonBehavior(PushReaction reaction) {
        pushReaction = reaction;
        return this;
    }

    public LegacyMaterialBuilder lightPassesThrough() {
        super.notSolidBlocking();
        return this;
    }

    public LegacyMaterialBuilder destroyedByPiston() {
        super.destroyOnPush();
        return this;
    }

    public LegacyMaterialBuilder blocksPistons() {
        super.notPushable();
        return this;
    }

    public LegacyMaterialBuilder allowsMovement() {
        super.noCollider();
        return this;
    }

    @Override
    public LegacyMaterialBuilder liquid() {
        super.liquid();
        return this;
    }

    public LegacyMaterialBuilder notSolid() {
        super.nonSolid();
        return this;
    }

    @Override
    public LegacyMaterialBuilder replaceable() {
        super.replaceable();
        return this;
    }
}
