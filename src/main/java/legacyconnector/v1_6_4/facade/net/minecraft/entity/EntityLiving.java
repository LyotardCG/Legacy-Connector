package legacyconnector.v1_6_4.facade.net.minecraft.entity;

/** Facade of the 1.7.10 shim's {@code EntityLiving} for 1.0 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class EntityLiving {
    private EntityLiving() {}

    /** 1.0 and 1.1: who the entity looks at while it stands around (the loader names both by their {@code mcc125$<Feather name>}). */
    public static legacyconnector.v1_7_10.net.minecraft.entity.Entity mcc125$getLookTarget(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving self) {
        return self.mcc$lookTarget();
    }

    public static boolean mcc125$hasLookTarget(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving self) {
        return self.mcc$lookTarget() != null;
    }
}
