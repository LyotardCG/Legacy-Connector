package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** CodeChickenLib's text helpers. */
public class FontUtils {
    public static FontRenderer fontRenderer = FontRenderer.INSTANCE;
    public static final String[] prefixes = {"K", "M", "G"};

    public static void drawCenteredString(String s, int xCenter, int y, int colour) {
        fontRenderer.drawString(s, xCenter - fontRenderer.getStringWidth(s) / 2, y, colour);
    }

    public static void drawRightString(String s, int xRight, int y, int colour) {
        fontRenderer.drawString(s, xRight - fontRenderer.getStringWidth(s), y, colour);
    }

    /**
     * The number in the corner of a slot, small when it is long.
     *
     * @param quantity the text, or null for the stack's size: as it is (mode 0), or in stacks and rest, "2s16" (modes 1 and 2)
     */
    public static void drawItemQuantity(int x, int y, ItemStack item, String quantity, int mode) {
        if (item == null || quantity == null && ItemStack.mcc$get$stackSize(item) <= 1) return;
        String text = quantity != null ? quantity : quantityText(ItemStack.mcc$get$stackSize(item), mode);
        double scale = text.length() > 2 ? 0.5 : 1;
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 16 - fontRenderer.getStringWidth(text) * scale, y + 16 - 8 * scale, 0);
        GL11.glScaled(scale, scale, 1);
        fontRenderer.drawStringWithShadow(text, 0, 0, 0xFFFFFF);
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private static String quantityText(int size, int mode) {
        if (mode != 1 && mode != 2) return Integer.toString(size);
        return (size >= 64 ? size / 64 + "s" : "") + (size % 64 > 0 ? size % 64 : "");
    }
}
