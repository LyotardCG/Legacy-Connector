package legacyconnector.v1_6_4.codechicken.lib.lighting;

import legacyconnector.v1_7_10.codechicken.lib.vec.BlockCoord;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** A light matrix that looks at its block when it is first asked for. */
public class LazyLightMatrix {
    private final LightMatrix lightMatrix = new LightMatrix();
    private final BlockCoord pos = new BlockCoord();
    private IBlockAccess access;
    private boolean computed;

    public LightMatrix lightMatrix() {
        if (!computed) {
            computed = true;
            lightMatrix.computeAt(access, pos.x, pos.y, pos.z);
        }
        return lightMatrix;
    }

    public void setPos(IBlockAccess access, int x, int y, int z) {
        computed = false;
        this.access = access;
        pos.set(x, y, z);
    }
}
