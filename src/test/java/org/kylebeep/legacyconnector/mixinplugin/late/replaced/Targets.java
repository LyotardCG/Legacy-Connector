package org.kylebeep.legacyconnector.mixinplugin.late.replaced;

/** Classes to transform for {@code ReplacedTargetsRun}: each has the method {@code absorb}, with a call the layer's fixture hook looks for. */
public final class Targets {
    private Targets() {}

    public static int armor(int a) {
        return a + 1;
    }

    public static class Same {
        public String log = "";

        public int absorb(int a) {
            return armor(a);
        }
    }

    public static class Higher {
        public String log = "";

        public int absorb(int a) {
            return armor(a);
        }
    }

    public static class Broken {
        public String log = "";

        public int absorb(int a) {
            return armor(a);
        }
    }

    /** Nothing replaces its method: the mixins must meet it in their own order and with their own numbers. */
    public static class After {
        public String log = "";

        public int absorb(int a) {
            return armor(a);
        }
    }
}
