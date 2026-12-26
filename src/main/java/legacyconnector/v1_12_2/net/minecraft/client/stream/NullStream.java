package legacyconnector.v1_12_2.net.minecraft.client.stream;

/** 1.8.9's stream when Twitch is not available: it never broadcasts and ignores every request. It keeps why there is none. */
public class NullStream implements IStream {
    private final Throwable reason;

    public NullStream(Throwable reasonIn) {
        this.reason = reasonIn;
    }

    public Throwable func_152937_a() {
        return reason;
    }

    @Override
    public void shutdownStream() {
    }

    @Override
    public void func_152935_j() {
    }

    @Override
    public void func_152922_k() {
    }

    @Override
    public boolean func_152936_l() {
        return false;
    }

    @Override
    public boolean isReadyToBroadcast() {
        return false;
    }

    @Override
    public boolean isBroadcasting() {
        return false;
    }

    @Override
    public void func_152911_a(Metadata metadata, long time) {
    }

    @Override
    public void func_176026_a(Metadata metadata, long start, long end) {
    }

    @Override
    public boolean isPaused() {
        return false;
    }

    @Override
    public void requestCommercial() {
    }

    @Override
    public void pause() {
    }

    @Override
    public void unpause() {
    }

    @Override
    public void updateStreamVolume() {
    }

    @Override
    public void func_152930_t() {
    }

    @Override
    public void stopBroadcasting() {
    }

    @Override
    public void func_152909_x() {
    }

    @Override
    public boolean func_152908_z() {
        return false;
    }

    @Override
    public int func_152920_A() {
        return 0;
    }

    @Override
    public boolean func_152927_B() {
        return false;
    }

    @Override
    public String func_152921_C() {
        return null;
    }

    @Override
    public void func_152917_b(String message) {
    }

    @Override
    public boolean func_152928_D() {
        return false;
    }

    @Override
    public boolean func_152913_F() {
        return false;
    }

    @Override
    public void muteMicrophone(boolean mute) {
    }

    @Override
    public boolean func_152929_G() {
        return false;
    }

    @Override
    public AuthFailureReason func_152918_H() {
        return AuthFailureReason.ERROR;
    }
}
