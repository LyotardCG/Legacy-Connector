package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import org.kylepitcock.legacyconnector.core.crossversion.Hybrid;

/**
 * The 1.12.2 carrier of another version's tile entity that 1.12.2 has no tile for: a hybrid tile entity that is in no world yet ({@link Hybrid}: the tile a 1.12.2 add-on's block
 * makes in its own {@code createTileEntity}, of a class extending a 1.7.10 mod's tile). It only travels: the add-on's code returns it as a 1.12
 * tile entity, and the block's own version gets the tile itself back. A tile in a world that is not hosted as a 1.12.2 tile (a 1.7.10 mod's tile its 1.12.2 add-on's code reads) is carried too,
 * with that tile's world and position.
 */
final class HybridTile1122 extends TileEntity implements Hybrid.View {
    private final Object hybrid;

    HybridTile1122(Object hybrid) {
        this.hybrid = hybrid;
        // a tile already in a world (another family's tile read as a 1.12.2 one): the carrier answers its world and position
        Object host = org.kylepitcock.legacyconnector.core.crossversion.CrossVersion.modern(hybrid);
        if (host instanceof net.minecraft.world.level.block.entity.BlockEntity be) {
            if (be.getLevel() != null) setWorld(WorldBridge1122.wrap(be.getLevel()));
            var p = be.getBlockPos();
            setPos(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(p.getX(), p.getY(), p.getZ()));
        }
    }

    @Override
    public Object mcc$hybrid() {
        return hybrid;
    }

    @Override
    public String toString() {
        return "1.12.2 view of " + hybrid;
    }
}
