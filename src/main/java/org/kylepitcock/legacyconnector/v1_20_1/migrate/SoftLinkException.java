package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Thrown by a soft-link stand-in that cannot answer quietly (a constructor, a factory, a state-changing call whose omission would corrupt data,
 * or a class 1.21.1 lacks). Carries the mod and the member so the load boundary and the failure attribution can name both.
 */
public final class SoftLinkException extends UnsupportedOperationException {
    private final String mod;
    private final String symbol;

    public SoftLinkException(String mod, String symbol, String message) {
        super(message);
        this.mod = mod;
        this.symbol = symbol;
    }

    /** The legacy mod whose translated code made the call (a module name when the mod id is not known), or "?" */
    public String mod() {
        return mod;
    }

    /** The missing member or class, dotted, as in the report. */
    public String symbol() {
        return symbol;
    }
}
