package legacyconnector.v1_12_2.mezz.jei.recipes;

/** JEI 4's (1.12.2) report of a crafting recipe that cannot say what it is made of; wrappers throw it. */
public class BrokenCraftingRecipeException extends RuntimeException {
    public BrokenCraftingRecipeException(String message, Throwable cause) {
        super(message, cause);
    }
}
