package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The few client helpers of NEI that mods' recipe handlers call. */
public class NEIClientUtils {
    public static boolean areStacksSameType(ItemStack a, ItemStack b) {
        return NEIServerUtils.areStacksSameType(a, b);
    }

    public static boolean areStacksSameTypeCrafting(ItemStack a, ItemStack b) {
        return NEIServerUtils.areStacksSameTypeCrafting(a, b);
    }

    /** The stack in the local player's hand (null for an empty hand). */
    public static ItemStack getHeldItem() {
        var player = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$thePlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft());
        return player == null ? null : player.getHeldItem();
    }

    /** The open container GUI of a legacy mod, null for any other screen. */
    public static legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer getGuiContainer() {
        if (net.minecraft.client.Minecraft.getInstance() == null) return null;
        var screen = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$currentScreen(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft());
        return screen instanceof legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer gui ? gui : null;
    }

    /** Sets the quantity and shows it in {@link LayoutManager#quantity}. */
    public static void setItemQuantity(int i) {
        NEIClientConfig.mcc$itemQuantity(i);
        if (LayoutManager.quantity != null) LayoutManager.quantity.setText(Integer.toString(i));
    }

    /** A line in the player's own chat. */
    public static void printChatMessage(legacyconnector.v1_7_10.net.minecraft.util.IChatComponent msg) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null && mc.gui != null) mc.gui.getChat().addMessage(msg.mcc$toModern());
    }

    public static void playClickSound() {
        if (net.minecraft.client.Minecraft.getInstance() != null) ClickSound.play();
    }

    /** Apart from the rest: the sound's type would have to load when a server verifies the class. */
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private static final class ClickSound {
        static void play() {
            net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                    net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    /** Whether the stack is a real item (not null, with an item): NEI's item list only holds those. */
    public static boolean isValidItem(ItemStack stack) {
        return stack != null && stack.getItem() != null;
    }

    /** Whether a shift key is held (NEI: left or right shift; handlers show alternative recipes or amounts with it). */
    public static boolean shiftKey() {
        return legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen.isShiftKeyDown();
    }

    /** Whether a control key is held (the command key on macOS, as the game's own check). */
    public static boolean controlKey() {
        return legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen.isCtrlKeyDown();
    }

    /** Whether an alt key is held. */
    public static boolean altKey() {
        return net.minecraft.client.gui.screens.Screen.hasAltDown();
    }

    /** NEI translated its own keys; the name of a recipe handler falls back to the key. */
    public static String translate(String key, Object... params) {
        return key;
    }
}
