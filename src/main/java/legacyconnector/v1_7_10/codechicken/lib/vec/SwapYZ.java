package legacyconnector.v1_7_10.codechicken.lib.vec;

/** Exchanges y and z (models made with z pointing up). */
public class SwapYZ extends VariableTransformation {
    public SwapYZ() {
        super(new Matrix4(1, 0, 0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 0, 1));
    }

    @Override
    public void apply(Vector3 v) {
        v.set(v.x, v.z, v.y);
    }

    @Override
    public Transformation inverse() {
        return this;
    }
}
