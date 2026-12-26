package legacyconnector.v1_12_2.net.minecraftforge.fml.common.asm.transformers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.Multimap;
import com.google.common.io.CharSource;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A coremod's access transformer: it takes a rules file and more rules as text, answers reflective readers and leaves the classes alone. */
class AccessTransformer1122Test {
    private static final class OfCoremod extends AccessTransformer {
        OfCoremod() throws IOException {
            super("some_at.cfg");
            processATFile(CharSource.wrap("# a comment\npublic net.minecraft.item.Item field_77778_a # name\n\n"));
        }
    }

    @Test
    void keepsTheRulesAndTheClasses() throws Exception {
        OfCoremod at = new OfCoremod();
        assertEquals(List.of("some_at.cfg", "public net.minecraft.item.Item field_77778_a"), at.mcc$rules);
        byte[] bytes = {1, 2, 3};
        assertSame(bytes, at.transform("a", "a", bytes));
    }

    @Test
    void reflectiveReadersFindTheRuleMap() throws Exception {
        var field = AccessTransformer.class.getDeclaredField("modifiers");
        field.setAccessible(true);
        assertTrue(((Multimap<?, ?>) field.get(new OfCoremod())).isEmpty());
        Class<?> modifier = Class.forName(AccessTransformer.class.getName() + "$Modifier");
        for (String name : new String[] {"name", "desc", "modifyClassVisibility"}) modifier.getDeclaredField(name);
    }
}
