package legacyconnector.v1_6_4.facade.codechicken.lib.asm;

import org.objectweb.asm.tree.InsnList;

/** Facade of the 1.7.10 shim's {@code ASMBlock} (up to 1.6.4 {@code ASMReader$ASMBlock}) for 1.6.4 mods. See {@code Hierarchy.facadeOf}. */
public final class ASMBlock {
    private ASMBlock() {}

    /** The instructions themselves, not a copy: inserting them into a method empties the block, as it did. */
    public static InsnList mcc$get$insns(legacyconnector.v1_7_10.codechicken.lib.asm.ASMBlock self) {
        return self.list.list;
    }
}
