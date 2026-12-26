package legacyconnector.v1_7_10.codechicken.nei.api;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;

/** The ghost ingredients NEI draws in a GUI's slots: copies of a recipe's stacks, moved to where the GUI has them. Drawn by {@code GhostRecipes}. */
public class DefaultOverlayRenderer implements IRecipeOverlayRenderer {
    public final List<PositionedStack> ingreds;
    public final IStackPositioner positioner;

    /** NEI 1.4.7 / 1.5.2 took an ArrayList. */
    public DefaultOverlayRenderer(java.util.ArrayList<PositionedStack> ingreds, IStackPositioner positioner) {
        this((List<PositionedStack>) ingreds, positioner);
    }

    public DefaultOverlayRenderer(List<PositionedStack> ingreds, IStackPositioner positioner) {
        java.util.ArrayList<PositionedStack> copies = new java.util.ArrayList<>();
        for (PositionedStack stack : ingreds) if (stack != null) copies.add(stack.copy());
        this.positioner = positioner;
        this.ingreds = positioner.positionStacks(copies);
    }
}
