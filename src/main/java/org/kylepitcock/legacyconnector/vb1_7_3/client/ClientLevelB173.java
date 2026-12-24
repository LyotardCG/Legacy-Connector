package org.kylepitcock.legacyconnector.vb1_7_3.client;

/** The client's current level as a plain {@link net.minecraft.world.level.Level}, for shim classes that also load on a dedicated server. */
public final class ClientLevelB173 {
    private ClientLevelB173() {}

    public static net.minecraft.world.level.Level current() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc == null ? null : mc.level;
    }
}
