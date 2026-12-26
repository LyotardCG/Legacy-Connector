package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListDirt1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListLook;

/**
 * 1.19.2's {@code OptionsList(minecraft, width, height, top, bottom, itemHeight)} for a settings screen of a mod's own (not an options sub screen):
 * 1.21.1's list takes the options screen whose layout places it and whose width its rows centre on. The list gets a host screen of the given width
 * and is then placed between top and bottom, as 1.19.2's was.
 */
public final class OptionsLists1192 {
    private OptionsLists1192() {}

    public static OptionsList create(Minecraft minecraft, int width, int height, int top, int bottom, int itemHeight) {
        OptionsList list = new OptionsList(minecraft, width, new Host(minecraft, width, height));
        list.updateSizeAndPosition(width, Math.max(0, bottom - top), top);
        return look(list, width, height);
    }

    /** Drawn as in the version of the mod that builds it now. */
    public static OptionsList look(OptionsList list, int width, int height) {
        LegacyListLook look = (LegacyListLook) list;
        look.legacyconnector$size(width, height);
        look.legacyconnector$era(LegacyListDirt1201.era(LegacyCallers.callerWrittenFor()));
        return list;
    }

    /** 1.19.2 {@code addSmall(left, right)}: 1.21.1's takes the options as varargs. */
    public static void addSmall(OptionsList list, OptionInstance<?> left, OptionInstance<?> right) {
        if (right == null) list.addSmall(new OptionInstance<?>[] {left});
        else list.addSmall(left, right);
    }

    /** The options screen a list made for a mod's own screen belongs to: only its size is read (rows centre on its width). */
    static final class Host extends OptionsSubScreen {
        Host(Minecraft minecraft, int width, int height) {
            super(null, minecraft.options, Component.empty());
            this.width = width;
            this.height = height;
        }

        @Override
        protected void addOptions() {
        }
    }
}
