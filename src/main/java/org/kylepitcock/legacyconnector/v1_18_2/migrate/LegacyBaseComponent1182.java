package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.ArrayList;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;

/**
 * Minecraft 1.18.2's {@code BaseComponent}, the base class of its text components (1.19 replaced the component classes with one {@link MutableComponent}
 * holding {@link ComponentContents}). Forward stage B renames the class to this one, so a mod's own component subclass still links; the stand-ins of
 * {@code TextComponent}, {@code TranslatableComponent} and {@code KeybindComponent} extend it and are real 1.21.1 components (same contents, codec and
 * equality as {@code Component.literal}/{@code translatable}/{@code keybind}).
 */
public class LegacyBaseComponent1182 extends MutableComponent {
    /** A component without text of its own (a mod's subclass that only carries siblings and style). */
    public LegacyBaseComponent1182() {
        this(PlainTextContents.EMPTY);
    }

    protected LegacyBaseComponent1182(ComponentContents contents) {
        super(contents, new ArrayList<>(), Style.EMPTY);
    }

    /**
     * 1.18.2's {@code BaseComponent.plainCopy()} answered {@code BaseComponent} (abstract there): a mod's subclass overrides this signature, which
     * keeps overriding 1.21.1's {@code plainCopy()} through the bridge javac makes here.
     */
    @Override
    public LegacyBaseComponent1182 plainCopy() {
        return new LegacyBaseComponent1182(getContents());
    }

    /** 1.18.2's {@code visitSelf(consumer)}: this component's own text, without its siblings (1.21.1: its contents). */
    public <T> java.util.Optional<T> visitSelf(net.minecraft.network.chat.FormattedText.ContentConsumer<T> consumer) {
        return getContents().visit(consumer);
    }

    /** 1.18.2's {@code visitSelf(consumer, style)}. */
    public <T> java.util.Optional<T> visitSelf(net.minecraft.network.chat.FormattedText.StyledContentConsumer<T> consumer, Style style) {
        return getContents().visit(consumer, style);
    }
}
