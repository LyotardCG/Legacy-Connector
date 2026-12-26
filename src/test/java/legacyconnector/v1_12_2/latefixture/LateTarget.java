package legacyconnector.v1_12_2.latefixture;

/** Stands for a legacy API class (EntityArrow) that a legacy mod's mixin changes; see {@code LateInjectorsOnShimsTest}. */
public class LateTarget {
    public static final StringBuilder LOG = new StringBuilder();

    public void shoot(Object shooter, float velocity) {
        launch(velocity + speed(), 2.0D);
        tail(shooter == null ? "nobody" : "somebody");
        if (velocity > 100.0F) {
            LOG.append("fast;");
        }
    }

    public float speed() {
        return 1.0F;
    }

    public void launch(double x, double y) {
        LOG.append("launch ").append(x).append(' ').append(y).append(';');
    }

    public void tail(String who) {
        LOG.append("tail ").append(who).append(';');
    }
}
