package legacyconnector.v1_12_2.mezz.jei.gui.ghost;

import java.awt.Rectangle;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IGhostIngredientHandler;

/** JEI 4's (1.12.2) ingredient held by the mouse on its way from the list to a slot of a screen. The modern JEI drags and draws it; this is what mods ask about it. */
public class GhostIngredientDrag<T> {
    private final IGhostIngredientHandler<?> handler;
    private final List<IGhostIngredientHandler.Target<T>> targets;
    private final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> ingredientRenderer;
    private final T ingredient;
    private final Rectangle origin;

    public GhostIngredientDrag(IGhostIngredientHandler<?> handler, List<IGhostIngredientHandler.Target<T>> targets,
            legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> ingredientRenderer, T ingredient, Rectangle origin) {
        this.handler = handler;
        this.targets = targets;
        this.ingredientRenderer = ingredientRenderer;
        this.ingredient = ingredient;
        this.origin = origin;
    }

    /** Gives the ingredient to the target at the position; the drag is over either way. */
    public boolean onClick(int mouseX, int mouseY) {
        for (var target : targets) {
            if (target.getArea().contains(mouseX, mouseY)) {
                target.accept(ingredient);
                handler.onComplete();
                return true;
            }
        }
        handler.onComplete();
        return false;
    }

    public void stop() {
        handler.onComplete();
    }

    public legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<T> getIngredientRenderer() {
        return ingredientRenderer;
    }

    public T getIngredient() {
        return ingredient;
    }

    /** Where in the list it was taken from; null when that is not known. */
    public Rectangle getOrigin() {
        return origin;
    }
}
