package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.grower.TreeGrower;

/** 1.16's {@code SpruceTree} (Mojang: {@code SpruceTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.SPRUCE} ({@link VanillaTreeGrower1165}). */
public class SpruceTreeGrower1165 extends VanillaTreeGrower1165 {
    public SpruceTreeGrower1165() {
        super(TreeGrower.SPRUCE);
    }
}
