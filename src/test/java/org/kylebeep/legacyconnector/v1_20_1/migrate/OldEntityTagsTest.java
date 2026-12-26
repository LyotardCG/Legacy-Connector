package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Entity data in the shape before 1.20.5, as local mods hold it (OldEntityTags). */
class OldEntityTagsTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static AttributeMap attributes(String tag) throws Exception {
        AttributeMap map = new AttributeMap(AttributeSupplier.builder().add(Attributes.MAX_HEALTH).add(Attributes.KNOCKBACK_RESISTANCE).build());
        map.load(OldEntityTags.present(TagParser.parseTag(tag)).getList("attributes", 10));
        return map;
    }

    @Test
    void namesOfEveryVersion() throws Exception {
        // Futurepack 1.14.4 (camel case), a 1.16.5 spawner of Apotheosis (modifiers with a UUID)
        AttributeMap old = attributes("{Attributes:[{Name:\"generic.knockbackResistance\",Base:0.1f},{Name:\"generic.maxHealth\",Base:40},{Name:\"some.other\",Base:3}]}");
        assertEquals(40, old.getValue(Attributes.MAX_HEALTH));
        assertEquals(0.1, old.getValue(Attributes.KNOCKBACK_RESISTANCE), 1e-6);
        AttributeMap brutal = attributes("{Attributes:[{Base:20.0d,Modifiers:[{Amount:0.50d,Operation:2,UUID:[I;1251298849,971720602,-1424695206,147657752],"
                + "Name:\"placebo:brutal_max_hp\"},{Amount:2.0d,Operation:0,UUIDMost:5L,UUIDLeast:6L}],Name:\"minecraft:generic.max_health\"}]}");
        assertEquals(33, brutal.getValue(Attributes.MAX_HEALTH));
    }

    @Test
    void forgesStepHeightIsNotTheHeightItself() throws Exception {
        CompoundTag tag = TagParser.parseTag("{Attributes:[{Name:\"forge:step_height_addition\",Base:0.0d},{Name:\"minecraft:generic.step_height\",Base:0.0d}]}");
        assertTrue(OldEntityTags.present(tag).getList("attributes", 10).isEmpty());
    }

    /** A zombie saved in 1.20.1 with Forge, through the game's own upgrade. */
    @Test
    void anUpgradedMobKeepsItsStepHeight() throws Exception {
        CompoundTag saved = TagParser.parseTag("{id:\"minecraft:zombie\",Attributes:[{Name:\"forge:step_height_addition\",Base:0.0d},{Name:\"minecraft:generic.max_health\",Base:33.0d}]}");
        CompoundTag upgraded = (CompoundTag) DataFixers.getDataFixer().update(net.minecraft.util.datafix.fixes.References.ENTITY,
                new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, saved), 3465, net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
        assertTrue(upgraded.getList("attributes", 10).stream().anyMatch(t -> ((CompoundTag) t).getString("id").equals("forge:step_height_addition")), upgraded.toString());
        upgraded.remove("Attributes"); // the fixer called alone leaves the old list beside its own
        assertSame(upgraded, OldEntityTags.present(upgraded)); // Forge's name is an alias of the layer's addition, the height itself stays the game's
        CompoundTag now = TagParser.parseTag("{attributes:[{id:\"minecraft:generic.step_height\",base:1.0d}]}");
        assertSame(now, OldEntityTags.present(now));
    }

    @Test
    void presentDataAndAModsOwnListsAreLeftAlone() throws Exception {
        for (String s : List.of("{attributes:[{id:\"minecraft:generic.max_health\",base:40.0d}],active_effects:[{id:\"minecraft:speed\",duration:20}],"
                + "HandItems:[{id:\"minecraft:stick\",count:1,components:{\"minecraft:damage\":1}},{}]}", "{Attributes:[]}", "{Attributes:[{Strength:3}]}", "{Attributes:{a:1}}", "{}")) {
            CompoundTag tag = TagParser.parseTag(s);
            assertSame(tag, OldEntityTags.present(tag));
        }
        assertNull(OldEntityTags.present(null));
    }

    /** Mutant Monsters saves one mob and puts the attributes of another under the old key. */
    @Test
    void theOldKeyWinsAndTheModsTagStays() throws Exception {
        CompoundTag tag = TagParser.parseTag("{attributes:[{id:\"minecraft:generic.max_health\",base:20.0d}],Attributes:[{id:\"minecraft:generic.max_health\",base:150.0d}]}");
        CompoundTag before = tag.copy(), read = OldEntityTags.present(tag);
        assertEquals(150, read.getList("attributes", 10).getCompound(0).getDouble("base"));
        assertEquals(before, tag);
        assertTrue(read.contains("Attributes"));
    }

    @Test
    void numberedEffectsUnderEitherKey() throws Exception {
        for (String s : List.of("{ActiveEffects:[{Ambient:0b,ShowParticles:0b,Duration:100,Id:12b,Amplifier:1b}]}", "{active_effects:[{Id:12,duration:100,amplifier:1,show_particles:0b}]}")) {
            MobEffectInstance effect = MobEffectInstance.load(OldEntityTags.present(TagParser.parseTag(s)).getList("active_effects", 10).getCompound(0));
            assertEquals(MobEffects.FIRE_RESISTANCE, effect.getEffect());
            assertEquals(100, effect.getDuration());
            assertEquals(1, effect.getAmplifier());
            assertFalse(effect.isVisible());
        }
    }

    /** The structure files of Kobolds, Goety and others: the game's data fixer converts its own mobs only. */
    @Test
    void theDataFixerLeavesTheMobsOfMods() throws Exception {
        String entity = "{pos:[0d,0d,0d],blockPos:[0,0,0],nbt:{id:\"%s\",Attributes:[{Name:\"minecraft:generic.max_health\",Base:30d}],HandItems:[{id:\"minecraft:stick\",Count:1b,tag:{Damage:0}},{}]}}";
        CompoundTag fixed = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), TagParser.parseTag("{DataVersion:3465,size:[1,1,1],palette:[],blocks:[],entities:["
                + entity.formatted("minecraft:zombie") + "," + entity.formatted("somemod:kobold") + "]}"), 3465);
        ListTag entities = fixed.getList("entities", 10);
        assertTrue(entities.getCompound(0).getCompound("nbt").contains("attributes"));
        CompoundTag mod = entities.getCompound(1).getCompound("nbt");
        assertFalse(mod.contains("attributes"));
        assertEquals(30, OldEntityTags.present(mod).getList("attributes", 10).getCompound(0).getDouble("base"));
    }

    @Test
    void heldItemsWithATag() throws Exception {
        CompoundTag read = OldEntityTags.present(TagParser.parseTag("{HandItems:[{id:\"minecraft:iron_sword\",Count:1b,tag:{Damage:7}},{}],ArmorItems:[{},{},{},{}]}"));
        CompoundTag sword = read.getList("HandItems", 10).getCompound(0);
        assertEquals(7, sword.getCompound("components").getInt("minecraft:damage"));
        assertEquals(2, read.getList("HandItems", 10).size());
    }
}
