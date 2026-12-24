package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.grower.TreeGrower;

/** 1.16's {@code JungleTree} (Mojang: {@code JungleTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.JUNGLE} ({@link VanillaTreeGrower1165}). */
public class JungleTreeGrower1165 extends VanillaTreeGrower1165 {
    public JungleTreeGrower1165() {
        super(TreeGrower.JUNGLE);
    }
}
