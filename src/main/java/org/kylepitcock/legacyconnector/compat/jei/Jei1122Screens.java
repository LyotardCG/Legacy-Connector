package org.kylepitcock.legacyconnector.compat.jei;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.FluidBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylepitcock.legacyconnector.v1_12_2.client.LegacyContainerScreen1122;
import org.kylepitcock.legacyconnector.v1_12_2.client.LegacyScreen1122;

/**
 * JEI 4's (1.12.2) global and screen GUI handlers on the modern JEI. A global handler keeps its areas clear of JEI's overlay on every screen
 * and names the ingredient under the mouse on any screen (JEI's show-recipe and show-uses keys then work on a mod's own screens). A screen
 * handler says where a legacy screen's GUI sits; legacy screens are hosted by one modern screen class each (plain screens, containers), so one
 * modern handler per host class asks the legacy handlers registered for the legacy screen it shows.
 */
final class Jei1122Screens {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/JEI1122");
    private static final Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private Jei1122Screens() {}

    /** The legacy object of a modern ingredient (item and fluid stacks), or null for other kinds. */
    static Object legacyOf(Object modern) {
        if (modern instanceof net.minecraft.world.item.ItemStack s) return s.isEmpty() ? null : Stacks1122.fromModern(s);
        if (modern instanceof net.minecraftforge.fluids.FluidStack f) return f.isEmpty() ? null : FluidBridge1122.fromModern(f);
        return null;
    }

    /** The modern clickable ingredient of a legacy item or fluid stack over {@code area}. */
    static Optional<? extends IClickableIngredient<?>> clickable(IClickableIngredientFactory factory, Object legacy, Rect2i area) {
        if (legacy instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemStack s && !s.isEmpty()) {
            var modern = Stacks1122.toModern(s);
            if (!modern.isEmpty()) return factory.createBuilder(VanillaTypes.ITEM_STACK, modern).buildWithArea(area);
        } else if (legacy instanceof legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack f) {
            var modern = FluidBridge1122.toModern(f);
            if (modern != null && !modern.isEmpty()) return factory.createBuilder(ForgeTypes.FLUID_STACK, modern).buildWithArea(area);
        }
        return Optional.empty();
    }

    /** The ingredient a legacy plugin is bookmarking right now (one key press long), or null. */
    private static Object bookmarking;

    /**
     * JEI 4's {@code BookmarkList.add} (FTB Library's bookmark key on its own screens): JEI's own bookmark action for that ingredient. The
     * ingredient is, for one key press, the ingredient under the mouse of a global handler, and the press of JEI's bookmark key goes through
     * the screen key event JEI listens to, so JEI bookmarks it as its own key does: added when not bookmarked yet, false when JEI did not
     * take it (already bookmarked, no JEI, the key unbound or a mouse button).
     */
    static boolean bookmark(Object legacy) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        Screen screen = mc.screen;
        if (legacy == null || screen == null || !mc.isSameThread()) return false;
        net.minecraft.client.KeyMapping key = null;
        for (var k : mc.options.keyMappings) if ("key.jei.bookmark".equals(k.getName())) key = k;
        if (key == null || key.isUnbound()) return false;
        var bound = key.getKey();
        if (bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE) return false;
        int keyCode = bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM ? bound.getValue() : -1;
        int scanCode = bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.SCANCODE ? bound.getValue() : 0;
        int modifiers = switch (key.getKeyModifier()) {
            case CONTROL -> org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL;
            case SHIFT -> org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT;
            case ALT -> org.lwjgl.glfw.GLFW.GLFW_MOD_ALT;
            default -> 0;
        };
        Object before = bookmarking;
        bookmarking = legacy;
        try {
            var event = new net.minecraftforge.client.event.ScreenEvent.KeyPressed.Pre(screen, keyCode, scanCode, modifiers);
            return net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        } finally {
            bookmarking = before;
        }
    }

    /** The ingredient being bookmarked as the ingredient under the mouse, while {@link #bookmark} runs. */
    private static final class Bookmarking implements mezz.jei.api.gui.handlers.IGlobalGuiHandler {
        @Override
        public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory, double mouseX, double mouseY) {
            Object b = bookmarking;
            return b == null ? Optional.empty() : clickable(factory, b, new Rect2i((int) mouseX, (int) mouseY, 1, 1));
        }
    }

    static void register(IGuiHandlerRegistration registration, List<legacyconnector.v1_12_2.mezz.jei.api.gui.IGlobalGuiHandler> globals,
            List<Map.Entry<Class<?>, legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiScreenHandler<?>>> screens) {
        registration.addGlobalGuiHandler(new Bookmarking());
        for (var g : globals) registration.addGlobalGuiHandler(new Global(g));
        if (screens.isEmpty()) return;
        List<Map.Entry<Class<?>, legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiScreenHandler<?>>> handlers = List.copyOf(screens);
        registration.addGuiScreenHandler(LegacyScreen1122.class,
                screen -> properties(handlers, screen.legacy(), LegacyScreen1122.class).orElse(null));
        boolean containers = false;
        for (var e : handlers) containers |= legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer.class.isAssignableFrom(e.getKey());
        if (containers) {
            // a legacy handler for a container screen replaces JEI's own placement beside it; other containers keep that placement
            registration.addGuiScreenHandler(LegacyContainerScreen1122.class,
                    screen -> properties(handlers, screen.legacy(), LegacyContainerScreen1122.class).orElseGet(() -> containerDefaults(screen)));
        }
    }

    /** The properties a legacy handler gives the screen: empty when none is registered for it, a null value when it hides JEI there. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Optional<IGuiProperties> properties(List<Map.Entry<Class<?>, legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiScreenHandler<?>>> handlers,
            legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen legacy, Class<? extends Screen> host) {
        if (legacy == null) return Optional.empty();
        for (var e : handlers) {
            if (!e.getKey().isInstance(legacy)) continue;
            var handler = (legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiScreenHandler) e.getValue();
            try {
                var p = (legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiProperties) handler.apply(legacy);
                if (p == null) return Optional.ofNullable(null);
                return Optional.of(new Properties(host, p.getGuiLeft(), p.getGuiTop(), p.getGuiXSize(), p.getGuiYSize(), p.getScreenWidth(), p.getScreenHeight()));
            } catch (RuntimeException | LinkageError ex) {
                if (FAILED.add(handler.getClass())) LOG.warn("1.12.2 JEI screen handler {} failed: {}", handler.getClass().getName(), ex.toString());
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private static IGuiProperties containerDefaults(LegacyContainerScreen1122 screen) {
        return new Properties(LegacyContainerScreen1122.class, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize(),
                screen.width, screen.height);
    }

    private record Properties(Class<? extends Screen> screenClass, int guiLeft, int guiTop, int guiXSize, int guiYSize, int screenWidth,
            int screenHeight) implements IGuiProperties {
        @Override
        public Class<? extends Screen> getScreenClass() {
            return screenClass;
        }

        @Override
        public int getGuiLeft() {
            return guiLeft;
        }

        @Override
        public int getGuiTop() {
            return guiTop;
        }

        @Override
        public int getGuiXSize() {
            return guiXSize;
        }

        @Override
        public int getGuiYSize() {
            return guiYSize;
        }

        @Override
        public int getScreenWidth() {
            return screenWidth;
        }

        @Override
        public int getScreenHeight() {
            return screenHeight;
        }
    }

    /** A legacy global handler as the modern one. */
    private record Global(legacyconnector.v1_12_2.mezz.jei.api.gui.IGlobalGuiHandler legacy) implements mezz.jei.api.gui.handlers.IGlobalGuiHandler {
        @Override
        public Collection<Rect2i> getGuiExtraAreas() {
            List<Rect2i> out = new ArrayList<>();
            try {
                var areas = legacy.getGuiExtraAreas();
                if (areas != null) for (var r : areas) if (r != null) out.add(new Rect2i(r.x, r.y, r.width, r.height));
            } catch (RuntimeException | LinkageError e) {
                if (FAILED.add(legacy.getClass())) LOG.warn("1.12.2 JEI global GUI handler {} failed: {}", legacy.getClass().getName(), e.toString());
            }
            return out;
        }

        @Override
        public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory, double mouseX, double mouseY) {
            try {
                Object o = legacy.getIngredientUnderMouse((int) mouseX, (int) mouseY);
                return o == null ? Optional.empty() : clickable(factory, o, new Rect2i((int) mouseX, (int) mouseY, 1, 1));
            } catch (RuntimeException | LinkageError e) {
                if (FAILED.add(legacy.getClass())) LOG.warn("1.12.2 JEI global GUI handler {} failed: {}", legacy.getClass().getName(), e.toString());
                return Optional.empty();
            }
        }
    }
}
