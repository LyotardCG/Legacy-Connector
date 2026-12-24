package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.realms.RealmsScreen;

/**
 * 1.16's {@code RealmsBridge} (MCP RealmsBridgeScreen; forward stage A1, mc-classes.tsv): how a title screen opened Realms. 1.17 dropped it (the
 * title screen opens {@link RealmsMainScreen} itself); 1.16's behaviour: Realms opens over this screen, which hands back to the screen it was
 * opened from as soon as Realms returns to it.
 */
public class RealmsBridge1165 extends RealmsScreen {
    private Screen previousScreen;

    public RealmsBridge1165() {
        super(Component.empty());
    }

    /** Opens Realms; leaving it returns to {@code screen}. */
    public void switchToRealms(Screen screen) {
        this.previousScreen = screen;
        Minecraft.getInstance().setScreen(new RealmsMainScreen(this));
    }

    /** The Realms notification screen a title screen draws over itself. */
    @Nullable
    public RealmsScreen getNotificationScreen(Screen screen) {
        this.previousScreen = screen;
        return new RealmsNotificationsScreen();
    }

    @Override
    protected void init() {
        Minecraft.getInstance().setScreen(this.previousScreen);
    }
}
