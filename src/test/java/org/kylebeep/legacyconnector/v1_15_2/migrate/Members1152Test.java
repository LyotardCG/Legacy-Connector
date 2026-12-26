package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Fireworks1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HopperShapes1201;

/** The answers of batch 21's shared members: Optionals of a dynamic, a block state written out, the client locale's map, hopper shapes, firework tags. */
class Members1152Test {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void dynamicsAnswerOptionals() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "oak");
        Dynamic<?> dynamic = new Dynamic<>(JsonOps.INSTANCE, json);
        assertEquals(Optional.of("oak"), Members1152.asString(dynamic.get("name")));
        assertEquals(Optional.empty(), Members1152.asString(dynamic.get("none")));
        Function<Dynamic<?>, Object> reader = d -> d.asString("");
        assertEquals(Optional.of("oak"), Members1152.map(dynamic.get("name"), reader));
        assertEquals(Optional.empty(), Members1152.map(dynamic.get("none"), reader));
        assertEquals(Optional.empty(), Members1152.map(dynamic.get("name"), d -> null));
    }

    @Test
    void aWrittenStateReadsBack() {
        var state = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        Dynamic<?> written = Members1152.serializeState(JsonOps.INSTANCE, state);
        assertEquals("minecraft:oak_log", written.get("Name").asString(""));
        assertSame(state, net.minecraft.world.level.block.state.BlockState.CODEC.parse(written).getOrThrow());
    }

    @Test
    void textsPutInTheLocaleAreFound() {
        LegacyLocale1152 locale = new LegacyLocale1152();
        locale.storage.put("item.testmod.thing", "Thing %s");
        assertTrue(locale.has("item.testmod.thing"));
        assertEquals("Thing 3", locale.get("item.testmod.thing", new Object[] {3}));
        assertEquals("no.such.key", locale.get("no.such.key", new Object[0]));
        assertEquals("Thing %s", org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLang.lookup(net.minecraft.locale.Language.getInstance(), "item.testmod.thing"));
    }

    @Test
    void hopperShapes() {
        assertEquals(2.0, HopperShapes1201.suck().max(Direction.Axis.Y));
        assertEquals(1.0, HopperShapes1201.above().min(Direction.Axis.Y));
        assertEquals(0.0, HopperShapes1201.suckBox(Shapes.empty()).getSize());
        assertEquals(2.0, HopperShapes1201.suckBox(HopperShapes1201.suck()).maxY);
    }

    @Test
    void fireworkTags() {
        CompoundTag star = new CompoundTag();
        star.putByte("Type", (byte) 3);
        star.putIntArray("Colors", new int[] {0xFF0000});
        star.putBoolean("Trail", true);
        ListTag list = new ListTag();
        list.add(star);
        CompoundTag tag = new CompoundTag();
        tag.put("Explosions", list);
        var explosions = Fireworks1201.explosions(tag);
        assertEquals(1, explosions.size());
        assertEquals(net.minecraft.world.item.component.FireworkExplosion.Shape.CREEPER, explosions.get(0).shape());
        assertTrue(explosions.get(0).hasTrail());
        assertTrue(Fireworks1201.explosions(null).isEmpty());
    }
}
