package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.grower.TreeGrower;

/** 1.16's {@code OakTree} (Mojang: {@code OakTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.OAK} ({@link VanillaTreeGrower1165}). */
public class OakTreeGrower1165 extends VanillaTreeGrower1165 {
    public OakTreeGrower1165() {
        super(TreeGrower.OAK);
    }
}
