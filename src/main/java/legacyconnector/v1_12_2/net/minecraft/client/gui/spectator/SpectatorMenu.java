package legacyconnector.v1_12_2.net.minecraft.client.gui.spectator;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import org.kylebeep.legacyconnector.v1_12_2.client.Fields1122;

/**
 * 1.12.2 spectator hotbar menu (teleport to a player or team): a view of the menu the modern spectator GUI has open. One made without a menu has
 * empty slots, and closing it closes the modern one.
 */
public class SpectatorMenu {
    public static final ISpectatorMenuObject EMPTY_SLOT = new ISpectatorMenuObject() {
        @Override
        public void selectItem(SpectatorMenu menu) {
        }

        @Override
        public ITextComponent getSpectatorName() {
            return new TextComponentString("");
        }

        @Override
        public void renderIcon(float brightness, int alpha) {
        }

        @Override
        public boolean isEnabled() {
            return false;
        }
    };

    private final net.minecraft.client.gui.spectator.SpectatorMenu mcc$modern;
    private boolean closed;

    public SpectatorMenu() {
        this(null);
    }

    public SpectatorMenu(net.minecraft.client.gui.spectator.SpectatorMenu modern) {
        this.mcc$modern = modern;
    }

    public ISpectatorMenuObject getItem(int slot) {
        return mcc$modern == null ? EMPTY_SLOT : mcc$of(mcc$modern.getItem(slot));
    }

    /** The nine slots. */
    public List<ISpectatorMenuObject> getItems() {
        List<ISpectatorMenuObject> out = new ArrayList<>();
        for (int slot = 0; slot <= 8; slot++) out.add(getItem(slot));
        return out;
    }

    public ISpectatorMenuObject getSelectedItem() {
        return getItem(getSelectedSlot());
    }

    public ISpectatorMenuView getSelectedCategory() {
        var category = mcc$modern == null ? null : mcc$modern.getSelectedCategory();
        return new ISpectatorMenuView() {
            @Override
            public List<ISpectatorMenuObject> getItems() {
                List<ISpectatorMenuObject> out = new ArrayList<>();
                if (category != null) for (var item : category.getItems()) out.add(mcc$of(item));
                return out;
            }

            @Override
            public ITextComponent getPrompt() {
                return category == null ? new TextComponentString("") : Fields1122.legacy(category.getPrompt());
            }
        };
    }

    /** Chooses a slot; choosing the chosen one again does what it stands for. */
    public void selectSlot(int slot) {
        if (mcc$modern != null) mcc$modern.selectSlot(slot);
    }

    /** The chosen slot, -1 for none. */
    public int getSelectedSlot() {
        return mcc$modern == null ? -1 : mcc$modern.getSelectedSlot();
    }

    public void exit() {
        if (closed) return;
        closed = true;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.gui != null) mc.gui.getSpectatorGui().onSpectatorMenuClosed(null);
    }

    private static ISpectatorMenuObject mcc$of(net.minecraft.client.gui.spectator.SpectatorMenuItem item) {
        if (item == null || item == net.minecraft.client.gui.spectator.SpectatorMenu.EMPTY_SLOT) return EMPTY_SLOT;
        return new ISpectatorMenuObject() {
            @Override
            public void selectItem(SpectatorMenu menu) {
                if (menu.mcc$modern != null) item.selectItem(menu.mcc$modern);
            }

            @Override
            public ITextComponent getSpectatorName() {
                return Fields1122.legacy(item.getName());
            }

            @Override
            public void renderIcon(float brightness, int alpha) {
                var gui = org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.gui();
                if (gui != null) item.renderIcon(gui, brightness, alpha);
            }

            @Override
            public boolean isEnabled() {
                return item.isEnabled();
            }
        };
    }
}
