package legacyconnector.vb1_7_3.net.minecraft.src.forge;

/** Forge for Beta: what a special piece of armour does with a hit, see {@link ISpecialArmor}. */
public class ArmorProperties {
    /** Half hearts taken off the hit. */
    public int damageRemove;
    /** Whether the game's own armour rule runs on what is left; one piece that says no turns it off for the hit. */
    public boolean allowRegularComputation;

    public ArmorProperties() {
        this(0, false);
    }

    public ArmorProperties(int damageRemove, boolean allowRegularComputation) {
        this.damageRemove = damageRemove;
        this.allowRegularComputation = allowRegularComputation;
    }
}
