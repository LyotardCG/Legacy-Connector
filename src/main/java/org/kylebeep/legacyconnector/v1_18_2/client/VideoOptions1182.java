package org.kylebeep.legacyconnector.v1_18_2.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import org.kylebeep.legacyconnector.v1_16_5.client.Option1165;

/**
 * 1.18.2's {@code VideoSettingsScreen.OPTIONS}: the options the screen lists two in a row, in that order (read in 1.18.2's class; 1.21.1 lists the same
 * twenty in the same order and three more). A mod replaces an entry to show another control for the setting (a slider for the GUI scale, whose control is
 * a cycle button in both versions). 1.21.1 makes its list at each opening: an entry a mod replaced takes the place of 1.21.1's option there, the others
 * stay 1.21.1's own.
 */
public final class VideoOptions1182 {
    private VideoOptions1182() {}

    private static final List<Function<Options, OptionInstance<?>>> OWN = List.of(Options::graphicsMode, Options::renderDistance, Options::prioritizeChunkUpdates,
            Options::simulationDistance, Options::ambientOcclusion, Options::framerateLimit, Options::enableVsync, Options::bobView, Options::guiScale,
            Options::attackIndicator, Options::gamma, Options::cloudStatus, Options::fullscreen, Options::particles, Options::mipmapLevels, Options::entityShadows,
            Options::screenEffectScale, Options::entityDistanceScaling, Options::fovEffectScale, Options::showAutosaveIndicator);

    /** An entry without a constant of {@link Option1165}: 1.21.1's control. */
    private static final class Own extends Option1165 {
        private final Function<Options, OptionInstance<?>> option;

        Own(String key, Function<Options, OptionInstance<?>> option) {
            super(key);
            this.option = option;
        }

        @Override
        public AbstractWidget createButton(Options options, int x, int y, int width) {
            return option.apply(options).createButton(options, x, y, width);
        }
    }

    private static final String[] KEYS = {"options.graphics", "options.renderDistance", "options.prioritizeChunkUpdates", "options.simulationDistance", "options.ao",
        "options.framerateLimit", "options.vsync", "options.viewBobbing", "options.guiScale", "options.attackIndicator", "options.gamma", "options.renderClouds",
        "options.fullscreen", "options.particles", "options.mipmapLevels", "options.entityShadows", "options.screenEffectScale", "options.entityDistanceScaling",
        "options.fovEffectScale", "options.autosaveIndicator"};

    private static final Option1165[] FIRST = new Option1165[KEYS.length];
    /** The array mods write to. */
    private static final Option1165[] OPTIONS;

    static {
        for (int i = 0; i < FIRST.length; i++) FIRST[i] = new Own(KEYS[i], OWN.get(i));
        FIRST[4] = Option1165.AMBIENT_OCCLUSION;
        FIRST[5] = Option1165.FRAMERATE_LIMIT;
        FIRST[8] = Option1165.GUI_SCALE;
        FIRST[9] = Option1165.ATTACK_INDICATOR;
        FIRST[12] = Option1165.USE_FULLSCREEN;
        OPTIONS = FIRST.clone();
    }

    public static Option1165[] options() {
        return OPTIONS;
    }

    /** What a mod put in the place of 1.21.1's {@code option}, or null. */
    static Option1165 replacement(Options options, OptionInstance<?> option) {
        for (int i = 0; i < OPTIONS.length; i++) {
            if (OPTIONS[i] != FIRST[i] && OWN.get(i).apply(options) == option) return OPTIONS[i];
        }
        return null;
    }

    /** The screen's {@code list.addSmall(options)}: a row with a replaced entry is made of its two controls, every other row is {@code own}'s. */
    public static void addSmall(Options options, OptionInstance<?>[] all, Consumer<OptionInstance<?>[]> own, java.util.function.BiConsumer<AbstractWidget, AbstractWidget> row) {
        boolean replaced = false;
        for (OptionInstance<?> o : all) replaced |= replacement(options, o) != null;
        if (!replaced) {
            own.accept(all);
            return;
        }
        for (int i = 0; i < all.length; i += 2) {
            OptionInstance<?> left = all[i], right = i + 1 < all.length ? all[i + 1] : null;
            Option1165 l = replacement(options, left), r = right == null ? null : replacement(options, right);
            if (l == null && r == null) own.accept(right == null ? new OptionInstance<?>[] {left} : new OptionInstance<?>[] {left, right});
            else row.accept(control(options, left, l), right == null ? null : control(options, right, r));
        }
    }

    private static AbstractWidget control(Options options, OptionInstance<?> own, Option1165 replaced) {
        return replaced == null ? own.createButton(options) : replaced.createButton(options, 0, 0, 150);
    }

    /** The GUI scale was written and the window not told yet. */
    private static boolean unapplied;

    /**
     * 1.18.2's {@code options.guiScale = scale}: a field, the screen that changed it resized the display afterwards ({@code VideoSettingsScreen}'s mouse
     * methods, or the mod itself). 1.21.1's option resizes it at once, which would rebuild the screen under a slider that is being dragged.
     */
    public static void writeGuiScale(Options options, int scale) {
        OptionInstance<Integer> option = options.guiScale();
        if (option.get() == scale) return;
        option.value = scale;
        unapplied = true;
    }

    /** Whether the scale was written since the last question and differs from {@code before}. */
    public static boolean guiScaleToApply(Options options, int before) {
        boolean written = unapplied;
        unapplied = false;
        return written && options.guiScale().get() != before;
    }
}
