package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_7_10.net.minecraft.util.ChatAllowedCharacters;
import legacyconnector.v1_7_10.org.lwjgl.input.Keyboard;

/** A text field of NEI's overlay: its text, the focus it shares with the other fields ({@link LayoutManager#setInputFocused}) and its keys. */
public abstract class TextField extends Widget {
    private static final int KEY_ESCAPE = 1, KEY_BACK = 14, KEY_RETURN = 28;
    private static final char PASTE = 22;

    private String text = "";
    public boolean centered;
    public long backdowntime;
    public int backs;
    public String identifier;
    public int cursorCounter;

    public TextField(String ident) {
        this.identifier = ident;
    }

    public int getTextColour() {
        return focused() ? 0xFFE0E0E0 : 0xFF909090;
    }

    public void drawBox() {
        GuiDraw.drawRect(x, y, w, h, 0xFFA0A0A0);
        GuiDraw.drawRect(x + 1, y + 1, w - 2, h - 2, 0xFF000000);
    }

    /** The box and as much of the text's end as fits, with a blinking cursor while the field has the focus. */
    @Override
    public void draw(int mousex, int mousey) {
        drawBox();
        String shown = text();
        while (!shown.isEmpty() && GuiDraw.getStringWidth(shown) > w - 14) shown = shown.substring(1);
        int left = centered ? x + (w - GuiDraw.getStringWidth(shown)) / 2 : x + 4;
        if (focused() && cursorCounter / 6 % 2 == 0) shown += "_";
        GuiDraw.drawString(shown, left, y + (h + 1) / 2 - 3, getTextColour());
    }

    @Override
    public void onGuiClick(int mousex, int mousey) {
        if (!contains(mousex, mousey)) setFocus(false);
    }

    /** A right click empties the field; every click focuses it. */
    @Override
    public boolean handleClick(int mousex, int mousey, int button) {
        if (button == 1) setText("");
        setFocus(true);
        return true;
    }

    /** False without the focus. Backspace, enter and escape (which leave the field), control-V and typed characters; other keys are swallowed. */
    @Override
    public boolean handleKeyPress(int keyID, char keyChar) {
        if (!focused()) return false;
        String now = text();
        if (keyID == KEY_BACK) {
            if (!now.isEmpty()) {
                setText(now.substring(0, now.length() - 1));
                backdowntime = System.currentTimeMillis();
            }
        } else if (keyID == KEY_RETURN || keyID == KEY_ESCAPE) {
            setFocus(false);
            onExit();
        } else if (keyChar == PASTE) {
            String pasted = GuiScreen.getClipboardString();
            // NEI asked isValid for the empty text too when both were empty, and that threw
            if (pasted != null && !pasted.isEmpty() && isValid(now + pasted)) setText(now + pasted);
        } else if (isValid(now + keyChar)) {
            setText(now + keyChar);
        }
        return true;
    }

    public void onExit() {
    }

    public abstract void onTextChange(String oldText);

    /** Whether the text may stand in the field; by default its last character decides. */
    public boolean isValid(String string) {
        return ChatAllowedCharacters.isAllowedCharacter(string.charAt(string.length() - 1));
    }

    /** Repeats a held backspace, faster the longer it is held. */
    @Override
    public void update() {
        cursorCounter++;
        if (backdowntime <= 0L) return;
        String now = text();
        if (!Keyboard.isKeyDown(KEY_BACK) || now.isEmpty()) {
            backdowntime = 0L;
            backs = 0;
        } else if (System.currentTimeMillis() - backdowntime > 200.0F / (1.0F + backs * 0.3F)) {
            setText(now.substring(0, now.length() - 1));
            backdowntime = System.currentTimeMillis();
            backs++;
        }
    }

    public void setText(String s) {
        String old = text();
        text = filterText(s);
        onTextChange(old);
    }

    public String filterText(String s) {
        return s;
    }

    public void setFocus(boolean focus) {
        if (focus) LayoutManager.setInputFocused(this);
        else if (focused()) LayoutManager.setInputFocused(null);
    }

    public boolean focused() {
        return LayoutManager.getInputFocused() == this;
    }

    public String text() {
        return text;
    }

    /** The text last set through this field, for a field whose {@link #text()} asks the recipe viewer. */
    protected final String mcc$ownText() {
        return text;
    }
}
