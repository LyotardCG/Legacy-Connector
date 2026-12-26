package legacyconnector.v1_6_4.codechicken.lib.asm;

import legacyconnector.v1_7_10.codechicken.lib.asm.ObfMapping;
import org.objectweb.asm.tree.MethodNode;

/** An edit of one method for {@code ASMHelper.alterMethods} (up to 1.6.4; {@code ModularASMTransformer} took its place). */
public abstract class ASMHelper$MethodAltercator {
    public final ObfMapping method;

    public ASMHelper$MethodAltercator(ObfMapping method) {
        this.method = method;
    }

    public abstract void alter(MethodNode mv);
}
