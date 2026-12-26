package legacyconnector.v1_12_2.net.minecraftforge.fml.common.asm.transformers.deobf;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.commons.ClassRemapper;

/**
 * FML's class visitor that gives a class its runtime names. Translated classes have them, and {@link FMLDeobfuscatingRemapper} changes
 * nothing, so what goes in comes out. (FML's extended ASM's {@code RemappingClassAdapter}, which ASM has replaced with {@link ClassRemapper};
 * its corrections of static field types and lambda names read the tables that are empty here.)
 */
public class FMLRemappingAdapter extends ClassRemapper {
    public FMLRemappingAdapter(ClassVisitor cv) {
        super(cv, FMLDeobfuscatingRemapper.INSTANCE);
    }
}
