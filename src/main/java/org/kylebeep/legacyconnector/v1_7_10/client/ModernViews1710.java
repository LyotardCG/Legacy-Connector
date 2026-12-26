package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiButton;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiControls;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiIngameMenu;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiMainMenu;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiOptions;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreenOptionsSounds;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiVideoSettings;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.GuiScreenEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import org.slf4j.LoggerFactory;

/**
 * The game's own screens (Options, Video Settings, Controls, Sounds, Pause, Main Menu...) as the 1.7.10 screen each one replaces, so
 * legacy mods' {@code GuiScreenEvent.InitGuiEvent} handlers find them ({@code event.gui instanceof GuiOptions}), add {@code GuiButton}s
 * to {@code buttonList} and handle {@code ActionPerformedEvent}. The buttons become modern widgets of the real screen.
 */
public final class ModernViews1710 {
    private ModernViews1710() {}

    /** A legacy stand-in of a modern screen; displaying it (a mod's sub screen going back to its parent) shows the modern screen. */
    public interface View {
        Screen modern();

        /**
         * How far the modern screen's content sits to the right of where 1.7.10 drew this screen (legacy code works in the legacy frame; what it places
         * moves by this much). 0 for screens laid out alike.
         */
        default int mcc$offsetX() {
            return 0;
        }
    }

    public static final class Plain extends LegacyConfigScreens.ModernParent implements View {
        public Plain(Screen modern) {
            super(modern);
        }
    }

    public static final class MainMenu extends GuiMainMenu implements View {
        private final Screen modern;

        MainMenu(Screen modern) {
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    public static final class Options extends GuiOptions implements View {
        private final Screen modern;

        Options(Screen modern) {
            super(null, Minecraft.mcc$get$gameSettings(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    public static final class Pause extends GuiIngameMenu implements View {
        private final Screen modern;

        Pause(Screen modern) {
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    public static final class Video extends GuiVideoSettings implements View {
        private final Screen modern;

        Video(Screen modern) {
            super(null, Minecraft.mcc$get$gameSettings(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    public static final class Controls extends GuiControls implements View {
        private final Screen modern;

        Controls(Screen modern) {
            super(null, Minecraft.mcc$get$gameSettings(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    /** The survival inventory: inventory-tab mods (Galacticraft, Tinkers' Construct) match {@code event.gui instanceof GuiInventory} and place tabs from guiLeft/guiTop. */
    public static final class Inventory extends legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiInventory implements View {
        private final net.minecraft.client.gui.screens.inventory.InventoryScreen modern;

        Inventory(net.minecraft.client.gui.screens.inventory.InventoryScreen modern) {
            super(Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        /** {@link View#mcc$offsetX}: the modern inventory minus where 1.7.10's stood. */
        private int offsetX;

        @Override
        public void mcc$initView(Minecraft mc, int width, int height) {
            super.mcc$initView(mc, width, height);
            this.xSize = modern.getXSize();
            this.ySize = modern.getYSize();
            this.guiTop = modern.getGuiTop();
            // 1.7.10's InventoryEffectRenderer.initGui moved the inventory right while the player had potion effects (guiLeft = 160 + (width - xSize - 200) / 2),
            // to make room for the effect list on its left; the modern inventory stays put. Inventory-tab mods place their tabs for the moved one, some by
            // reading guiLeft, some by adding the same 60 themselves: the legacy side sees 1.7.10's position and what it places moves back by the difference.
            var player = net.minecraft.client.Minecraft.getInstance().player;
            boolean effects = player != null && !player.getActiveEffects().isEmpty() && !modern.getRecipeBookComponent().isVisible();
            int legacyLeft = effects ? 160 + (width - xSize - 200) / 2 : modern.getGuiLeft();
            this.guiLeft = legacyLeft;
            this.offsetX = modern.getGuiLeft() - legacyLeft;
        }

        @Override
        public int mcc$offsetX() {
            return offsetX;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    /**
     * The modern creative inventory as 1.7.10's {@code GuiContainerCreative}: handlers of its InitGuiEvent test {@code gui instanceof GuiContainerCreative}
     * and add their own buttons (a tab's filter control shown only while that tab is selected), reading the corner and size and the selected tab.
     */
    public static final class Creative extends legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainerCreative implements View {
        private final net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen modern;

        Creative(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen modern) {
            super(Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        @Override
        public void mcc$initView(Minecraft mc, int width, int height) {
            super.mcc$initView(mc, width, height);
            this.xSize = modern.getXSize();
            this.ySize = modern.getYSize();
            this.guiLeft = modern.getGuiLeft();
            this.guiTop = modern.getGuiTop();
        }

        /** {@code getSelectedTabIndex}: the 1.7.10 tab of the modern tab selected now, or an index of its own for a tab 1.7.10 has none for (asked each frame by the buttons that show only on one tab). */
        @Override
        public int func_147056_g() {
            org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui.syncShownTab(
                    org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui.selectedCreativeTab());
            return super.func_147056_g();
        }

        /** Before a hook of the mouse wheel runs: the slot under the pointer and the scroll position, which such hooks read from the private fields. */
        public void mcc$syncPointer() {
            var slot = modern.getSlotUnderMouse();
            legacyconnector.v1_7_10.net.minecraft.inventory.Slot legacy = null;
            if (slot != null) {
                var player = Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft());
                if (slot.container instanceof net.minecraft.world.entity.player.Inventory && player != null) {
                    legacy = new legacyconnector.v1_7_10.net.minecraft.inventory.Slot(player.inventory, slot.getContainerSlot(), slot.x, slot.y);
                } else {
                    // the item list: a copy of the one stack, as nothing a mod puts there may reach the game's list
                    var list = new legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic("tmp", true, 1);
                    if (slot.hasItem()) list.setInventorySlotContents(0, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(slot.getItem().copy()));
                    legacy = new legacyconnector.v1_7_10.net.minecraft.inventory.Slot(list, 0, slot.x, slot.y);
                }
            }
            mcc$pointAt(legacy);
            mcc$setScroll(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui.creativeScrollPosition(modern));
        }

        /**
         * {@code setCurrentCreativeTab}, which mods call by reflection to have a tab listed again after their own state changed. A tab that is already
         * shown keeps its scroll position: 1.7.10 went to the top, but a mod that lists its open tab again patched exactly that away.
         */
        @Override
        protected void mcc$select(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab) {
            org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui.selectCreativeTab(modern, tab);
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    public static final class Sounds extends GuiScreenOptionsSounds implements View {
        private final Screen modern;

        Sounds(Screen modern) {
            super(null, Minecraft.mcc$get$gameSettings(Minecraft.getMinecraft()));
            this.modern = modern;
        }

        @Override
        public Screen modern() {
            return modern;
        }
    }

    /** The 1.7.10 screens {@link #opening} named, with the modern one each stands for. */
    private static final java.util.Map<GuiScreen, Screen> OPENED = new java.util.WeakHashMap<>();

    /**
     * A screen that is about to open, as the 1.7.10 screen it was, for GuiOpenEvent. An object of just that class, not of a stand-in's: handlers also compare
     * the class (Aether's tabs). Shown by a mod later, it is the modern screen again.
     */
    static GuiScreen opening(Screen s) {
        GuiScreen named = null;
        try {
            boolean running = net.minecraft.client.Minecraft.getInstance() != null; // not in a unit test
            var player = running ? Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()) : null;
            var settings = running ? Minecraft.mcc$get$gameSettings(Minecraft.getMinecraft()) : null;
            if (s instanceof net.minecraft.client.gui.screens.TitleScreen) named = new GuiMainMenu();
            else if (s instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen && player != null) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainerCreative(player);
            else if (s instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen && player != null) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiInventory(player);
            else if (s instanceof net.minecraft.client.gui.screens.InBedChatScreen) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.GuiSleepMP();
            else if (s instanceof net.minecraft.client.gui.screens.ChatScreen chat) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.GuiChat(typed(chat));
            else if (s instanceof net.minecraft.client.gui.screens.DeathScreen) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.GuiGameOver();
            else if (s instanceof net.minecraft.client.gui.screens.PauseScreen) named = new GuiIngameMenu();
            else if (s instanceof net.minecraft.client.gui.screens.OptionsScreen) named = new GuiOptions(null, settings);
            else if (s instanceof net.minecraft.client.gui.screens.VideoSettingsScreen) named = new GuiVideoSettings(null, settings);
            else if (s instanceof net.minecraft.client.gui.screens.controls.ControlsScreen) named = new GuiControls(null, settings);
            // IC2 puts a chooser for its own volume sliders in front of it and goes on to it from there
            else if (s instanceof net.minecraft.client.gui.screens.SoundOptionsScreen) named = new GuiScreenOptionsSounds(null, settings);
            else if (s instanceof net.minecraft.client.gui.screens.worldselection.SelectWorldScreen) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.GuiSelectWorld(null);
            else if (s instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) named = new legacyconnector.v1_7_10.net.minecraft.client.gui.GuiMultiplayer(null);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Gui").debug("No 1.7.10 screen for {}: {}", s.getClass().getName(), e.toString());
        }
        if (named == null) return new Plain(s);
        synchronized (OPENED) {
            OPENED.put(named, s);
        }
        return named;
    }

    /** What the player finds in the line of a chat window that is opening ("/" after that key). */
    private static String typed(net.minecraft.client.gui.screens.ChatScreen chat) {
        try {
            var f = net.minecraft.client.gui.screens.ChatScreen.class.getDeclaredField("initial");
            f.setAccessible(true);
            return String.valueOf(f.get(chat));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    /**
     * Whether a mod's screen is one of the game's own with something added (Xaero's Minimap's options screen: 1.7.10's plus a button). The shim's own have
     * no contents, so the modern screen stays, gets what the mod's adds ({@link #placeButtons}) and is drawn where the mod's {@code drawScreen} calls the
     * game's ({@link #drawDressed}). One that never calls it drew nothing of the game's in 1.7.10 either and is a screen of its own.
     */
    static boolean dresses(GuiScreen screen, GuiScreen original, Screen modern) {
        if (original instanceof View || original instanceof GuiMainMenu || original instanceof legacyconnector.v1_7_10.net.minecraft.client.gui.GuiChat || !original.getClass().isInstance(screen)) return false;
        boolean container = original instanceof legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
        if (container ? ClientGui.overrides(screen, "drawGuiContainerBackgroundLayer", float.class, int.class, int.class)
                : !SuperCalls.made(screen.getClass(), "drawScreen", "(IIF)V")) return false;
        synchronized (OPENED) {
            OPENED.put(screen, modern);
        }
        synchronized (ModernViews1710.class) {
            slotScreen = modern;
            slotView = screen;
            slotDraws = !container && ClientGui.overrides(screen, "drawScreen", int.class, int.class, float.class);
        }
        return true;
    }

    /** The mod's version of a game screen that is being drawn, and what draws the game's part of it; both null outside {@link #compose}. */
    private static GuiScreen composing;
    private static Runnable gamePart;
    /** What the game's own part threw: no fault of the mod's, it goes on out. */
    private static Throwable gameFault;

    /** {@code GuiScreen.drawScreen}: true when the game's screen was drawn here, in the middle of a mod's version of it. */
    public static boolean drawGame(GuiScreen screen) {
        if (composing != screen || screen == null) return false;
        Runnable game = gamePart;
        gamePart = null; // once a frame
        try {
            if (game != null) game.run();
        } catch (RuntimeException | Error ex) {
            gameFault = ex;
            throw ex;
        }
        return true;
    }

    /** Draws a mod's version of a game screen; {@code game} draws the game's where the mod calls it. False when the mod failed before that. */
    static boolean compose(GuiScreen view, Runnable game, int mouseX, int mouseY, float partialTick) {
        composing = view;
        gamePart = game;
        try {
            view.drawScreen(mouseX, mouseY, partialTick);
            return true;
        } catch (RuntimeException | LinkageError ex) {
            if (ex == gameFault) throw ex;
            LoggerFactory.getLogger("LegacyConnector/Gui").warn("{} failed to draw, the game's own screen is shown: {}", view.getClass().getName(), ex.toString());
            synchronized (ModernViews1710.class) {
                if (slotView == view) slotDraws = false;
            }
            return gamePart == null;
        } finally {
            composing = null;
            gamePart = null;
            gameFault = null;
        }
    }

    private static synchronized GuiScreen drawnByMod(Screen modern) {
        return slotDraws && dressed(modern) ? slotView : null;
    }

    /** A modern screen a mod's version stands on: the mod's {@code drawScreen} draws, and the modern screen in it. The last listener, as the others may cancel. */
    static void drawDressed(ScreenEvent.Render.Pre e) {
        Screen modern = e.getScreen();
        GuiScreen view = drawnByMod(modern);
        if (view == null) return;
        GuiGraphics graphics = e.getGuiGraphics();
        RenderContext.beginGui(graphics);
        try {
            boolean drawn = compose(view, () -> {
                RenderContext.flushPending(); // what the mod drew before lies under it
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
                com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
                com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
                modern.renderWithTooltip(graphics, e.getMouseX(), e.getMouseY(), e.getPartialTick());
                graphics.flush();
            }, e.getMouseX(), e.getMouseY(), e.getPartialTick());
            if (drawn) e.setCanceled(true);
        } finally {
            RenderContext.end();
        }
    }

    private static synchronized boolean dressed(Screen modern) {
        return slotScreen == modern && slotView != null && !(slotView instanceof View);
    }

    /** The modern screen a 1.7.10 one stands for, null when it is a screen of its own. */
    static Screen modernOf(GuiScreen screen) {
        if (screen instanceof View view) return view.modern();
        if (screen instanceof LegacyConfigScreens.ModernParent parent) return parent.modern();
        synchronized (OPENED) {
            return OPENED.get(screen);
        }
    }

    private static Screen slotScreen;
    private static GuiScreen slotView;
    /** The mod's version in {@link #slotView} has a {@code drawScreen} of its own. */
    private static boolean slotDraws;

    /** {@link #of} for code outside this package (coremod places that offer the screen's legacy view). */
    public static GuiScreen openView(Screen s) {
        return of(s);
    }

    /** The stand-in of the screen open now (the same object while it stays open, so a mod's sub screen can return to it). */
    static synchronized GuiScreen of(Screen s) {
        if (slotScreen != s || slotView == null) {
            slotScreen = s;
            slotView = viewOf(s);
        }
        slotView.mcc$initView(Minecraft.getMinecraft(), s.width, s.height);
        return slotView;
    }

    static synchronized void closed(Screen s) {
        if (slotScreen == s) {
            slotScreen = null;
            slotView = null;
        }
    }

    private static GuiScreen viewOf(Screen s) {
        try {
            if (s instanceof net.minecraft.client.gui.screens.TitleScreen) return new MainMenu(s);
            if (s instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen cs && Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()) != null) return new Creative(cs);
            if (s instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen inv && Minecraft.mcc$get$thePlayer(Minecraft.getMinecraft()) != null) return new Inventory(inv);
            if (s instanceof net.minecraft.client.gui.screens.OptionsScreen) return new Options(s);
            if (s instanceof net.minecraft.client.gui.screens.PauseScreen) return new Pause(s);
            if (s instanceof net.minecraft.client.gui.screens.VideoSettingsScreen) return new Video(s);
            if (s instanceof net.minecraft.client.gui.screens.controls.ControlsScreen) return new Controls(s);
            if (s instanceof net.minecraft.client.gui.screens.SoundOptionsScreen) return new Sounds(s);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Gui").debug("No typed legacy view of {}: {}", s.getClass().getName(), e.toString());
        }
        return new Plain(s);
    }

    /**
     * ScreenEvent.Init.Post of a game screen: posts the legacy InitGuiEvents with a stand-in, and the buttons the handlers added
     * become widgets of the screen. Legacy-hosted screens post their own events (ScreenEvents1710).
     */
    static void onInit(ScreenEvent.Init.Post e) {
        Screen screen = e.getScreen();
        if (screen instanceof LegacyScreen || screen instanceof LegacyContainerScreen) return;
        if (!dressed(screen) && !ScreenEvents1710.wants(GuiScreenEvent.InitGuiEvent.Post.class) && !ScreenEvents1710.wants(GuiScreenEvent.InitGuiEvent.Pre.class)) return;
        List<ButtonWidget> widgets = new ArrayList<>();
        Placed placed = placeButtons(screen);
        for (GuiButton b : placed.added()) {
            ButtonWidget widget = new ButtonWidget(placed.view(), b);
            widgets.add(widget);
            e.addListener(widget);
        }
        org.kylebeep.legacyconnector.client.ResizedScreens.watch(screen, resized -> replaceButtons(resized, widgets));
    }

    private record Placed(GuiScreen view, List<GuiButton> added) {}

    /** Posts the InitGuiEvents for a game screen at its current size: the buttons the handlers added, placed. */
    private static Placed placeButtons(Screen screen) {
        GuiScreen view = of(screen);
        int dx = view instanceof View v ? v.mcc$offsetX() : 0;
        // the game's initGui added its buttons: a mod's version that does not call it had only its own
        boolean gameButtons = view instanceof View || SuperCalls.made(view.getClass(), "initGui", "()V");
        var buttons = view.mcc$buttons();
        buttons.clear();
        // the screen's own buttons, as GuiButtons, so handlers can find "Mods", place theirs beside it, move or remove vanilla ones
        List<Mirror> mirrors = new ArrayList<>();
        int index = 0;
        for (GuiEventListener child : new ArrayList<>(screen.children())) {
            if (child instanceof AbstractButton w) {
                Mirror m = new Mirror(w, idOf(w, index++));
                m.shift(-dx); // into the legacy frame
                mirrors.add(m);
                buttons.add(m);
            }
        }
        try {
            // 1.7.10: if (!post(Pre)) { buttonList.clear(); initGui(); } post(Post): buttons a Pre handler added are gone (mods that
            // subscribe to the base InitGuiEvent add theirs in both phases and would show twice), the screen's own come back
            if (!MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.InitGuiEvent.Pre(view, buttons))) {
                buttons.clear();
                if (!(view instanceof View)) view.initGui(); // a mod's own version of this screen
                if (gameButtons) buttons.addAll(0, mirrors);
            }
            MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.InitGuiEvent.Post(view, buttons));
        } catch (RuntimeException | LinkageError ex) {
            LoggerFactory.getLogger("LegacyConnector/Gui").warn("A legacy InitGuiEvent handler failed on {}: {}", screen.getClass().getSimpleName(), ex.toString());
        }
        if (!gameButtons) {
            for (GuiEventListener child : screen.children()) {
                if (child instanceof AbstractWidget w && !(w instanceof ButtonWidget)) w.visible = w.active = false;
            }
        }
        List<int[]> taken = new ArrayList<>();
        for (Mirror m : mirrors) {
            m.shift(dx);
            m.syncBack(buttons.contains(m));
            if (buttons.contains(m) && m.visible) taken.add(new int[] {m.xPosition, m.yPosition, m.width, m.height});
        }
        List<GuiButton> added = new ArrayList<>();
        for (Object o : new ArrayList<>(buttons)) {
            if (!(o instanceof GuiButton b) || b instanceof Mirror) continue;
            b.xPosition += dx; // placed in the legacy frame
            if (b.visible) {
                // mods placed their buttons for the old layout: one on top of a vanilla button moves to the nearest free spot
                int[] spot = org.kylebeep.legacyconnector.client.ButtonPlacement.freeSpot(new int[] {b.xPosition, b.yPosition, b.width, b.height}, taken, screen.width, screen.height);
                b.xPosition = spot[0];
                b.yPosition = spot[1];
                taken.add(spot);
            }
            added.add(b);
        }
        return new Placed(view, added);
    }

    /** The screen was resized without a new init: the handlers place their buttons again, and the widgets take over the new ones. */
    private static void replaceButtons(Screen screen, List<ButtonWidget> widgets) {
        List<GuiButton> fresh = new ArrayList<>(placeButtons(screen).added());
        for (ButtonWidget widget : widgets) {
            GuiButton match = null;
            for (GuiButton b : fresh) {
                if (b.getClass() == widget.button.getClass() && b.id == widget.button.id) {
                    match = b;
                    break;
                }
            }
            if (match == null) {
                widget.button.visible = false;
                continue;
            }
            fresh.remove(match);
            widget.button = match;
            widget.setPosition(match.xPosition, match.yPosition);
        }
    }

    /** 1.7.10's button ids for the buttons of the title and pause screens that mods look for; others are numbered from 1000. */
    private static int idOf(AbstractButton w, int index) {
        if (w.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
            switch (t.getKey()) {
                case "menu.singleplayer", "menu.returnToGame" -> {
                    return t.getKey().equals("menu.singleplayer") ? 1 : 4;
                }
                case "menu.multiplayer" -> {
                    return 2;
                }
                case "menu.online" -> {
                    return 14;
                }
                case "menu.options" -> {
                    return 0;
                }
                case "menu.quit", "menu.returnToMenu", "menu.disconnect" -> {
                    return 1;
                }
                case "gui.advancements" -> {
                    return 5;
                }
                case "gui.stats" -> {
                    return 6;
                }
                case "menu.shareToLan" -> {
                    return 7;
                }
                default -> { }
            }
        }
        return 1000 + index;
    }

    /** One of the screen's own buttons, as a GuiButton the handlers can read, move, rename, hide or remove. */
    private static final class Mirror extends GuiButton {
        private final AbstractButton widget;
        private int x0;
        private final int y0;
        private final String text0;

        Mirror(AbstractButton widget, int id) {
            super(id, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), widget.getMessage().getString());
            this.widget = widget;
            this.x0 = xPosition;
            this.y0 = yPosition;
            this.text0 = displayString;
            this.enabled = widget.active;
            this.visible = widget.visible;
        }

        void shift(int d) {
            xPosition += d;
            x0 += d;
        }

        void syncBack(boolean kept) {
            if (!kept) {
                widget.visible = false;
                widget.active = false;
                return;
            }
            if (xPosition != x0 || yPosition != y0) widget.setPosition(xPosition, yPosition);
            if (width != widget.getWidth()) widget.setWidth(width);
            if (height != widget.getHeight()) widget.setHeight(height);
            widget.visible = visible;
            widget.active = enabled;
            if (displayString != null && !displayString.equals(text0)) widget.setMessage(Component.literal(displayString));
        }
    }

    /** A legacy button added to a game screen: drawn by the legacy code, its press announced as ActionPerformedEvent. */
    private static final class ButtonWidget extends AbstractWidget implements org.kylebeep.legacyconnector.client.LegacyWidgets.Added {
        private final GuiScreen view;
        private GuiButton button;

        @Override
        public boolean mcc$shown() {
            return visible && button != null && button.visible;
        }

        ButtonWidget(GuiScreen view, GuiButton button) {
            super(button.xPosition, button.yPosition, button.width, button.height, Component.literal(button.displayString == null ? "" : button.displayString));
            this.view = view;
            this.button = button;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            setX(button.xPosition);
            setY(button.yPosition);
            setWidth(button.width);
            setHeight(button.height);
            // the widget itself stays visible: an AbstractWidget that is not never renders again, so a button the mod shows later (a tab
            // column hidden until its creative tab is picked) stayed hidden for good
            if (!button.visible) return;
            RenderContext.beginGui(graphics);
            try {
                button.drawButton(Minecraft.getMinecraft(), mouseX, mouseY);
            } catch (RuntimeException | LinkageError ex) {
                button.visible = false;
                LoggerFactory.getLogger("LegacyConnector/Gui").warn("A legacy button {} failed to draw: {}", button.getClass().getName(), ex.toString());
            } finally {
                RenderContext.end();
            }
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return button.visible && super.isMouseOver(mouseX, mouseY);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
            if (mouseButton != 0 || !button.mousePressed(Minecraft.getMinecraft(), (int) mouseX, (int) mouseY)) return false;
            press();
            return true;
        }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (isFocused() && button.enabled && (key == 257 || key == 32 || key == 335)) {
                press();
                return true;
            }
            return false;
        }

        private void press() {
            var pre = new GuiScreenEvent.ActionPerformedEvent.Pre(view, button, view.mcc$buttons());
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            try {
                if (MinecraftForge.EVENT_BUS.post(pre)) return;
                pre.button.playPressSound(legacyconnector.v1_7_10.net.minecraft.client.audio.SoundHandler.INSTANCE);
                // Forge posted Post only while the screen was still open: a handler of the base event that opened another screen in Pre
                // (an inventory tab) would otherwise run again and reopen it
                if (net.minecraft.client.Minecraft.getInstance().screen != screen) return;
                if (!(view instanceof View)) {
                    view.mcc$actionPerformed(pre.button); // a mod's own version of this screen
                    if (net.minecraft.client.Minecraft.getInstance().screen != screen) return;
                }
                MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.ActionPerformedEvent.Post(view, pre.button, view.mcc$buttons()));
            } catch (RuntimeException | LinkageError ex) {
                LoggerFactory.getLogger("LegacyConnector/Gui").warn("A legacy button action failed: {}", ex.toString());
            }
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            button.mouseReleased((int) mouseX, (int) mouseY);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
