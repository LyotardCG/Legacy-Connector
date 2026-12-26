package org.kylebeep.legacyconnector.compat.jei;

import com.google.common.collect.ImmutableList;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import legacyconnector.v1_12_2.mezz.jei.input.ClickedIngredient;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.components.EditBox;
import org.kylebeep.legacyconnector.v1_12_2.bridge.FluidBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * What JEI 4's (1.12.2) own classes tell mods about the ingredient list, asked of the modern JEI: through its API where that answers, else
 * from its classes by name (its search field, its switches, its restart). A modern JEI without one of those loses only that answer.
 */
public final class Jei1122Overlay {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/JEI1122");
    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** How far around the mouse an ingredient's place is looked for: larger than any slot of the list. */
    private static final int REACH = 64;

    private Jei1122Overlay() {}

    private static IJeiRuntime runtime() {
        return Jei1122Bridge.Helpers.runtime;
    }

    private static void failed(String what, Throwable e) {
        if (FAILED.add(what)) LOG.warn("The modern JEI does not answer {}: {}", what, e.toString());
    }

    // ------------------------------------------------------------------ ingredients

    /** The legacy form of an ingredient legacy mods know, or null. */
    static Object legacy(Object modern) {
        Object stack = Jei1122Screens.legacyOf(modern);
        if (stack != null || modern == null) return stack;
        for (var bridged : ModIngredientTypes.all()) if (bridged.cls().isInstance(modern)) return modern;
        return null;
    }

    /** What the function finds first among the ingredient types legacy mods know, as they know it. */
    static Object firstOf(Function<IIngredientType<?>, Object> find) {
        Object found = legacy(find.apply(VanillaTypes.ITEM_STACK));
        if (found == null) found = legacy(find.apply(NeoForgeTypes.FLUID_STACK));
        for (var bridged : ModIngredientTypes.all()) if (found == null) found = legacy(find.apply(bridged.type()));
        return found;
    }

    private static ImmutableList<Object> all(Function<IIngredientType<?>, List<?>> list) {
        var out = ImmutableList.builder();
        List<IIngredientType<?>> types = new java.util.ArrayList<>(List.of(VanillaTypes.ITEM_STACK, NeoForgeTypes.FLUID_STACK));
        for (var bridged : ModIngredientTypes.all()) types.add(bridged.type());
        for (var type : types) {
            for (Object modern : list.apply(type)) {
                Object legacy = legacy(modern);
                if (legacy != null) out.add(legacy);
            }
        }
        return out.build();
    }

    /** What the search leaves in the list, on all pages. */
    public static ImmutableList<Object> filtered() {
        var rt = runtime();
        return rt == null ? ImmutableList.of() : all(type -> rt.getIngredientFilter().getFilteredIngredients(type));
    }

    /** What the shown page holds. */
    public static ImmutableList<Object> visible() {
        var rt = runtime();
        return rt == null ? ImmutableList.of() : all(type -> rt.getIngredientListOverlay().getVisibleIngredients(type));
    }

    /** Whether the player's list may show the ingredient (no mod and not the player hid it). */
    @SuppressWarnings("unchecked")
    static <V> boolean shown(V ingredient) {
        var rt = runtime();
        if (rt == null || ingredient == null) return true;
        try {
            var visibility = rt.getJeiHelpers().getIngredientVisibility();
            if (ingredient instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemStack s) return visibility.isIngredientVisible(VanillaTypes.ITEM_STACK, Stacks1122.toModern(s));
            if (ingredient instanceof legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack f) return visibility.isIngredientVisible(NeoForgeTypes.FLUID_STACK, FluidBridge1122.toModern(f));
            for (var bridged : ModIngredientTypes.all()) {
                if (bridged.cls().isInstance(ingredient)) return visibility.isIngredientVisible(((ModIngredientTypes.Bridged<V>) bridged).type(), ingredient);
            }
        } catch (RuntimeException e) {
            LOG.debug("JEI does not say whether {} is visible: {}", ingredient, e.toString());
        }
        return true;
    }

    // ------------------------------------------------------------------ the list and the bookmarks

    public static boolean listDisplayed() {
        var rt = runtime();
        return rt != null && rt.getIngredientListOverlay().isListDisplayed();
    }

    public static Object listUnderMouse() {
        var rt = runtime();
        return rt == null ? null : rt.getIngredientListOverlay().getIngredientUnderMouse().map(t -> legacy(t.getIngredient())).orElse(null);
    }

    /** The list's ingredient at a position; cheat mode may take it. */
    public static ClickedIngredient<?> listUnderMouse(int mouseX, int mouseY) {
        var rt = runtime();
        var clicked = rt == null ? null : at(rt.getIngredientListOverlay(), mouseX, mouseY, rt.getIngredientListOverlay().getIngredientUnderMouse().orElse(null));
        if (clicked != null) clicked.setAllowsCheating();
        return clicked;
    }

    static ClickedIngredient<?> bookmarkUnderMouse(int mouseX, int mouseY) {
        var rt = runtime();
        return rt == null ? null : at(rt.getBookmarkOverlay(), mouseX, mouseY, rt.getBookmarkOverlay().getIngredientUnderMouse().orElse(null));
    }

    /** The API only tells the ingredient under the real mouse, without its place; JEI's own class takes a position. */
    private static ClickedIngredient<?> at(Object overlay, int mouseX, int mouseY, ITypedIngredient<?> underMouse) {
        try {
            var found = (Stream<?>) overlay.getClass().getMethod("getIngredientUnderMouse", double.class, double.class).invoke(overlay, (double) mouseX, (double) mouseY);
            Object clickable = found.findFirst().orElse(null);
            if (clickable == null) return null;
            Class<?> type = Class.forName("mezz.jei.gui.input.IClickableIngredientInternal", false, overlay.getClass().getClassLoader());
            var typed = (ITypedIngredient<?>) type.getMethod("getTypedIngredient").invoke(clickable);
            Method over = type.getMethod("isMouseOver", double.class, double.class);
            Object legacy = legacy(typed.getIngredient());
            return legacy == null ? null : ClickedIngredient.create(legacy, area((x, y) -> (boolean) over.invoke(clickable, (double) x, (double) y), mouseX, mouseY));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed("what is at a position of its lists", e);
            Object legacy = underMouse == null ? null : legacy(underMouse.getIngredient());
            return legacy == null ? null : ClickedIngredient.create(legacy, null);
        }
    }

    @FunctionalInterface
    interface Hit {
        boolean test(int x, int y) throws ReflectiveOperationException;
    }

    /** The rectangle around a position of which only "is it inside" can be asked, or null when the position is outside. */
    static Rectangle area(Hit hit, int x, int y) throws ReflectiveOperationException {
        if (!hit.test(x, y)) return null;
        int left = x, right = x + 1, top = y, bottom = y + 1;
        while (x - left < REACH && hit.test(left - 1, y)) left--;
        while (right - x < REACH && hit.test(right, y)) right++;
        while (y - top < REACH && hit.test(x, top - 1)) top--;
        while (bottom - y < REACH && hit.test(x, bottom)) bottom++;
        return new Rectangle(left, top, right - left, bottom - top);
    }

    /** The drag of an ingredient onto a screen's slots, for the mods that ask about it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDrag<?> drag(legacyconnector.v1_12_2.mezz.jei.api.gui.IGhostIngredientHandler<?> handler, List<?> targets, Object ingredient) {
        var rt = runtime();
        legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer renderer = Jei1122Bridge.Helpers.INGREDIENTS.getIngredientRenderer(ingredient);
        Rectangle origin = null;
        var window = net.minecraft.client.Minecraft.getInstance();
        if (rt != null && window != null) {
            int x = (int) (window.mouseHandler.xpos() * window.getWindow().getGuiScaledWidth() / window.getWindow().getScreenWidth());
            int y = (int) (window.mouseHandler.ypos() * window.getWindow().getGuiScaledHeight() / window.getWindow().getScreenHeight());
            var clicked = listUnderMouse(x, y);
            if (clicked != null) origin = clicked.getArea();
        }
        return new legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDrag(handler, targets, renderer, ingredient, origin);
    }

    // ------------------------------------------------------------------ search

    /** The text while no JEI runs. */
    private static String waitingText = "";
    private static Object fieldOwner;
    private static Field field;

    public static String filterText() {
        var rt = runtime();
        return rt == null ? waitingText : rt.getIngredientFilter().getFilterText();
    }

    public static void filterText(String text) {
        var rt = runtime();
        if (rt == null) waitingText = text;
        else rt.getIngredientFilter().setFilterText(text);
    }

    /** The JEI that ran has ended (a world was left): its list goes with it. */
    static void ended() {
        fieldOwner = null;
        field = null;
    }

    /** The modern list's search field, or null when it is not found. */
    public static EditBox searchField() {
        var rt = runtime();
        if (rt == null) return null;
        Object overlay = rt.getIngredientListOverlay();
        try {
            if (fieldOwner != overlay) {
                Field found = null;
                for (Field f : overlay.getClass().getDeclaredFields()) if (EditBox.class.isAssignableFrom(f.getType())) found = f;
                if (found != null) found.setAccessible(true);
                else failed("where its search field is", new NoSuchFieldException(overlay.getClass().getName()));
                field = found;
                fieldOwner = overlay;
            }
            return field == null ? null : (EditBox) field.get(overlay);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed("where its search field is", e);
            return null;
        }
    }

    // ------------------------------------------------------------------ switches

    private static Object internal(String getter) throws ReflectiveOperationException {
        return Class.forName("mezz.jei.common.Internal").getMethod(getter).invoke(null);
    }

    private static Method switchMethod(String name) throws ReflectiveOperationException {
        return Class.forName("mezz.jei.common.config.IClientToggleState").getMethod(name);
    }

    public static boolean toggle(String getter, boolean otherwise) {
        if (runtime() == null) return otherwise;
        try {
            return (boolean) switchMethod(getter).invoke(internal("getClientToggleState"));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed(getter, e);
            return otherwise;
        }
    }

    public static void switchToggle(String method) {
        if (runtime() == null) return;
        try {
            switchMethod(method).invoke(internal("getClientToggleState"));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed(method, e);
        }
    }

    /** A mod id as tooltips show the mod's name, or null when they show none. Before JEI runs: blue and italic, the default of JEI 4 and of the modern JEI. */
    public static String formattedModName(String modId) {
        String standard = "\u00a79\u00a7o" + modId;
        var rt = runtime();
        if (rt == null) return standard;
        var names = rt.getJeiHelpers().getModIdHelper();
        if (!names.isDisplayingModNameEnabled()) return null;
        String name = names.getFormattedModNameForModId(modId);
        return name != null && name.contains(modId) ? name : standard;
    }

    /** Starts the modern JEI again, which asks every plugin again. A JEI that has not started yet will do that anyway. */
    public static void restart() {
        if (runtime() == null) return;
        try {
            Class.forName("mezz.jei.common.Internal").getMethod("restartJei").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed("a restart (the ingredients a mod changed show after the next world join)", e);
        }
    }
}
