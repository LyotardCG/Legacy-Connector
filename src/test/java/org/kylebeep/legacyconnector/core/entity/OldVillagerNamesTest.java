package org.kylebeep.legacyconnector.core.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

/** The name of a villager an old mod only numbers, read from the calls of the mods' usual shapes. */
class OldVillagerNamesTest {
    static final class Config {
        static final Config INSTANCE = new Config();
        static int entWizardId, entBankerId, hereticID, redsGreensVillagerId;
        int apothecaryID;

        static Config instance() {
            return INSTANCE;
        }
    }

    static final class Mod {
        void one() { VillagerRegistry.instance().registerVillagerId(Config.instance().apothecaryID); }
        void two() {
            VillagerRegistry.instance().registerVillagerId(Config.entWizardId);
            VillagerRegistry.instance().registerVillagerId(Config.entBankerId);
        }
        void bare() { VillagerRegistry.instance().registerVillagerId(Config.hereticID); }
        void split() { VillagerRegistry.instance().registerVillagerId(Config.redsGreensVillagerId); }
        void number() { VillagerRegistry.instance().registerVillagerId(78943); }
        void unknown() { VillagerRegistry.instance().registerVillagerId(99); }
        void loop() { for (int i = 0; i < 3; i++) VillagerRegistry.instance().registerVillagerId(i + 50); }
    }

    static final class Client {
        private static final ResourceLocation OTHER = new ResourceLocation("witchery", "textures/entities/other.png");
        private static final ResourceLocation APOTHECARY = new ResourceLocation("witchery", "textures/entities/apothecary.png");

        void skins() {
            VillagerRegistry.instance().registerVillagerSkin(Config.instance().apothecaryID, APOTHECARY);
            VillagerRegistry.instance().registerVillagerSkin(Config.entWizardId, new ResourceLocation("thaumcraft", "textures/models/wizard.png"));
            VillagerRegistry.instance().registerVillagerSkin(Config.entBankerId, new ResourceLocation("thaumcraft:textures/models/moneychanger.png"));
            VillagerRegistry.instance().registerVillagerSkin(Config.redsGreensVillagerId, new ResourceLocation("m", "textures/models/redsgreens.png"));
            VillagerRegistry.instance().registerVillagerSkin(78943, new ResourceLocation("tinker", "textures/mob/villagertools.png"));
        }
    }

    private static ClassNode node(Class<?> type) {
        try (var in = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
            return OldVillagerNames.read(in.readAllBytes());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static final OldVillagerNames.Classes CODE = new OldVillagerNames.Classes() {
        @Override
        public ClassNode apply(String type) {
            for (Class<?> c : new Class<?>[] {Mod.class, Client.class, Config.class}) if (c.getName().replace('.', '/').equals(type)) return node(c);
            return null;
        }

        @Override
        public List<ClassNode> skins() {
            return new ArrayList<>(List.of(node(Mod.class), node(Client.class)));
        }
    };

    private static String name(String method, int number, String field) throws IOException {
        return OldVillagerNames.name(CODE, Mod.class.getName().replace('.', '/'), method, number, (owner, name) -> name.equals(field), "witchery");
    }

    @Test
    void theSkinOfTheSameNumberNamesIt() throws IOException {
        assertEquals("apothecary", name("one", 2435, ""));
        assertEquals("wizard", name("two", 190, "entWizardId"));
        assertEquals("moneychanger", name("two", 191, "entBankerId"));
        assertEquals("tools", name("number", 78943, ""));
    }

    @Test
    void theFieldNamesItWithoutASkin() throws IOException {
        assertEquals("heretic", name("bare", 5, ""));
        assertEquals("reds_greens", name("split", 5, ""));
    }

    @Test
    void otherwiseItKeepsItsNumber() throws IOException {
        assertNull(name("unknown", 99, ""));
        assertNull(name("loop", 51, ""));
        assertNull(name("two", 7, ""), "neither field holds it");
    }

    @Test
    void titles() {
        assertEquals("Reds Greens", OldVillagerNames.title("reds_greens"));
    }
}
