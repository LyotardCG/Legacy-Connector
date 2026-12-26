package legacyconnector.v1_7_10.codechicken.lib.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** CodeChickenLib's config as mods were linked against it: a method with another return type is a missing one (CodeChickenCore's coremod plugin failed). */
class ConfigTagTest {
    @TempDir
    Path dir;

    @Test
    void methodsReturnWhatTheLibraryReturned() throws Exception {
        assertEquals(boolean.class, ConfigTag.class.getMethod("removeTag", String.class).getReturnType());
        for (var setter : new Object[][] {{"setValue", String.class}, {"setDefaultValue", String.class}, {"setIntValue", int.class},
                {"setHexValue", int.class}, {"setBooleanValue", boolean.class}}) {
            assertEquals(void.class, ConfigTag.class.getMethod((String) setter[0], (Class<?>) setter[1]).getReturnType(), (String) setter[0]);
        }
        assertEquals(ConfigTagParent.class, ConfigFile.class.getMethod("setNewLineMode", int.class).getReturnType());
        assertEquals(ConfigTag.class, ConfigTag.class.getMethod("setNewLine", boolean.class).getReturnType());
    }

    @Test
    void codeChickenCoresTweaks() throws Exception {
        Path file = dir.resolve("CodeChickenCore.cfg");
        Files.writeString(file, "tweaks {\n    persistantLava=true\n    finiteWater=true\n}\n");
        ConfigTag tweaks = new ConfigFile(file.toFile()).setComment("CodeChickenCore").getTag("tweaks").setComment("Various tweaks").useBraces();
        assertTrue(tweaks.removeTag("persistantLava"));
        assertFalse(tweaks.removeTag("persistantLava"));
        assertTrue(tweaks.getTag("finiteWater").getBooleanValue(false), "the player's own setting");
        assertFalse(tweaks.getTag("softLeafReplace").setComment("Leaves").getBooleanValue(false));

        ConfigFile again = new ConfigFile(file.toFile());
        assertFalse(again.containsTag("tweaks.persistantLava"));
        assertTrue(again.getTag("tweaks.finiteWater").getBooleanValue());
        assertTrue(again.containsTag("tweaks.softLeafReplace"), "a default is written for the player to find");
    }

    @Test
    void readingWritesNothing() throws Exception {
        Path file = dir.resolve("a.cfg");
        String text = "a=1\nb\n{\n\tc=0x1F\n}\n";
        Files.writeString(file, text);
        ConfigFile config = new ConfigFile(file.toFile());
        assertEquals(1, config.getTag("a").getIntValue(5));
        assertEquals(0x1F, config.getTag("b.c").getHexValue(5));
        assertEquals(text, Files.readString(file));
    }

    /** The text is what CodeChickenLib 1.7.10-1.1.3.140 itself writes for these calls. */
    @Test
    void writesTheLibrarysFormat() throws Exception {
        Path file = dir.resolve("b.cfg");
        ConfigFile config = new ConfigFile(file.toFile()).setComment("Head\nsecond");
        ConfigTag tweaks = config.getTag("tweaks").setComment("Various\ntweaks").useBraces();
        tweaks.getTag("b").setComment("bee").getBooleanValue(true);
        tweaks.getTag("h").getHexValue(-1);
        config.getTag("zeta").setValue(" spaced ");
        config.getTag("alpha.beta").getValue("v");
        config.getTag("alpha").setIntValue(9);
        assertEquals("""
                #Head
                #second

                alpha=9
                alpha.beta=v

                zeta= spaced\s

                #Various
                #tweaks
                tweaks
                {
                \t#bee
                \tb=true
                \th=0xffffffff
                }
                """, Files.readString(file).replace("\r\n", "\n"));
        assertTrue(new ConfigFile(file.toFile()).getTag("tweaks.b").getBooleanValue(false));
    }

    @Test
    void answersAsTheLibrary() throws Exception {
        Path file = dir.resolve("c.cfg");
        Files.writeString(file, "q=yes\nr=No\ns=maybe\nn=x1\n");
        ConfigFile config = new ConfigFile(file.toFile());
        assertTrue(config.getTag("q").getBooleanValue());
        assertFalse(config.getTag("r").getBooleanValue(true));
        assertThrows(NumberFormatException.class, () -> config.getTag("s").getBooleanValue());
        assertEquals(4, config.getTag("n").getIntValue(4), "no number: the default");
        assertEquals("4", config.getTag("n").getValue());
        ConfigTag ids = config.getTag("ids").setBaseID(100);
        assertEquals(100, ids.getId("one"));
        assertEquals(101, ids.getId("two"));
        assertEquals(2, new DefaultingConfigFile(dir.resolve("none.cfg").toFile()).getTag("a").getIntValue(2));
        assertFalse(Files.exists(dir.resolve("none.cfg")));
    }
}
