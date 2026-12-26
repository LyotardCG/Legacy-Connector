package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Forge 31's {@code GuiScreenEvent.ActionPerformedEvent}: still listened to by mods, but Forge itself posted it no more since 1.13; neither does the layer. */
public class LegacyActionPerformed1152 extends Event {
    private final Screen screen;
    private Button button;
    private List<Button> buttons;

    public LegacyActionPerformed1152(Screen screen, Button button, List<Button> buttons) {
        this.screen = screen;
        this.button = button;
        this.buttons = buttons;
    }

    public Screen getGui() {
        return screen;
    }

    public Button getButton() {
        return button;
    }

    public void setButton(Button button) {
        this.button = button;
    }

    public List<Button> getButtonList() {
        return buttons;
    }

    public void setButtonList(List<Button> buttons) {
        this.buttons = buttons;
    }

    public static class Pre extends LegacyActionPerformed1152 implements ICancellableEvent {
        public Pre(Screen screen, Button button, List<Button> buttons) {
            super(screen, button, buttons);
        }
    }

    public static class Post extends LegacyActionPerformed1152 {
        public Post(Screen screen, Button button, List<Button> buttons) {
            super(screen, button, buttons);
        }
    }
}
