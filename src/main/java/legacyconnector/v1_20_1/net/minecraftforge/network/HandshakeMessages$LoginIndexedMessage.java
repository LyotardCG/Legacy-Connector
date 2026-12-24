package legacyconnector.v1_20_1.net.minecraftforge.network;

/**
 * Forge's base of a login message: the login index it travels with (set by the channel's {@code loginIndex} setter, read by {@link HandshakeHandler}
 * when it acknowledges the message). A mod's own login message extends it (a client reset library's reset packet on the handshake channel).
 */
public class HandshakeMessages$LoginIndexedMessage implements java.util.function.IntSupplier {
    private int loginIndex;

    public void setLoginIndex(final int loginIndex) {
        this.loginIndex = loginIndex;
    }

    public int getLoginIndex() {
        return loginIndex;
    }

    @Override
    public int getAsInt() {
        return getLoginIndex();
    }
}
