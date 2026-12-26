package legacyconnector.v1_7_10.codechicken.nei.guihook;

import java.awt.Point;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderItem;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * NEI's per-GUI hook manager: the handler lists mods register into (tooltips, input, objects, drawing). The layer's JEI bridge draws the
 * overlay itself, so the lists are only consulted by the helpers below (item names and the stack under the cursor).
 */
public class GuiContainerManager {
    public static final LinkedList<IContainerTooltipHandler> tooltipHandlers = new LinkedList<>();
    public static final LinkedList<IContainerInputHandler> inputHandlers = new LinkedList<>();
    public static final LinkedList<IContainerDrawHandler> drawHandlers = new LinkedList<>();
    public static final List<IContainerObjectHandler> objectHandlers = new CopyOnWriteArrayList<>();

    /** Asked for every slot click of a legacy container GUI, the newest first; the last one clicks the slot. */
    public static final LinkedList<IContainerSlotClickHandler> slotClickHandlers = new LinkedList<>();
    /** What NEI draws items with ({@code zLevel} is the depth it draws at). */
    public static RenderItem drawItems = net.minecraft.client.Minecraft.getInstance() == null ? null : new RenderItem();
    /** The depth of the matrix stack that {@link #checkMatrixStack} expects, -1 while nothing is expected. */
    private static int modelviewDepth = -1;

    static {
        addSlotClickHandler(new DefaultSlotClickHandler());
        TemplateRecipeHandler.RecipeTransferRectHandler areas = new TemplateRecipeHandler.RecipeTransferRectHandler();
        addInputHandler(areas);
        addTooltipHandler(areas);
    }

    public final GuiContainer window;
    /** The tooltip handlers for this screen: the screen itself first when it is one, then the registered ones. */
    private List<IContainerTooltipHandler> instanceTooltipHandlers;

    public GuiContainerManager(GuiContainer gui) {
        this.window = gui;
        if (gui instanceof IContainerTooltipHandler own) {
            instanceTooltipHandlers = new LinkedList<>();
            instanceTooltipHandlers.add(own);
            instanceTooltipHandlers.addAll(tooltipHandlers);
        } else {
            instanceTooltipHandlers = tooltipHandlers;
        }
    }

    /** The manager of the open screen, null when that is no legacy container GUI. */
    public static GuiContainerManager getManager() {
        return getManager(NEIClientUtils.getGuiContainer());
    }

    public static synchronized GuiContainerManager getManager(GuiContainer gui) {
        if (gui == null) return null;
        if (gui.mcc$hookManager == null) gui.mcc$hookManager = new GuiContainerManager(gui);
        return gui.mcc$hookManager;
    }

    public static void addTooltipHandler(IContainerTooltipHandler handler) {
        tooltipHandlers.add(handler);
    }

    public static void addInputHandler(IContainerInputHandler handler) {
        inputHandlers.add(handler);
    }

    public static void addDrawHandler(IContainerDrawHandler handler) {
        drawHandlers.add(handler);
    }

    public static void addObjectHandler(IContainerObjectHandler handler) {
        objectHandlers.add(handler);
    }

    /** The handler is asked before those registered earlier. */
    public static void addSlotClickHandler(IContainerSlotClickHandler handler) {
        slotClickHandlers.addFirst(handler);
    }

    /** Whether a mod added a slot click handler (without one the hosting screen clicks its slots itself). */
    public static boolean mcc$hasSlotClickHandlers() {
        return slotClickHandlers.size() > 1;
    }

    /** False when an object handler says its object under the cursor draws its own tooltip, or a stack is held. */
    public static boolean shouldShowTooltip(GuiContainer gui) {
        for (IContainerObjectHandler h : objectHandlers) if (!h.shouldShowTooltip(gui)) return false;
        var player = net.minecraft.client.Minecraft.getInstance() == null ? null : org.kylebeep.legacyconnector.v1_7_10.client.ClientPlayers.local();
        return player == null || player.containerMenu.getCarried().isEmpty();
    }

    /** What an object handler shows under the cursor, else the stack of the slot there. */
    public static ItemStack getStackMouseOver(GuiContainer gui) {
        if (gui == null) return null;
        Point mouse = GuiDraw.getMousePosition();
        for (IContainerObjectHandler h : objectHandlers) {
            ItemStack stack = h.getStackUnderMouse(gui, mouse.x, mouse.y);
            if (stack != null) return stack;
        }
        Slot slot = getSlotMouseOver(gui);
        return slot == null ? null : slot.getStack();
    }

    /** The slot under the cursor, null where an object lies over it. */
    public static Slot getSlotMouseOver(GuiContainer gui) {
        if (gui == null) return null;
        Point mouse = GuiDraw.getMousePosition();
        return getManager(gui).objectUnderMouse(mouse.x, mouse.y) ? null : gui.mcc$slotAt(mouse.x, mouse.y);
    }

    public boolean objectUnderMouse(int mousex, int mousey) {
        for (IContainerObjectHandler h : objectHandlers) if (h.objectUnderMouse(window, mousex, mousey)) return true;
        return false;
    }

    /** The name in the colour of its rarity. */
    public static String itemDisplayNameShort(ItemStack stack) {
        return itemDisplayNameMultiline(stack, null, false).get(0);
    }

    /**
     * The stack's tooltip: the name in the colour of its rarity, the other lines in grey. With the handlers it is the advanced one when the player
     * has those on. A stack whose item throws (a subtype the mod never meant to exist) is "Unnamed", never a failure of the caller.
     */
    public static List<String> itemDisplayNameMultiline(ItemStack stack, GuiContainer gui, boolean includeHandlers) {
        List<String> lines = null;
        try {
            var mc = net.minecraft.client.Minecraft.getInstance() == null ? null : Minecraft.getMinecraft();
            boolean advanced = includeHandlers && mc != null && Minecraft.mcc$get$gameSettings(mc).advancedItemTooltips;
            lines = stack.getTooltip(mc == null ? null : Minecraft.mcc$get$thePlayer(mc), advanced);
        } catch (Throwable e) {
            // stays unnamed
        }
        lines = lines == null ? new ArrayList<>() : new ArrayList<>(lines);
        if (lines.isEmpty()) lines.add("Unnamed");
        else if (lines.get(0) == null || lines.get(0).isEmpty()) lines.set(0, "Unnamed");
        if (includeHandlers) {
            for (IContainerTooltipHandler h : tooltipHandlers) lines = h.handleItemDisplayName(gui, stack, lines);
        }
        String colour = "";
        try {
            colour = stack.getRarity().rarityColor.toString();
        } catch (RuntimeException | LinkageError e) {
            // an item that cannot tell its rarity (NEI failed here)
        }
        lines.set(0, colour + lines.get(0));
        for (int i = 1; i < lines.size(); i++) lines.set(i, "\u00a77" + lines.get(i));
        return lines;
    }

    /** The tooltip in one line without colours, its lines joined by "#" (what NEI's search looks through). */
    public static String concatenatedDisplayName(ItemStack stack, boolean includeHandlers) {
        return EnumChatFormatting.getTextWithoutFormattingCodes(String.join("#", itemDisplayNameMultiline(stack, null, includeHandlers)));
    }

    public static FontRenderer getFontRenderer(ItemStack stack) {
        FontRenderer f = stack == null || stack.getItem() == null ? null : stack.getItem().getFontRenderer(stack);
        return f != null ? f : legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
    }

    /**
     * The depth of the matrix stack around an item's drawing, so that a renderer that forgot to pop is noticed. The game keeps no GL matrix stack to
     * count any more: {@code glGetInteger} answers the same number every time, and the layer balances the stack around legacy drawing itself.
     */
    public static void enableMatrixStackLogging() {
        modelviewDepth = GL11.glGetInteger(GL_MODELVIEW_STACK_DEPTH);
    }

    public static void disableMatrixStackLogging() {
        modelviewDepth = -1;
    }

    public static boolean checkMatrixStack() {
        return modelviewDepth < 0 || GL11.glGetInteger(GL_MODELVIEW_STACK_DEPTH) == modelviewDepth;
    }

    public static void restoreMatrixStack() {
        if (modelviewDepth < 0) return;
        for (int i = GL11.glGetInteger(GL_MODELVIEW_STACK_DEPTH); i > modelviewDepth; i--) GL11.glPopMatrix();
    }

    private static final int GL_MODELVIEW_STACK_DEPTH = 2979, GL_LIGHTING = 2896, GL_DEPTH_TEST = 2929, GL_ALPHA_TEST = 3008;

    public static void enable3DRender() {
        GL11.glEnable(GL_LIGHTING);
        GL11.glEnable(GL_DEPTH_TEST);
    }

    public static void enable2DRender() {
        GL11.glDisable(GL_LIGHTING);
        GL11.glDisable(GL_DEPTH_TEST);
    }

    /** Draws the tooltip for the mouse: the handlers' own lines, else those of the stack there as the handlers change them. */
    public void renderToolTips(int mousex, int mousey) {
        List<String> tooltip = new LinkedList<>();
        FontRenderer font = GuiDraw.fontRenderer;
        for (IContainerTooltipHandler h : instanceTooltipHandlers) tooltip = h.handleTooltip(window, mousex, mousey, tooltip);
        if (tooltip.isEmpty() && shouldShowTooltip(window)) {
            ItemStack stack = getStackMouseOver(window);
            font = getFontRenderer(stack);
            if (stack != null) tooltip = itemDisplayNameMultiline(stack, window, true);
            for (IContainerTooltipHandler h : instanceTooltipHandlers) tooltip = h.handleItemTooltip(window, stack, mousex, mousey, tooltip);
        }
        // NEI marked the first line for the gap below it, which this drawMultilineTip leaves by itself
        GuiDraw.drawMultilineTip(font, mousex + 12, mousey - 12, tooltip);
    }

    public void renderSlotUnderlay(Slot slot) {
        for (IContainerDrawHandler h : drawHandlers) h.renderSlotUnderlay(window, slot);
    }

    public void renderSlotOverlay(Slot slot) {
        for (IContainerDrawHandler h : drawHandlers) h.renderSlotOverlay(window, slot);
        GL11.glEnable(GL_ALPHA_TEST);
    }

    /** A click on a slot: every handler before, then each in turn (told whether one before it took the click), then every handler after. */
    public void handleMouseClick(Slot slot, int slotIndex, int button, int modifier) {
        for (IContainerSlotClickHandler h : slotClickHandlers) h.beforeSlotClick(window, slotIndex, button, slot, modifier);
        boolean handled = false;
        for (IContainerSlotClickHandler h : slotClickHandlers) handled = h.handleSlotClick(window, slotIndex, button, slot, modifier, handled);
        for (IContainerSlotClickHandler h : slotClickHandlers) h.afterSlotClick(window, slotIndex, button, slot, modifier);
    }

    public void load() {
    }

    public void refresh() {
    }
}
