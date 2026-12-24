package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ItemStackNbt;

/**
 * The strict and partial NBT ingredient stand-ins serialize with Forge's own serializers (keys {@code forge:nbt}, {@code forge:partial_nbt}), not the
 * plain vanilla one: that one is no registered ingredient type (the recipe sync failed on Apotheosis' potion ingredients) and dropped the item's data.
 */
class LegacyNbtIngredientSerializersTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void strictAndPartialUseForgesSerializersAndKeepTheirData() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Potion", "minecraft:swiftness");
        ItemStack potion = new ItemStack(Items.POTION);
        ItemStackNbt.setTag(potion, tag.copy());

        LegacyStrictNBTIngredient strict = new LegacyStrictNBTIngredient.Plain(potion);
        assertSame(LegacyStrictNBTIngredient.SERIALIZER, strict.getSerializer());
        var json = strict.toJson().getAsJsonObject();
        assertEquals("forge:nbt", json.get("type").getAsString());
        LegacyStrictNBTIngredient back = LegacyStrictNBTIngredient.SERIALIZER.parse(json);
        assertTrue(back.test(potion), "the stack read back from JSON keeps its data");

        LegacyPartialNBTIngredient partial = new LegacyPartialNBTIngredient.Plain(Set.of(Items.POTION), tag);
        assertSame(LegacyPartialNBTIngredient.SERIALIZER, partial.getSerializer());
        var pjson = partial.toJson().getAsJsonObject();
        assertEquals("forge:partial_nbt", pjson.get("type").getAsString());
        assertTrue(LegacyPartialNBTIngredient.SERIALIZER.parse(pjson).test(potion));
    }
}
