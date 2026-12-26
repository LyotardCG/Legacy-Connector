package legacyconnector.v1_12_2.net.minecraft.client.stream;

/**
 * 1.8.9's Twitch broadcast ({@code Minecraft.getTwitchStream()}). Twitch closed the service and Minecraft dropped it with its library in
 * 1.9, so the only stream is {@link NullStream}. The members that name types of that library ({@code tv.twitch}) are left out: the game
 * does not bring it.
 */
public interface IStream {
    void shutdownStream();

    void func_152935_j();

    void func_152922_k();

    boolean func_152936_l();

    boolean isReadyToBroadcast();

    boolean isBroadcasting();

    void func_152911_a(Metadata metadata, long time);

    void func_176026_a(Metadata metadata, long start, long end);

    boolean isPaused();

    void requestCommercial();

    void pause();

    void unpause();

    void updateStreamVolume();

    void func_152930_t();

    void stopBroadcasting();

    void func_152909_x();

    boolean func_152908_z();

    int func_152920_A();

    boolean func_152927_B();

    String func_152921_C();

    void func_152917_b(String message);

    boolean func_152928_D();

    boolean func_152913_F();

    void muteMicrophone(boolean mute);

    boolean func_152929_G();

    AuthFailureReason func_152918_H();

    enum AuthFailureReason {
        ERROR,
        INVALID_TOKEN
    }
}
