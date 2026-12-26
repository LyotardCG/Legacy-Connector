package legacyconnector.v1_7_10.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Editing with a selection, as 1.7.10's text box did it. */
class GuiTextFieldTest {
    private static GuiTextField field(String text) {
        GuiTextField field = new GuiTextField(null, 0, 0, 100, 20);
        field.setText(text);
        field.setFocused(true);
        return field;
    }

    @Test
    void typingReplacesTheSelection() {
        GuiTextField field = field("iron ore");
        field.setCursorPosition(0);
        field.setSelectionPos(4);
        assertEquals("iron", field.getSelectedText());
        assertTrue(field.textboxKeyTyped('g', 34));
        assertEquals("g ore", field.getText());
        assertEquals(1, field.getCursorPosition());
        assertEquals("", field.getSelectedText());
    }

    @Test
    void selectAllThenBackspaceEmptiesTheField() {
        GuiTextField field = field("iron ore");
        field.textboxKeyTyped((char) 1, 30);
        assertEquals("iron ore", field.getSelectedText());
        field.textboxKeyTyped('\b', 14);
        assertEquals("", field.getText());
        assertEquals(0, field.getCursorPosition());
    }

    @Test
    void insertedTextStopsAtTheMaximumLength() {
        GuiTextField field = field("abc");
        field.setMaxStringLength(5);
        field.setCursorPosition(1);
        field.writeText("XYZ");
        assertEquals("aXYbc", field.getText());
        assertEquals(3, field.getCursorPosition());
    }

    @Test
    void aShorterMaximumCutsTextAndSelection() {
        GuiTextField field = field("abcdef");
        field.setSelectionPos(0);
        field.setMaxStringLength(2);
        assertEquals("ab", field.getText());
        assertEquals("ab", field.getSelectedText());
    }

    @Test
    void deletingAWordStopsAtTheSpace() {
        GuiTextField field = field("iron ore");
        field.deleteWords(-1);
        assertEquals("iron ", field.getText());
    }
}
