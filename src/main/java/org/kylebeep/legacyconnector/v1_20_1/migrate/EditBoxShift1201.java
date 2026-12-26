package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.client.gui.components.EditBox;

/**
 * {@code EditBox.shiftPressed} (1.14-1.20.1): {@code keyPressed} set it to whether shift was down whenever the box could take input, mods could set it
 * (accessors, subclasses), and {@code moveCursor}, {@code moveCursorTo}, {@code moveCursorToStart} and {@code moveCursorToEnd} read it: with it set the
 * selection kept its other end, otherwise it collapsed onto the cursor. 1.20.2 removed the field and gave those four methods a {@code boolean} parameter.
 * The value is kept per box here, set by {@code EditBoxShiftPressed1201Mixin} as the old {@code keyPressed} did and by translated mods' writes; translated
 * calls of the old one-argument methods pass it ({@code Round11ClientCompat}, {@code Round12ClientCompat}, {@code MiddleClientCompat}). The game's own
 * calls pass their own flags, as in 1.21.1.
 */
public final class EditBoxShift1201 {
    private EditBoxShift1201() {}

    private static final Map<EditBox, Boolean> SHIFT = new MapMaker().weakKeys().makeMap();

    /** {@code box.shiftPressed}. */
    public static boolean shiftPressed(EditBox box) {
        return box != null && SHIFT.containsKey(box);
    }

    /** {@code box.shiftPressed = value}. */
    public static void setShiftPressed(EditBox box, boolean value) {
        if (box == null) return;
        if (value) SHIFT.put(box, Boolean.TRUE);
        else SHIFT.remove(box);
    }

    /** A mod's text box with its own {@code moveCursorTo(pos)}. */
    public interface CursorTo {
        void moveCursorTo(int pos);
    }

    /**
     * 1.21.1's {@code moveCursorTo(pos, select)} of such a box (every move of the cursor ends there, as it did in {@code moveCursorTo(pos)}): the mod's method
     * runs, and its {@code super.moveCursorTo(pos)} finds {@code select} as the box's {@code shiftPressed}.
     */
    public static void moveCursorTo(Object self, int pos, boolean select) {
        EditBox box = (EditBox) self;
        boolean before = shiftPressed(box);
        setShiftPressed(box, select);
        try {
            ((CursorTo) self).moveCursorTo(pos);
        } finally {
            setShiftPressed(box, before);
        }
    }
}
