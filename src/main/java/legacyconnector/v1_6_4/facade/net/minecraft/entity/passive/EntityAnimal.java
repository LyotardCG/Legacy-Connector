package legacyconnector.v1_6_4.facade.net.minecraft.entity.passive;

/** Facade of the 1.7.10 shim's {@code EntityAnimal} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class EntityAnimal {
    private EntityAnimal() {}

    /** 1.6.4's way into love mode; 1.7.10 also names the player who fed the animal ({@code func_146082_f}). */
    public static void func_110196_bT(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityAnimal self) {
        self.func_146082_f(null);
    }
}
