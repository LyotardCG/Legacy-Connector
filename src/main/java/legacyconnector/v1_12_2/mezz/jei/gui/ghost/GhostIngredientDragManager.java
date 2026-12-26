package legacyconnector.v1_12_2.mezz.jei.gui.ghost;

/** JEI 4's (1.12.2) drags out of the ingredient list: the one under way and the ingredient under the mouse that a screen would take. */
public class GhostIngredientDragManager {
    private GhostIngredientDrag<?> ghostIngredientDrag;
    private Object hoveredIngredient;

    /** The modern JEI started a drag onto a legacy screen. */
    public void mcc$start(GhostIngredientDrag<?> drag) {
        ghostIngredientDrag = drag;
        hoveredIngredient = null;
    }

    /** The modern JEI asked a legacy screen what it would do with the ingredient under the mouse; null when nothing would take it. */
    public void mcc$hover(Object ingredient) {
        hoveredIngredient = ingredient;
    }

    /** The modern JEI ended the drag and told the screens' handlers itself. */
    public void mcc$ended() {
        ghostIngredientDrag = null;
        hoveredIngredient = null;
    }

    public GhostIngredientDrag<?> mcc$drag() {
        return ghostIngredientDrag;
    }

    public Object mcc$hovered() {
        return hoveredIngredient;
    }

    public void stopDrag() {
        if (ghostIngredientDrag != null) {
            ghostIngredientDrag.stop();
            ghostIngredientDrag = null;
        }
        hoveredIngredient = null;
    }
}
