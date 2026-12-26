package legacyconnector.v1_12_2.net.minecraft.block.material;

/** Portals: not solid, no light blocking, no collision. */
public class MaterialPortal extends Material {
    public MaterialPortal(MapColor color) {
        super(color);
    }

    @Override
    public boolean isSolid() {
        return false;
    }

    @Override
    public boolean blocksLight() {
        return false;
    }

    @Override
    public boolean blocksMovement() {
        return false;
    }
}
