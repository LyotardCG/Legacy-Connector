package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;
import org.kylebeep.legacyconnector.core.commands.ParsedLines;
import org.kylebeep.legacyconnector.core.data.TestComponents;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/** Lines a local 1.7.10 mod runs (Chance Cubes' rewards), against the game's own commands. */
class OldCommands1710Test {
    private ParsedLines game;

    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1710Test.bootstrap();
        TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void enterWorld() {
        new EnchantmentWorld("minecraft:protection", "minecraft:sharpness").join();
        game = new ParsedLines(MigrateContext.registries());
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    private String now(String old) {
        String line = OldCommands1710.translate(old);
        assertNull(game.error(line));
        return line;
    }

    private CompoundTag data(String old) throws Exception {
        String line = now(old);
        return TagParser.parseTag(line.substring(line.indexOf('{')));
    }

    @Test
    void anArmedZombie() throws Exception {
        CompoundTag zombie = data("/summon Zombie ~ ~ ~ {CustomName:\"Herobrine\",CustomNameVisible:1,IsVillager:0,Equipment:[{id:276,Count:1,tag:{ench:[{id:16,lvl:10}]}},"
                + "{id:313,Count:1,tag:{ench:[{id:0,lvl:10}]}},{},{},{}],DropChances:[0.0F,0.0F,0.0F,0.0F,0.0F],Attributes:[{Name:generic.maxHealth,Base:500}],HealF:500}");
        CompoundTag sword = zombie.getList("HandItems", 10).getCompound(0);
        assertEquals("minecraft:diamond_sword", sword.getString("id"));
        assertTrue(sword.getCompound("components").contains("minecraft:enchantments"), sword.toString());
        assertEquals("minecraft:diamond_boots", zombie.getList("ArmorItems", 10).getCompound(0).getString("id"));
        assertEquals(500, zombie.getFloat("Health"));
        assertEquals("minecraft:generic.max_health", zombie.getList("attributes", 10).getCompound(0).getString("id"));
    }

    @Test
    void whatWasRiddenIsTheEntityNow() throws Exception {
        String line = now("/summon Slime ~ ~ ~ {CustomName:\"SlimeMan\",CustomNameVisible:1,Size:1,Riding:{id:\"Slime\",Size:2,Riding:{id:\"LavaSlime\",Size:3}}}");
        assertTrue(line.startsWith("summon minecraft:magma_cube "), line);
        CompoundTag lowest = TagParser.parseTag(line.substring(line.indexOf('{')));
        assertEquals(3, lowest.getInt("Size"));
        CompoundTag middle = lowest.getList("Passengers", 10).getCompound(0);
        assertEquals("minecraft:slime", middle.getString("id"));
        assertEquals("\"SlimeMan\"", middle.getList("Passengers", 10).getCompound(0).getString("CustomName"));
        assertEquals(80, data("/summon PrimedTnt ~ ~ ~ {Fuse:80,Riding:{id:\"Bat\"}}").getList("Passengers", 10).getCompound(0).getShort("fuse"));
    }

    @Test
    void namesOfEveryKind() throws Exception {
        assertEquals("summon minecraft:boat 1 2 3", now("/summon Boat 1 2 3"));
        assertEquals("minecraft:cleric", data("/summon Villager 1 2 3 {Profession:2}").getCompound("VillagerData").getString("profession"));
        assertEquals("minecraft:firework_rocket", data("/summon FireworksRocketEntity ~0 ~0 ~0 {LifeTime:5,Motion:[0.00,0.10,0.00],FireworksItem:{id:401,Count:1,"
                + "tag:{Fireworks:{Explosions:[{Type:1,Flicker:0,Trail:1,Colors:[16711680],FadeColors:[16777215]}]}}}}").getCompound("FireworksItem").getString("id"));
    }

    @Test
    void numbersAndDamage() {
        assertEquals("give @p minecraft:red_wool 2", now("/give @p 35 2 14"));
        assertEquals("give @p[distance=..5] minecraft:red_wool 2", now("/give @p[r=5] minecraft:wool 2 14"));
        assertEquals("setblock 1 2 3 minecraft:red_wool", now("setblock 1 2 3 wool 14"));
        assertEquals("effect give @p minecraft:speed 30 1", now("effect @p 1 30 1"));
        assertEquals("time set day", OldCommands1710.translate("/time set day"));
        assertEquals("setblock 1 2 3 no_such_block 4", OldCommands1710.translate("setblock 1 2 3 no_such_block 4"));
        now("/weather thunder 20000");
        now("/gamemode 1 @p");
    }
}
