package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/** One mod's failing capability handler must not hide another's lost item data in the log. */
class CapsWarnings1201Test {
    private static RuntimeException thrownAt(String cls, String message) {
        RuntimeException e = new IllegalStateException(message);
        e.setStackTrace(new StackTraceElement[] {new StackTraceElement(cls, "deserializeNBT", "X.java", 7)});
        return e;
    }

    @Test
    void failuresOfTheirOwnAreToldApart() {
        String attach = CapsSave1201.key("attach", "net.minecraft.world.item.ItemStack", thrownAt("a.Mod", "1"));
        assertEquals(attach, CapsSave1201.key("attach", "net.minecraft.world.item.ItemStack", thrownAt("a.Mod", "2")), "the same failure again");
        assertNotEquals(attach, CapsSave1201.key("load", "net.minecraft.world.item.ItemStack", thrownAt("a.Mod", "1")));
        assertNotEquals(attach, CapsSave1201.key("attach", "net.minecraft.world.item.ItemStack", thrownAt("b.Mod", "1")));
        assertNotEquals(CapsSave1201.key("load", "b:backpack", thrownAt("b.Mod", "1")), CapsSave1201.key("load", "b:pouch", thrownAt("b.Mod", "1")));
    }
}
