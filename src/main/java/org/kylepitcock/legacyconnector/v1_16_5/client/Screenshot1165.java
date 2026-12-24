package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.util.function.Consumer;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

/**
 * Forward stage A1, 1.16's {@code ScreenShotHelper} (Mojang: {@code Screenshot}) methods that took a width and height. 1.16 read the size of the
 * render target it was handed and left those arguments unused (render targets were always on), and 1.17 dropped them, so the calls go to the
 * 1.21.1 methods without them.
 */
public final class Screenshot1165 {
    private Screenshot1165() {
    }

    public static void grab(File gameDirectory, int width, int height, RenderTarget target, Consumer<Component> messages) {
        Screenshot.grab(gameDirectory, target, messages);
    }

    public static void grab(File gameDirectory, String name, int width, int height, RenderTarget target, Consumer<Component> messages) {
        Screenshot.grab(gameDirectory, name, target, messages);
    }

    public static NativeImage takeScreenshot(int width, int height, RenderTarget target) {
        return Screenshot.takeScreenshot(target);
    }
}
