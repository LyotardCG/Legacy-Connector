package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemPotion;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionType;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils;
import legacyconnector.v1_12_2.net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.common.brewing.IBrewingRecipe;

/**
 * 1.8's brewing with an item's text ({@code Item.setPotionEffect}): a potion was a number, and an ingredient changed its bits. A mod's ingredient does
 * the same here on the number the modern potion stands for, and the new number becomes a potion type again. Vanilla's own ingredients keep the
 * game's recipes. Numbers that differed in 1.8 but name the same type now ("mundane" had several) brew nothing.
 */
public final class Brewing189 implements IBrewingRecipe {
    private static boolean registered;

    private Brewing189() {}

    /** Called when a mod gives an item such a text: the brewing stand asks this recipe from then on. */
    public static synchronized void use() {
        if (registered) return;
        registered = true;
        BrewingRecipeRegistry.addRecipe(new Brewing189());
    }

    @Override
    public boolean isInput(ItemStack input) {
        if (input.isEmpty()) return false;
        var modern = input.getItem().mcc$vanillaModern;
        return input.getItem() instanceof ItemPotion || modern == net.minecraft.world.item.Items.POTION
                || modern == net.minecraft.world.item.Items.SPLASH_POTION;
    }

    @Override
    public boolean isIngredient(ItemStack ingredient) {
        return !ingredient.isEmpty() && ingredient.getItem().isPotionIngredient(ingredient);
    }

    @Override
    public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        if (!isInput(input) || !isIngredient(ingredient)) return ItemStack.EMPTY;
        int before = Redirects189.itemMeta(input);
        int after = applyIngredient(before, ingredient.getItem().getPotionEffect(ingredient));
        if (before == after || !brews(before, after)) return ItemStack.EMPTY;
        boolean splash = ItemPotion.isSplash(after);
        String type = PotionMeta189.type(after);
        if (splash == ItemPotion.isSplash(before) && type.equals(PotionMeta189.type(before))) return ItemStack.EMPTY;
        ItemStack output = new ItemStack(splash ? legacyconnector.v1_12_2.net.minecraft.init.Items.SPLASH_POTION
                : legacyconnector.v1_12_2.net.minecraft.init.Items.POTIONITEM);
        return PotionUtils.addPotionToItemStack(output, PotionType.mcc$vanilla(type));
    }

    /** Whether 1.8's stand took the change: other effects than before, or the same ones made throwable. */
    private static boolean brews(int before, int after) {
        List<PotionEffect> was = Redirects189.potionEffects(before, false);
        List<PotionEffect> is = Redirects189.potionEffects(after, false);
        // the original compares the lists by identity when both are absent, and by content otherwise
        boolean same = before > 0 && was == is || was != null && (is == null || same(was, is));
        return !same || !ItemPotion.isSplash(before) && ItemPotion.isSplash(after);
    }

    private static boolean same(List<PotionEffect> a, List<PotionEffect> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            PotionEffect x = a.get(i);
            PotionEffect y = b.get(i);
            if (x.getPotion() != y.getPotion() || x.getDuration() != y.getDuration() || x.getAmplifier() != y.getAmplifier()) return false;
        }
        return true;
    }

    /**
     * What an ingredient's text does to the number: each bit number is set, after {@code -} cleared, after {@code !} flipped; after {@code &} the bit has to
     * be set or the whole number becomes 0. A sign belongs to the next number only.
     */
    public static int applyIngredient(int meta, String text) {
        boolean number = false;
        boolean clear = false;
        boolean flip = false;
        boolean need = false;
        int bit = 0;
        for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? text.charAt(i) : '+';
            if (c >= '0' && c <= '9') {
                bit = bit * 10 + (c - '0');
                number = true;
                continue;
            }
            if (c != '!' && c != '-' && c != '+' && c != '&') continue; // any other sign was skipped, a number goes on after it
            if (number) {
                int mask = 1 << bit;
                if (need) meta = (meta & mask) != 0 ? meta : 0;
                else if (clear) meta &= ~mask;
                else if (flip) meta ^= mask;
                else meta |= mask;
                number = clear = flip = need = false;
                bit = 0;
            }
            if (c == '!') flip = true;
            else if (c == '-') clear = true;
            else if (c == '&') need = true;
        }
        return meta & 32767;
    }
}
