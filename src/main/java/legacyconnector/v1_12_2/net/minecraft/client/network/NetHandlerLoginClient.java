package legacyconnector.v1_12_2.net.minecraft.client.network;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraft.network.NetworkManager;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/**
 * 1.12.2's client handler of the login. The modern game logs in with its own handler, and the server's login packets have no legacy class, so this one
 * holds what it was made with and shows the "failed to connect" screen when its connection ends.
 */
public class NetHandlerLoginClient implements INetHandler {
    private final Minecraft mc;
    private final GuiScreen previousGuiScreen;
    private final NetworkManager networkManager;
    private GameProfile gameProfile;

    public NetHandlerLoginClient(NetworkManager networkManagerIn, Minecraft mcIn, GuiScreen previousScreenIn) {
        this.networkManager = networkManagerIn;
        this.mc = mcIn;
        this.previousGuiScreen = previousScreenIn;
    }

    @Override
    public void onDisconnect(ITextComponent reason) {
        Client.show(previousGuiScreen, reason);
    }

    /** Apart: a server may look at this class, and the screens are client classes. */
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private static final class Client {
        static void show(GuiScreen previousGuiScreen, ITextComponent reason) {
            var game = net.minecraft.client.Minecraft.getInstance();
            net.minecraft.client.gui.screens.Screen previous = previousGuiScreen == null ? new net.minecraft.client.gui.screens.TitleScreen()
                    : org.kylebeep.legacyconnector.v1_12_2.client.ClientGui1122.host(previousGuiScreen);
            game.setScreen(new net.minecraft.client.gui.screens.DisconnectedScreen(previous, net.minecraft.network.chat.Component.translatable("connect.failed"),
                    reason.mcc$modern()));
        }
    }
}
