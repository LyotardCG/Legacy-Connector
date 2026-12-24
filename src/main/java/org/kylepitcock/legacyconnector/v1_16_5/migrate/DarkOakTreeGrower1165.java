package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.grower.TreeGrower;

/** 1.16's {@code DarkOakTree} (Mojang: {@code DarkOakTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.DARK_OAK} ({@link VanillaTreeGrower1165}). */
public class DarkOakTreeGrower1165 extends VanillaTreeGrower1165 {
    public DarkOakTreeGrower1165() {
        super(TreeGrower.DARK_OAK);
    }
}
