package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The key a mod reads for a name built in code is the lang key the code took the text from; only a name of several parts gets one of its own. */
class CodeNamesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (BuiltInRegistries.ITEM instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static final class NamedItem extends Item implements CodeNames.Named {
        private final java.util.function.Supplier<String> name;

        NamedItem(String path, java.util.function.Supplier<String> name) {
            super(new Properties());
            this.name = name;
            Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("codenames", path), this);
        }

        @Override
        public Component mcc$codeName(ItemStack stack) {
            String s = name.get();
            return s == null ? null : Component.literal(s);
        }
    }

    private static String key(NamedItem item) {
        return CodeNames.itemKey(item, new ItemStack(item), "tile.shared.name");
    }

    @Test
    void theLangKeyTheNameCameFrom() {
        var item = new NamedItem("controller", () -> {
            CodeNames.translated("mod.other", "Other");
            return CodeNames.translated("mod.controller", "Structure Controller");
        });
        assertEquals("mod.controller", key(item));
    }

    @Test
    void aNameOfSeveralPartsLeadsToItself() {
        var item = new NamedItem("red_lamp.big", () -> CodeNames.translated("mod.red", "Red") + " " + CodeNames.translated("mod.lamp", "Lamp"));
        assertEquals("item.codenames.red_lamp.big", key(item));
        assertEquals("Red Lamp", CodeNames.text("item.codenames.red_lamp.big"));
        assertEquals("item.codenames.dir.lamp", key(new NamedItem("dir/lamp", () -> "A Lamp")));
        assertEquals("A Lamp", CodeNames.text("item.codenames.dir.lamp"));
    }

    @Test
    void noNameIsReadFromTheRawKey() {
        assertEquals("item.codenames.none", key(new NamedItem("none", () -> null)));
        assertEquals("Shared", CodeNames.text("item.codenames.none"));
        assertEquals("item.codenames.raw", key(new NamedItem("raw", () -> "tile.nothing.name")));
        assertEquals("item.codenames.broken", key(new NamedItem("broken", () -> { throw new IllegalStateException(); })));
        assertEquals("Crystal Rainbow", CodeNames.words("tile.crystal.rainbow.name"));
        assertEquals("Liquid Ender", CodeNames.words("tile.LiquidEnder.name"));
        assertEquals("Crystal Tile Non-Cube", CodeNames.words("tile.CrystalTileNon-Cube.name"));
    }

    @Test
    void whatIsNoItemOfAModHasNoText() {
        assertNull(CodeNames.text("item.codenames.unknown"));
        assertNull(CodeNames.text("item.minecraft.stick"));
        assertEquals("x", CodeNames.translated("k", "x")); // outside a name nothing is kept
    }
}
