package org.kylebeep.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.OwnTooltips1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OwnMethods1201;

/** The hovered item's tooltip drawn through the put-back {@code Screen.renderTooltip(pose, stack, x, y)}, so that hooks at its head or end run (render thread only). */
public final class ItemTooltip1165 {
    /** The put-back method of a screen. */
    public interface Drawn {
        void legacyconnector$itemTooltip1165(PoseStack pose, ItemStack stack, int x, int y);
    }

    /** What 1.21.1 was about to draw, at a place the old method may have been handed changed. */
    public interface Drawing {
        void at(int x, int y);
    }

    private static Boolean hooked;
    private static Drawing pending;
    private static ItemStack pendingStack;

    /**
     * Whether a mod's screen class has the method of its own ({@code Screen.renderTooltip} was not final): the game asked that one. Or one of the methods the
     * old body called in turn, which then draws the tooltip.
     */
    private static final ClassValue<Boolean> OWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, "renderTooltip", void.class, PoseStack.class, ItemStack.class, int.class, int.class) != null
                    || OwnTooltips1192.onTheWayOfAnItem(type);
        }
    };

    private ItemTooltip1165() {}

    /** Whether the old method of this screen does anything of a mod's: a translated mixin hooks it, or the screen has its own. */
    public static boolean asked(Object screen) {
        return hooked() || screen != null && OWN.get(screen.getClass());
    }

    /** Whether a translated mixin hooks the old method (decided once: every mixin on the class is known when a screen draws). */
    public static boolean hooked() {
        Boolean h = hooked;
        if (h == null) {
            hooked = h = LegacyHookTargets.hooked("net/minecraft/client/gui/screens/Screen", "renderTooltip",
                    "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V");
        }
        return h;
    }

    /** Asks {@code screen}'s old method; a hook that cancels it draws the tooltip itself, or none. */
    public static void draw(Drawn screen, PoseStack pose, ItemStack stack, int x, int y, Drawing drawing) {
        Drawing outer = pending;
        ItemStack outerStack = pendingStack;
        pending = drawing;
        pendingStack = stack;
        try {
            screen.legacyconnector$itemTooltip1165(pose, stack, x, y);
        } finally {
            pending = outer;
            pendingStack = outerStack;
        }
    }

    /** The item tooltip of any screen (the villagers' trades, the stonecutter, an item in the chat, a mod's own call); false when no mod has a part in the old method. */
    public static boolean draw(Screen screen, PoseStack pose, ItemStack stack, int x, int y, Drawing drawing) {
        if (!asked(screen) || !(screen instanceof Drawn drawn)) return false;
        draw(drawn, pose, stack, x, y, drawing);
        return true;
    }

    /** The old method's body: the drawing it stands in front of; called by someone else (a mod's super call), or with another stack, the tooltip of it. */
    public static void body(Screen screen, PoseStack pose, ItemStack stack, int x, int y) {
        Drawing drawing = pending;
        pending = null; // a tooltip drawn from within the drawing is its own
        if (drawing != null && stack == pendingStack && !OwnTooltips1192.onTheWayOfAnItem(screen.getClass())) drawing.at(x, y);
        else Gui1192.itemTooltip(screen, pose, stack, x, y);
    }
}
