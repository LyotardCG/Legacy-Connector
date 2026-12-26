package legacyconnector.v1_7_10.codechicken.lib.vec;

/** A quaternion {@code s + xi + yj + zk}, used as a rotation. */
public class Quat {
    public double x;
    public double y;
    public double z;
    public double s;

    public Quat() {
        s = 1;
    }

    public Quat(Quat q) {
        set(q);
    }

    public Quat(double s, double x, double y, double z) {
        set(s, x, y, z);
    }

    public static Quat aroundAxis(double ax, double ay, double az, double angle) {
        return new Quat().setAroundAxis(ax, ay, az, angle);
    }

    public static Quat aroundAxis(Vector3 axis, double angle) {
        return aroundAxis(axis.x, axis.y, axis.z, angle);
    }

    public Quat set(Quat q) {
        return set(q.s, q.x, q.y, q.z);
    }

    public Quat set(double s, double x, double y, double z) {
        this.s = s;
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    /** The rotation by the angle (radians) around an axis of length 1. */
    public Quat setAroundAxis(double ax, double ay, double az, double angle) {
        double sin = Math.sin(angle / 2);
        return set(Math.cos(angle / 2), ax * sin, ay * sin, az * sin);
    }

    public Quat setAroundAxis(Vector3 axis, double angle) {
        return setAroundAxis(axis.x, axis.y, axis.z, angle);
    }

    /** a * b. */
    private Quat product(Quat a, Quat b) {
        return set(a.s * b.s - a.x * b.x - a.y * b.y - a.z * b.z,
                a.s * b.x + a.x * b.s + a.y * b.z - a.z * b.y,
                a.s * b.y - a.x * b.z + a.y * b.s + a.z * b.x,
                a.s * b.z + a.x * b.y - a.y * b.x + a.z * b.s);
    }

    /** This rotation followed by the other: q * this. */
    public Quat multiply(Quat q) {
        return product(q, this);
    }

    /** The other rotation followed by this one: this * q. */
    public Quat rightMultiply(Quat q) {
        return product(this, q);
    }

    public double mag() {
        return Math.sqrt(x * x + y * y + z * z + s * s);
    }

    public Quat normalize() {
        double d = mag();
        return d == 0 ? this : set(s / d, x / d, y / d, z / d);
    }

    public Quat copy() {
        return new Quat(this);
    }

    /** Rotates the vector in place. */
    public void rotate(Vector3 v) {
        Quat r = new Quat().product(new Quat().product(this, new Quat(0, v.x, v.y, v.z)), new Quat(s, -x, -y, -z));
        v.set(r.x, r.y, r.z);
    }

    public Rotation rotation() {
        return new Rotation(this);
    }

    public String toString() {
        return "Quat(" + s + ", " + x + ", " + y + ", " + z + ")";
    }
}
