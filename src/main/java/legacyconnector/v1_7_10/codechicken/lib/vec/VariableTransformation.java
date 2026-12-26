package legacyconnector.v1_7_10.codechicken.lib.vec;

/** A transformation given by a matrix, whose subclass applies the same thing to a vector directly. */
public abstract class VariableTransformation extends Transformation {
    public Matrix4 mat;

    public VariableTransformation(Matrix4 mat) {
        this.mat = mat;
    }

    @Override
    public void applyN(Vector3 normal) {
        apply(normal);
    }

    @Override
    public void apply(Matrix4 m) {
        m.multiply(mat);
    }

    @Override
    public void glApply() {
        mat.glApply();
    }
}
