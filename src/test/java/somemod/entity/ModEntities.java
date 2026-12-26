package somemod.entity;

/** Classes outside the layer's own packages, as a mod's are. */
public final class ModEntities {
    private ModEntities() {}

    public interface Marked {}

    public static class Sentry extends org.kylebeep.legacyconnector.core.EntityViewSearchTest.Living {}

    public static class BigSentry extends Sentry {}

    public static class OwnPlayer extends org.kylebeep.legacyconnector.core.EntityViewSearchTest.Living implements Marked {}
}
