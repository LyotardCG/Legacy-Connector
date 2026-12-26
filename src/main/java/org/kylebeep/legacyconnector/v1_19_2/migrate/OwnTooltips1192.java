package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OwnMethods1201;

/**
 * The tooltip methods of a 1.19.2 {@code Screen} that a mod's screen has as its own (a screen that draws its tooltips later, higher up, or in a look of its
 * own). {@code GuiGraphics} draws tooltips since 1.20, so nothing asks them any more. Every call of one in a mod goes to the screen's own method first
 * ({@code Gui1192}); the {@code ...Body} methods are what stood in {@code Screen} (read in Forge 40.2.10 and 43.3.13), and call each other as those did:
 * <pre>
 * item stack -> lines and image -> laid out tooltip
 * one text -> laid out lines -> laid out tooltip
 * lines and image with a font or a stack -> the one with both -> lines and image
 * component lines (renderComponentTooltip) -> laid out tooltip
 * </pre>
 * A screen without any method of its own takes the short way through {@code GuiGraphics}. Render thread only.
 */
public final class OwnTooltips1192 {
    private OwnTooltips1192() {}

    /** The methods of 1.19.2's {@code Screen}, by their parameters after the pose stack. */
    enum Shape {
        TEXT("renderTooltip", Component.class, int.class, int.class),
        LAID_OUT("renderTooltip", List.class, int.class, int.class),
        LAID_OUT_FONT("renderTooltip", List.class, int.class, int.class, Font.class),
        IMAGE("renderTooltip", List.class, Optional.class, int.class, int.class),
        IMAGE_STACK("renderTooltip", List.class, Optional.class, int.class, int.class, ItemStack.class),
        IMAGE_FONT("renderTooltip", List.class, Optional.class, int.class, int.class, Font.class),
        IMAGE_FONT_STACK("renderTooltip", List.class, Optional.class, int.class, int.class, Font.class, ItemStack.class),
        LINES("renderComponentTooltip", List.class, int.class, int.class),
        LINES_STACK("renderComponentTooltip", List.class, int.class, int.class, ItemStack.class),
        LINES_FONT("renderComponentTooltip", List.class, int.class, int.class, Font.class),
        LINES_FONT_STACK("renderComponentTooltip", List.class, int.class, int.class, Font.class, ItemStack.class),
        INTERNAL("renderTooltipInternal", List.class, int.class, int.class);

        final String method;
        final Class<?>[] parameters;

        Shape(String method, Class<?>... afterThePose) {
            this.method = method;
            this.parameters = new Class<?>[afterThePose.length + 1];
            this.parameters[0] = PoseStack.class;
            System.arraycopy(afterThePose, 0, this.parameters, 1, afterThePose.length);
        }
    }

    private static final ClassValue<Map<Shape, MethodHandle>> OWN = new ClassValue<>() {
        @Override
        protected Map<Shape, MethodHandle> computeValue(Class<?> type) {
            Map<Shape, MethodHandle> own = new EnumMap<>(Shape.class);
            for (Shape s : Shape.values()) {
                var m = OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, s.method, void.class, s.parameters);
                if (m != null) own.put(s, m.handle());
            }
            return own;
        }
    };

    /** Forge's {@code Screen.tooltipFont} and {@code tooltipStack}: set while a method that was handed one calls the next. */
    private static Font tooltipFont;
    private static ItemStack tooltipStack;

    /** Whether a tooltip of an item passes a method of the screen's own on its way (the item tooltip itself is {@code ItemTooltip1165}'s). */
    public static boolean onTheWayOfAnItem(Class<?> screen) {
        Map<Shape, MethodHandle> own = OWN.get(screen);
        return own.containsKey(Shape.IMAGE) || own.containsKey(Shape.INTERNAL);
    }

    /** Calls the screen's own method of that shape; false when it has none. */
    static boolean ask(Screen screen, Shape shape, Object... args) {
        MethodHandle own = OWN.get(screen.getClass()).get(shape);
        if (own == null) return false;
        OwnMethods1201.invoke(own, screen, args);
        return true;
    }

    private static ItemStack stack() {
        return tooltipStack != null ? tooltipStack : ItemStack.EMPTY;
    }

    private static Font font() {
        return tooltipFont != null ? tooltipFont : Minecraft.getInstance().font;
    }

    /** An item's lines and image; the stack is known to the methods called from here, as Forge kept it. */
    static void ofItem(Screen screen, PoseStack ps, ItemStack stack, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        ItemStack outer = tooltipStack;
        tooltipStack = stack;
        try {
            Gui1192.renderTooltip(screen, ps, lines, image, x, y);
        } finally {
            tooltipStack = outer;
        }
    }

    public static void textBody(Screen screen, PoseStack ps, Component text, int x, int y) {
        Gui1192.renderTooltip(screen, ps, new ArrayList<>(List.of(text.getVisualOrderText())), x, y);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void laidOutBody(Screen screen, PoseStack ps, List lines, int x, int y) {
        List<FormattedCharSequence> laidOut = (List<FormattedCharSequence>) lines;
        if (OWN.get(screen.getClass()).containsKey(Shape.INTERNAL)) {
            List<ClientTooltipComponent> parts = new ArrayList<>(laidOut.size());
            for (FormattedCharSequence line : laidOut) parts.add(ClientTooltipComponent.create(line));
            ask(screen, Shape.INTERNAL, ps, parts, x, y);
        } else {
            Gui1192.graphics(ps).renderTooltip(font(), laidOut, x, y);
        }
    }

    @SuppressWarnings("rawtypes")
    public static void laidOutBody(Screen screen, PoseStack ps, List lines, int x, int y, Font font) {
        Font outer = tooltipFont;
        tooltipFont = font;
        try {
            Gui1192.renderTooltip(screen, ps, lines, x, y);
        } finally {
            tooltipFont = outer;
        }
    }

    public static void imageBody(Screen screen, PoseStack ps, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        if (OWN.get(screen.getClass()).containsKey(Shape.INTERNAL)) {
            ask(screen, Shape.INTERNAL, ps, ClientHooks.gatherTooltipComponents(stack(), lines, image, x, screen.width, screen.height, font()), x, y);
        } else {
            Gui1192.graphics(ps).renderTooltip(font(), lines, image, stack(), x, y);
        }
    }

    public static void imageBody(Screen screen, PoseStack ps, List<Component> lines, Optional<TooltipComponent> image, int x, int y, ItemStack stack) {
        Gui1192.renderTooltip(screen, ps, lines, image, x, y, null, stack);
    }

    public static void imageBody(Screen screen, PoseStack ps, List<Component> lines, Optional<TooltipComponent> image, int x, int y, Font font) {
        Gui1192.renderTooltip(screen, ps, lines, image, x, y, font, ItemStack.EMPTY);
    }

    public static void imageBody(Screen screen, PoseStack ps, List<Component> lines, Optional<TooltipComponent> image, int x, int y, Font font,
            ItemStack stack) {
        Font outer = tooltipFont;
        tooltipFont = font;
        try {
            ofItem(screen, ps, stack == null ? ItemStack.EMPTY : stack, lines, image, x, y);
        } finally {
            tooltipFont = outer;
        }
    }

    @SuppressWarnings("rawtypes")
    public static void linesBody(Screen screen, PoseStack ps, List lines, int x, int y) {
        lines(screen, ps, lines, x, y, font(), stack());
    }

    @SuppressWarnings("rawtypes")
    public static void linesBody(Screen screen, PoseStack ps, List lines, int x, int y, ItemStack stack) {
        Gui1192.renderComponentTooltip(screen, ps, lines, x, y, null, stack);
    }

    @SuppressWarnings("rawtypes")
    public static void linesBody(Screen screen, PoseStack ps, List lines, int x, int y, Font font) {
        Gui1192.renderComponentTooltip(screen, ps, lines, x, y, font, ItemStack.EMPTY);
    }

    @SuppressWarnings("rawtypes")
    public static void linesBody(Screen screen, PoseStack ps, List lines, int x, int y, Font font, ItemStack stack) {
        lines(screen, ps, lines, x, y, font == null ? Minecraft.getInstance().font : font, stack == null ? ItemStack.EMPTY : stack);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void lines(Screen screen, PoseStack ps, List lines, int x, int y, Font font, ItemStack stack) {
        List<? extends FormattedText> text = (List<? extends FormattedText>) lines;
        if (OWN.get(screen.getClass()).containsKey(Shape.INTERNAL)) {
            ask(screen, Shape.INTERNAL, ps, ClientHooks.gatherTooltipComponents(stack, text, x, screen.width, screen.height, font), x, y);
        } else {
            Gui1192.graphics(ps).renderComponentTooltip(font, text, x, y, stack);
        }
    }
}
