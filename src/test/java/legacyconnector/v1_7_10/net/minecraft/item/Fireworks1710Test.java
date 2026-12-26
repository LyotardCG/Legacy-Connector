package legacyconnector.v1_7_10.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.itemdata.PlainItemData;

/** The firework star and rocket as classes mods extend: tint from the tag, tooltip, and the rocket a tag makes. */
class Fireworks1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CompoundTag explosion(int... colours) {
        CompoundTag e = new CompoundTag();
        e.putByte("Type", (byte) 1);
        e.putIntArray("Colors", colours);
        return e;
    }

    private static ItemStack star(int... colours) {
        ItemStack stack = new ItemStack(Items.paper);
        CompoundTag tag = new CompoundTag();
        tag.put("Explosion", explosion(colours));
        stack.setTagCompound(new NBTTagCompound(tag));
        return stack;
    }

    @Test
    void theSecondLayerHasTheMeanColour() {
        ItemFireworkCharge item = (ItemFireworkCharge) Items.firework_charge;
        assertTrue(item.requiresMultipleRenderPasses());
        assertEquals(0xFF0000, item.getColorFromItemStack(star(0xFF0000), 1));
        assertEquals(0x7F007F, item.getColorFromItemStack(star(0xFF0000, 0x0000FF), 1));
        assertEquals(0xFFFFFF, item.getColorFromItemStack(star(0xFF0000), 0), "the star itself is not tinted");
        assertEquals(9079434, item.getColorFromItemStack(new ItemStack(Items.paper), 1), "grey without a tag");
        assertNull(ItemFireworkCharge.func_150903_a(new ItemStack(Items.paper), "Colors"));
    }

    @Test
    void theTooltipListsShapeColoursAndEffects() {
        CompoundTag e = explosion(ItemDye.dyeColors[1], 0x123456);
        e.putIntArray("FadeColors", new int[] {ItemDye.dyeColors[4]});
        e.putBoolean("Trail", true);
        List<String> lines = new ArrayList<>();
        ItemFireworkCharge.func_150902_a(new NBTTagCompound(e), lines);
        assertEquals(4, lines.size(), lines.toString());
        assertTrue(lines.get(1).contains(", "), lines.toString());
    }

    @Test
    void theVanillaItemsAreTheseClasses() {
        assertInstanceOf(ItemFirework.class, Items.fireworks);
    }

    @Test
    void aModsRocketTagMakesTheGamesRocket() {
        CompoundTag fireworks = new CompoundTag();
        fireworks.putByte("Flight", (byte) 2);
        ListTag list = new ListTag();
        list.add(explosion(0xFF0000));
        fireworks.put("Explosions", list);
        CompoundTag tag = new CompoundTag();
        tag.put("Fireworks", fireworks);
        var made = PlainItemData.rocketOf(tag).get(DataComponents.FIREWORKS);
        assertEquals(2, made.flightDuration());
        assertEquals(1, made.explosions().size());
        assertEquals(0, PlainItemData.rocketOf(null).get(DataComponents.FIREWORKS).flightDuration());
        assertTrue(PlainItemData.rocketOf(new CompoundTag()).get(DataComponents.FIREWORKS).explosions().isEmpty());
    }
}
