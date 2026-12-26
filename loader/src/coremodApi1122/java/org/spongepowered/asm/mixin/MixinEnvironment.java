package org.spongepowered.asm.mixin;

/**
 * Stand-in for SpongePowered Mixin's class of this name, for the isolated pass that runs legacy coremods when no legacy jar brings a Mixin of its own
 * ({@code LaunchClassLoader.mcc$standIn}). One environment, which answers the side the game starts on and keeps what it is told.
 */
public final class MixinEnvironment {
    public enum Side {
        UNKNOWN, CLIENT, SERVER
    }

    public static final class Phase {
        public static final Phase PREINIT = new Phase("PREINIT");
        public static final Phase INIT = new Phase("INIT");
        public static final Phase DEFAULT = new Phase("DEFAULT");

        private final String name;

        private Phase(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final MixinEnvironment ENVIRONMENT = new MixinEnvironment();
    private String obfuscationContext;
    private Side side;

    private MixinEnvironment() {}

    public static MixinEnvironment getDefaultEnvironment() {
        return ENVIRONMENT;
    }

    public static MixinEnvironment getCurrentEnvironment() {
        return ENVIRONMENT;
    }

    public static MixinEnvironment getEnvironment(Phase phase) {
        return ENVIRONMENT;
    }

    public Phase getPhase() {
        return Phase.PREINIT;
    }

    public Side getSide() {
        if (side != null) return side;
        return "SERVER".equals(System.getProperty("legacyconnector.side")) ? Side.SERVER : Side.CLIENT;
    }

    public MixinEnvironment setSide(Side side) {
        this.side = side;
        return this;
    }

    public String getObfuscationContext() {
        return obfuscationContext;
    }

    public void setObfuscationContext(String context) {
        obfuscationContext = context;
    }

    public Object getActiveTransformer() {
        return null;
    }

    public MixinEnvironment addConfiguration(String config) {
        return this;
    }
}
