package legacyconnector.v1_6_4.facade.net.minecraft.item;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.init.Items;

/**
 * Facade of the 1.7.10 shim's {@code Item} for 1.6.4 mods (see {@code Hierarchy.facadeOf}): {@code item.itemID},
 * {@code Item.itemsList}, the vanilla statics ({@code Item.ingotIron}) and the id claim of Item constructors. Never instantiated.
 */
public final class Item {
    private Item() {}

    /** Item.itemID */
    public static int mcc$get$itemID(legacyconnector.v1_7_10.net.minecraft.item.Item self) {
        return Ids.itemId(self);
    }

    /** Item.itemsList (live mirror of the id table) */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item[] mcc$get$itemsList() {
        return Ids.itemsList();
    }

    /** 1.4.7: {@code Item.iconIndex} started at 0, so an item that never set one draws tile 0 of its sheet (the shim keeps -1 for items that register icons). */
    public static void mcc$claimItemTexture(legacyconnector.v1_7_10.net.minecraft.item.Item self) {
        if (self.iconIndex >= 0) return;
        // 1.4.7's ItemBlock constructor set iconIndex to its block's side 2 tile (and drew it from the block's sheet), not tile 0
        if (self instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemBlock ib && ib.mcc$block() != null) {
            var block = ib.mcc$block();
            int tile;
            try {
                tile = org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.blockTextureFromSide(block, 2);
            } catch (RuntimeException | LinkageError e) {
                tile = block.blockIndexInTexture;
            }
            self.iconIndex = Math.max(tile, 0);
            return;
        }
        self.iconIndex = 0;
    }

    private static final ClassValue<java.lang.invoke.MethodHandle> ICON_FROM_DAMAGE = new ClassValue<>() {
        @Override
        protected java.lang.invoke.MethodHandle computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != legacyconnector.v1_7_10.net.minecraft.item.Item.class; c = c.getSuperclass()) {
                java.lang.invoke.MethodHandle m = org.kylebeep.legacyconnector.util.OwnMethods.own(c, "getIconFromDamage", int.class);
                if (m != null && m.type().returnType() == int.class) return m;
            }
            return null;
        }
    };

    /** {@code super.getIconFromDamage(damage)} of an override: the one tile the item was given (the plain form would call the override again). */
    public static int mcc$super$getIconFromDamage(legacyconnector.v1_7_10.net.minecraft.item.Item self, int damage) {
        return Math.max(self.iconIndex, 0);
    }

    /**
     * 1.4.7 {@code getIconFromDamage(damage)}: the tile of the item's sprite sheet for that damage. A mod item that overrides it answers itself; any other
     * item has the one tile it was given ({@code iconIndex}).
     */
    public static int getIconFromDamage(legacyconnector.v1_7_10.net.minecraft.item.Item self, int damage) {
        java.lang.invoke.MethodHandle override = ICON_FROM_DAMAGE.get(self.getClass());
        if (override != null) {
            try {
                return (Integer) org.kylebeep.legacyconnector.util.OwnMethods.invoke(override, self, damage);
            } catch (RuntimeException | LinkageError ignored) {
                // fall back to the plain tile
            }
        }
        return Math.max(self.iconIndex, 0);
    }

    /** The id an Item constructor was given: {@code new Item(id)} puts the item at 256 + id. */
    public static void mcc$claimId(legacyconnector.v1_7_10.net.minecraft.item.Item self, int constructorId) {
        Ids.claimItem(self, constructorId);
    }

    /** Item.getContainerItemStack (1.7.10: getContainerItem(stack), Forge). */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemStack getContainerItemStack(
            legacyconnector.v1_7_10.net.minecraft.item.Item self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.getContainerItem(stack);
    }

    /** {@code new ItemStack(itemId, ...)}: the item of an id (null for 0 or an unused id). */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$fromId(int id) {
        return Ids.item(id);
    }

    // BEGIN GENERATED (tools/gen_statics_164.py): vanilla statics of Item in 1.6.4
    /** Item.appleGold = Items.golden_apple */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$appleGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_apple);
    }

    /** A mod assigned {@code appleGold}: later reads of it see the mod's object. */
    public static void mcc$set$appleGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_apple, value);
    }

    /** Item.appleRed = Items.apple */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$appleRed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.apple);
    }

    /** A mod assigned {@code appleRed}: later reads of it see the mod's object. */
    public static void mcc$set$appleRed(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.apple, value);
    }

    /** Item.arrow = Items.arrow */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$arrow() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.arrow);
    }

    /** A mod assigned {@code arrow}: later reads of it see the mod's object. */
    public static void mcc$set$arrow(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.arrow, value);
    }

    /** Item.axeDiamond = Items.diamond_axe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$axeDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_axe);
    }

    /** A mod assigned {@code axeDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$axeDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_axe, value);
    }

    /** Item.axeGold = Items.golden_axe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$axeGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_axe);
    }

    /** A mod assigned {@code axeGold}: later reads of it see the mod's object. */
    public static void mcc$set$axeGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_axe, value);
    }

    /** Item.axeIron = Items.iron_axe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$axeIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_axe);
    }

    /** A mod assigned {@code axeIron}: later reads of it see the mod's object. */
    public static void mcc$set$axeIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_axe, value);
    }

    /** Item.axeStone = Items.stone_axe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$axeStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stone_axe);
    }

    /** A mod assigned {@code axeStone}: later reads of it see the mod's object. */
    public static void mcc$set$axeStone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stone_axe, value);
    }

    /** Item.axeWood = Items.wooden_axe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$axeWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_axe);
    }

    /** A mod assigned {@code axeWood}: later reads of it see the mod's object. */
    public static void mcc$set$axeWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_axe, value);
    }

    /** Item.bakedPotato = Items.baked_potato */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bakedPotato() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.baked_potato);
    }

    /** A mod assigned {@code bakedPotato}: later reads of it see the mod's object. */
    public static void mcc$set$bakedPotato(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.baked_potato, value);
    }

    /** Item.bed = Items.bed */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bed);
    }

    /** A mod assigned {@code bed}: later reads of it see the mod's object. */
    public static void mcc$set$bed(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bed, value);
    }

    /** Item.beefCooked = Items.cooked_beef */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$beefCooked() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_beef);
    }

    /** A mod assigned {@code beefCooked}: later reads of it see the mod's object. */
    public static void mcc$set$beefCooked(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_beef, value);
    }

    /** Item.beefRaw = Items.beef */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$beefRaw() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.beef);
    }

    /** A mod assigned {@code beefRaw}: later reads of it see the mod's object. */
    public static void mcc$set$beefRaw(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.beef, value);
    }

    /** Item.blazePowder = Items.blaze_powder */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$blazePowder() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.blaze_powder);
    }

    /** A mod assigned {@code blazePowder}: later reads of it see the mod's object. */
    public static void mcc$set$blazePowder(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.blaze_powder, value);
    }

    /** Item.blazeRod = Items.blaze_rod */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$blazeRod() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.blaze_rod);
    }

    /** A mod assigned {@code blazeRod}: later reads of it see the mod's object. */
    public static void mcc$set$blazeRod(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.blaze_rod, value);
    }

    /** Item.boat = Items.boat */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$boat() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.boat);
    }

    /** A mod assigned {@code boat}: later reads of it see the mod's object. */
    public static void mcc$set$boat(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.boat, value);
    }

    /** Item.bone = Items.bone */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bone);
    }

    /** A mod assigned {@code bone}: later reads of it see the mod's object. */
    public static void mcc$set$bone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bone, value);
    }

    /** Item.book = Items.book */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$book() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.book);
    }

    /** A mod assigned {@code book}: later reads of it see the mod's object. */
    public static void mcc$set$book(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.book, value);
    }

    /** Item.bootsChain = Items.chainmail_boots */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$bootsChain() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_boots);
    }

    /** A mod assigned {@code bootsChain}: later reads of it see the mod's object. */
    public static void mcc$set$bootsChain(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_boots, value);
    }

    /** Item.bootsDiamond = Items.diamond_boots */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$bootsDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_boots);
    }

    /** A mod assigned {@code bootsDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$bootsDiamond(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_boots, value);
    }

    /** Item.bootsGold = Items.golden_boots */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$bootsGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_boots);
    }

    /** A mod assigned {@code bootsGold}: later reads of it see the mod's object. */
    public static void mcc$set$bootsGold(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_boots, value);
    }

    /** Item.bootsIron = Items.iron_boots */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$bootsIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_boots);
    }

    /** A mod assigned {@code bootsIron}: later reads of it see the mod's object. */
    public static void mcc$set$bootsIron(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_boots, value);
    }

    /** Item.bootsLeather = Items.leather_boots */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$bootsLeather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.leather_boots);
    }

    /** A mod assigned {@code bootsLeather}: later reads of it see the mod's object. */
    public static void mcc$set$bootsLeather(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.leather_boots, value);
    }

    /** Item.bow = Items.bow */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemBow mcc$get$bow() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemBow.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bow);
    }

    /** A mod assigned {@code bow}: later reads of it see the mod's object. */
    public static void mcc$set$bow(legacyconnector.v1_7_10.net.minecraft.item.ItemBow value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bow, value);
    }

    /** Item.bowlEmpty = Items.bowl */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bowlEmpty() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bowl);
    }

    /** A mod assigned {@code bowlEmpty}: later reads of it see the mod's object. */
    public static void mcc$set$bowlEmpty(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bowl, value);
    }

    /** Item.bowlSoup = Items.mushroom_stew */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bowlSoup() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.mushroom_stew);
    }

    /** A mod assigned {@code bowlSoup}: later reads of it see the mod's object. */
    public static void mcc$set$bowlSoup(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.mushroom_stew, value);
    }

    /** Item.bread = Items.bread */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bread() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bread);
    }

    /** A mod assigned {@code bread}: later reads of it see the mod's object. */
    public static void mcc$set$bread(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bread, value);
    }

    /** Item.brewingStand = Items.brewing_stand */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$brewingStand() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.brewing_stand);
    }

    /** A mod assigned {@code brewingStand}: later reads of it see the mod's object. */
    public static void mcc$set$brewingStand(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.brewing_stand, value);
    }

    /** Item.brick = Items.brick */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$brick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.brick);
    }

    /** A mod assigned {@code brick}: later reads of it see the mod's object. */
    public static void mcc$set$brick(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.brick, value);
    }

    /** Item.bucketEmpty = Items.bucket */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bucketEmpty() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.bucket);
    }

    /** A mod assigned {@code bucketEmpty}: later reads of it see the mod's object. */
    public static void mcc$set$bucketEmpty(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.bucket, value);
    }

    /** Item.bucketLava = Items.lava_bucket */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bucketLava() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.lava_bucket);
    }

    /** A mod assigned {@code bucketLava}: later reads of it see the mod's object. */
    public static void mcc$set$bucketLava(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.lava_bucket, value);
    }

    /** Item.bucketMilk = Items.milk_bucket */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bucketMilk() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.milk_bucket);
    }

    /** A mod assigned {@code bucketMilk}: later reads of it see the mod's object. */
    public static void mcc$set$bucketMilk(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.milk_bucket, value);
    }

    /** Item.bucketWater = Items.water_bucket */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$bucketWater() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.water_bucket);
    }

    /** A mod assigned {@code bucketWater}: later reads of it see the mod's object. */
    public static void mcc$set$bucketWater(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.water_bucket, value);
    }

    /** Item.cake = Items.cake */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$cake() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cake);
    }

    /** A mod assigned {@code cake}: later reads of it see the mod's object. */
    public static void mcc$set$cake(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cake, value);
    }

    /** Item.carrot = Items.carrot */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$carrot() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.carrot);
    }

    /** A mod assigned {@code carrot}: later reads of it see the mod's object. */
    public static void mcc$set$carrot(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.carrot, value);
    }

    /** Item.carrotOnAStick = Items.carrot_on_a_stick */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$carrotOnAStick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.carrot_on_a_stick);
    }

    /** A mod assigned {@code carrotOnAStick}: later reads of it see the mod's object. */
    public static void mcc$set$carrotOnAStick(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.carrot_on_a_stick, value);
    }

    /** Item.cauldron = Items.cauldron */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$cauldron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cauldron);
    }

    /** A mod assigned {@code cauldron}: later reads of it see the mod's object. */
    public static void mcc$set$cauldron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cauldron, value);
    }

    /** Item.chickenCooked = Items.cooked_chicken */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$chickenCooked() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_chicken);
    }

    /** A mod assigned {@code chickenCooked}: later reads of it see the mod's object. */
    public static void mcc$set$chickenCooked(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_chicken, value);
    }

    /** Item.chickenRaw = Items.chicken */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$chickenRaw() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chicken);
    }

    /** A mod assigned {@code chickenRaw}: later reads of it see the mod's object. */
    public static void mcc$set$chickenRaw(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chicken, value);
    }

    /** Item.clay = Items.clay_ball */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$clay() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.clay_ball);
    }

    /** A mod assigned {@code clay}: later reads of it see the mod's object. */
    public static void mcc$set$clay(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.clay_ball, value);
    }

    /** Item.coal = Items.coal */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$coal() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.coal);
    }

    /** A mod assigned {@code coal}: later reads of it see the mod's object. */
    public static void mcc$set$coal(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.coal, value);
    }

    /** Item.comparator = Items.comparator */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$comparator() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.comparator);
    }

    /** A mod assigned {@code comparator}: later reads of it see the mod's object. */
    public static void mcc$set$comparator(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.comparator, value);
    }

    /** Item.compass = Items.compass */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$compass() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.compass);
    }

    /** A mod assigned {@code compass}: later reads of it see the mod's object. */
    public static void mcc$set$compass(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.compass, value);
    }

    /** Item.cookie = Items.cookie */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$cookie() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cookie);
    }

    /** A mod assigned {@code cookie}: later reads of it see the mod's object. */
    public static void mcc$set$cookie(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cookie, value);
    }

    /** Item.diamond = Items.diamond */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$diamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond);
    }

    /** A mod assigned {@code diamond}: later reads of it see the mod's object. */
    public static void mcc$set$diamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond, value);
    }

    /** Item.doorIron = Items.iron_door */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$doorIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_door);
    }

    /** A mod assigned {@code doorIron}: later reads of it see the mod's object. */
    public static void mcc$set$doorIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_door, value);
    }

    /** Item.doorWood = Items.wooden_door */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$doorWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_door);
    }

    /** A mod assigned {@code doorWood}: later reads of it see the mod's object. */
    public static void mcc$set$doorWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_door, value);
    }

    /** Item.dyePowder = Items.dye */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$dyePowder() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.dye);
    }

    /** A mod assigned {@code dyePowder}: later reads of it see the mod's object. */
    public static void mcc$set$dyePowder(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.dye, value);
    }

    /** Item.egg = Items.egg */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$egg() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.egg);
    }

    /** A mod assigned {@code egg}: later reads of it see the mod's object. */
    public static void mcc$set$egg(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.egg, value);
    }

    /** Item.emerald = Items.emerald */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$emerald() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.emerald);
    }

    /** A mod assigned {@code emerald}: later reads of it see the mod's object. */
    public static void mcc$set$emerald(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.emerald, value);
    }

    /** Item.emptyMap = Items.map */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemEmptyMap mcc$get$emptyMap() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemEmptyMap.class, legacyconnector.v1_7_10.net.minecraft.init.Items.map);
    }

    /** A mod assigned {@code emptyMap}: later reads of it see the mod's object. */
    public static void mcc$set$emptyMap(legacyconnector.v1_7_10.net.minecraft.item.ItemEmptyMap value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.map, value);
    }

    /** Item.enchantedBook = Items.enchanted_book */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook mcc$get$enchantedBook() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook.class, legacyconnector.v1_7_10.net.minecraft.init.Items.enchanted_book);
    }

    /** A mod assigned {@code enchantedBook}: later reads of it see the mod's object. */
    public static void mcc$set$enchantedBook(legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.enchanted_book, value);
    }

    /** Item.enderPearl = Items.ender_pearl */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$enderPearl() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.ender_pearl);
    }

    /** A mod assigned {@code enderPearl}: later reads of it see the mod's object. */
    public static void mcc$set$enderPearl(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.ender_pearl, value);
    }

    /** Item.expBottle = Items.experience_bottle */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$expBottle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.experience_bottle);
    }

    /** A mod assigned {@code expBottle}: later reads of it see the mod's object. */
    public static void mcc$set$expBottle(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.experience_bottle, value);
    }

    /** Item.eyeOfEnder = Items.ender_eye */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$eyeOfEnder() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.ender_eye);
    }

    /** A mod assigned {@code eyeOfEnder}: later reads of it see the mod's object. */
    public static void mcc$set$eyeOfEnder(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.ender_eye, value);
    }

    /** Item.feather = Items.feather */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$feather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.feather);
    }

    /** A mod assigned {@code feather}: later reads of it see the mod's object. */
    public static void mcc$set$feather(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.feather, value);
    }

    /** Item.fermentedSpiderEye = Items.fermented_spider_eye */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$fermentedSpiderEye() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.fermented_spider_eye);
    }

    /** A mod assigned {@code fermentedSpiderEye}: later reads of it see the mod's object. */
    public static void mcc$set$fermentedSpiderEye(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.fermented_spider_eye, value);
    }

    /** Item.fireballCharge = Items.fire_charge */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$fireballCharge() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.fire_charge);
    }

    /** A mod assigned {@code fireballCharge}: later reads of it see the mod's object. */
    public static void mcc$set$fireballCharge(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.fire_charge, value);
    }

    /** Item.firework = Items.fireworks */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$firework() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.fireworks);
    }

    /** A mod assigned {@code firework}: later reads of it see the mod's object. */
    public static void mcc$set$firework(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.fireworks, value);
    }

    /** Item.fireworkCharge = Items.firework_charge */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$fireworkCharge() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.firework_charge);
    }

    /** A mod assigned {@code fireworkCharge}: later reads of it see the mod's object. */
    public static void mcc$set$fireworkCharge(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.firework_charge, value);
    }

    /** Item.fishCooked = Items.cooked_fished */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$fishCooked() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_fished);
    }

    /** A mod assigned {@code fishCooked}: later reads of it see the mod's object. */
    public static void mcc$set$fishCooked(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_fished, value);
    }

    /** Item.fishRaw = Items.fish */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$fishRaw() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.fish);
    }

    /** A mod assigned {@code fishRaw}: later reads of it see the mod's object. */
    public static void mcc$set$fishRaw(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.fish, value);
    }

    /** Item.fishingRod = Items.fishing_rod */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemFishingRod mcc$get$fishingRod() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemFishingRod.class, legacyconnector.v1_7_10.net.minecraft.init.Items.fishing_rod);
    }

    /** A mod assigned {@code fishingRod}: later reads of it see the mod's object. */
    public static void mcc$set$fishingRod(legacyconnector.v1_7_10.net.minecraft.item.ItemFishingRod value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.fishing_rod, value);
    }

    /** Item.flint = Items.flint */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$flint() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.flint);
    }

    /** A mod assigned {@code flint}: later reads of it see the mod's object. */
    public static void mcc$set$flint(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.flint, value);
    }

    /** Item.flintAndSteel = Items.flint_and_steel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$flintAndSteel() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.flint_and_steel);
    }

    /** A mod assigned {@code flintAndSteel}: later reads of it see the mod's object. */
    public static void mcc$set$flintAndSteel(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.flint_and_steel, value);
    }

    /** Item.flowerPot = Items.flower_pot */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$flowerPot() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.flower_pot);
    }

    /** A mod assigned {@code flowerPot}: later reads of it see the mod's object. */
    public static void mcc$set$flowerPot(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.flower_pot, value);
    }

    /** Item.ghastTear = Items.ghast_tear */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$ghastTear() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.ghast_tear);
    }

    /** A mod assigned {@code ghastTear}: later reads of it see the mod's object. */
    public static void mcc$set$ghastTear(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.ghast_tear, value);
    }

    /** Item.glassBottle = Items.glass_bottle */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$glassBottle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.glass_bottle);
    }

    /** A mod assigned {@code glassBottle}: later reads of it see the mod's object. */
    public static void mcc$set$glassBottle(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.glass_bottle, value);
    }

    /** Item.glowstone = Items.glowstone_dust */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$glowstone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.glowstone_dust);
    }

    /** A mod assigned {@code glowstone}: later reads of it see the mod's object. */
    public static void mcc$set$glowstone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.glowstone_dust, value);
    }

    /** Item.goldNugget = Items.gold_nugget */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$goldNugget() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.gold_nugget);
    }

    /** A mod assigned {@code goldNugget}: later reads of it see the mod's object. */
    public static void mcc$set$goldNugget(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.gold_nugget, value);
    }

    /** Item.goldenCarrot = Items.golden_carrot */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$goldenCarrot() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_carrot);
    }

    /** A mod assigned {@code goldenCarrot}: later reads of it see the mod's object. */
    public static void mcc$set$goldenCarrot(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_carrot, value);
    }

    /** Item.gunpowder = Items.gunpowder */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$gunpowder() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.gunpowder);
    }

    /** A mod assigned {@code gunpowder}: later reads of it see the mod's object. */
    public static void mcc$set$gunpowder(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.gunpowder, value);
    }

    /** Item.helmetChain = Items.chainmail_helmet */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$helmetChain() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_helmet);
    }

    /** A mod assigned {@code helmetChain}: later reads of it see the mod's object. */
    public static void mcc$set$helmetChain(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_helmet, value);
    }

    /** Item.helmetDiamond = Items.diamond_helmet */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$helmetDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_helmet);
    }

    /** A mod assigned {@code helmetDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$helmetDiamond(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_helmet, value);
    }

    /** Item.helmetGold = Items.golden_helmet */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$helmetGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_helmet);
    }

    /** A mod assigned {@code helmetGold}: later reads of it see the mod's object. */
    public static void mcc$set$helmetGold(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_helmet, value);
    }

    /** Item.helmetIron = Items.iron_helmet */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$helmetIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_helmet);
    }

    /** A mod assigned {@code helmetIron}: later reads of it see the mod's object. */
    public static void mcc$set$helmetIron(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_helmet, value);
    }

    /** Item.helmetLeather = Items.leather_helmet */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$helmetLeather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.leather_helmet);
    }

    /** A mod assigned {@code helmetLeather}: later reads of it see the mod's object. */
    public static void mcc$set$helmetLeather(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.leather_helmet, value);
    }

    /** Item.hoeDiamond = Items.diamond_hoe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$hoeDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_hoe);
    }

    /** A mod assigned {@code hoeDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$hoeDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_hoe, value);
    }

    /** Item.hoeGold = Items.golden_hoe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$hoeGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_hoe);
    }

    /** A mod assigned {@code hoeGold}: later reads of it see the mod's object. */
    public static void mcc$set$hoeGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_hoe, value);
    }

    /** Item.hoeIron = Items.iron_hoe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$hoeIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_hoe);
    }

    /** A mod assigned {@code hoeIron}: later reads of it see the mod's object. */
    public static void mcc$set$hoeIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_hoe, value);
    }

    /** Item.hoeStone = Items.stone_hoe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$hoeStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stone_hoe);
    }

    /** A mod assigned {@code hoeStone}: later reads of it see the mod's object. */
    public static void mcc$set$hoeStone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stone_hoe, value);
    }

    /** Item.hoeWood = Items.wooden_hoe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$hoeWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_hoe);
    }

    /** A mod assigned {@code hoeWood}: later reads of it see the mod's object. */
    public static void mcc$set$hoeWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_hoe, value);
    }

    /** Item.horseArmorDiamond = Items.diamond_horse_armor */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$horseArmorDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_horse_armor);
    }

    /** A mod assigned {@code horseArmorDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$horseArmorDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_horse_armor, value);
    }

    /** Item.horseArmorGold = Items.golden_horse_armor */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$horseArmorGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_horse_armor);
    }

    /** A mod assigned {@code horseArmorGold}: later reads of it see the mod's object. */
    public static void mcc$set$horseArmorGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_horse_armor, value);
    }

    /** Item.horseArmorIron = Items.iron_horse_armor */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$horseArmorIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_horse_armor);
    }

    /** A mod assigned {@code horseArmorIron}: later reads of it see the mod's object. */
    public static void mcc$set$horseArmorIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_horse_armor, value);
    }

    /** Item.ingotGold = Items.gold_ingot */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$ingotGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.gold_ingot);
    }

    /** A mod assigned {@code ingotGold}: later reads of it see the mod's object. */
    public static void mcc$set$ingotGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.gold_ingot, value);
    }

    /** Item.ingotIron = Items.iron_ingot */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$ingotIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_ingot);
    }

    /** A mod assigned {@code ingotIron}: later reads of it see the mod's object. */
    public static void mcc$set$ingotIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_ingot, value);
    }

    /** Item.itemFrame = Items.item_frame */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$itemFrame() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.item_frame);
    }

    /** A mod assigned {@code itemFrame}: later reads of it see the mod's object. */
    public static void mcc$set$itemFrame(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.item_frame, value);
    }

    /** Item.leash = Items.lead */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$leash() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.lead);
    }

    /** A mod assigned {@code leash}: later reads of it see the mod's object. */
    public static void mcc$set$leash(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.lead, value);
    }

    /** Item.leather = Items.leather */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$leather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.leather);
    }

    /** A mod assigned {@code leather}: later reads of it see the mod's object. */
    public static void mcc$set$leather(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.leather, value);
    }

    /** Item.legsChain = Items.chainmail_leggings */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$legsChain() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_leggings);
    }

    /** A mod assigned {@code legsChain}: later reads of it see the mod's object. */
    public static void mcc$set$legsChain(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_leggings, value);
    }

    /** Item.legsDiamond = Items.diamond_leggings */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$legsDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_leggings);
    }

    /** A mod assigned {@code legsDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$legsDiamond(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_leggings, value);
    }

    /** Item.legsGold = Items.golden_leggings */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$legsGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_leggings);
    }

    /** A mod assigned {@code legsGold}: later reads of it see the mod's object. */
    public static void mcc$set$legsGold(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_leggings, value);
    }

    /** Item.legsIron = Items.iron_leggings */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$legsIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_leggings);
    }

    /** A mod assigned {@code legsIron}: later reads of it see the mod's object. */
    public static void mcc$set$legsIron(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_leggings, value);
    }

    /** Item.legsLeather = Items.leather_leggings */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$legsLeather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.leather_leggings);
    }

    /** A mod assigned {@code legsLeather}: later reads of it see the mod's object. */
    public static void mcc$set$legsLeather(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.leather_leggings, value);
    }

    /** Item.magmaCream = Items.magma_cream */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$magmaCream() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.magma_cream);
    }

    /** A mod assigned {@code magmaCream}: later reads of it see the mod's object. */
    public static void mcc$set$magmaCream(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.magma_cream, value);
    }

    /** Item.map = Items.filled_map */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemMap mcc$get$map() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemMap.class, legacyconnector.v1_7_10.net.minecraft.init.Items.filled_map);
    }

    /** A mod assigned {@code map}: later reads of it see the mod's object. */
    public static void mcc$set$map(legacyconnector.v1_7_10.net.minecraft.item.ItemMap value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.filled_map, value);
    }

    /** Item.melon = Items.melon */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$melon() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.melon);
    }

    /** A mod assigned {@code melon}: later reads of it see the mod's object. */
    public static void mcc$set$melon(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.melon, value);
    }

    /** Item.melonSeeds = Items.melon_seeds */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$melonSeeds() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.melon_seeds);
    }

    /** A mod assigned {@code melonSeeds}: later reads of it see the mod's object. */
    public static void mcc$set$melonSeeds(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.melon_seeds, value);
    }

    /** Item.minecartCrate = Items.chest_minecart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$minecartCrate() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chest_minecart);
    }

    /** A mod assigned {@code minecartCrate}: later reads of it see the mod's object. */
    public static void mcc$set$minecartCrate(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chest_minecart, value);
    }

    /** Item.minecartEmpty = Items.minecart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$minecartEmpty() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.minecart);
    }

    /** A mod assigned {@code minecartEmpty}: later reads of it see the mod's object. */
    public static void mcc$set$minecartEmpty(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.minecart, value);
    }

    /** Item.minecartHopper = Items.hopper_minecart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$minecartHopper() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.hopper_minecart);
    }

    /** A mod assigned {@code minecartHopper}: later reads of it see the mod's object. */
    public static void mcc$set$minecartHopper(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.hopper_minecart, value);
    }

    /** Item.minecartPowered = Items.furnace_minecart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$minecartPowered() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.furnace_minecart);
    }

    /** A mod assigned {@code minecartPowered}: later reads of it see the mod's object. */
    public static void mcc$set$minecartPowered(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.furnace_minecart, value);
    }

    /** Item.minecartTnt = Items.tnt_minecart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$minecartTnt() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.tnt_minecart);
    }

    /** A mod assigned {@code minecartTnt}: later reads of it see the mod's object. */
    public static void mcc$set$minecartTnt(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.tnt_minecart, value);
    }

    /** Item.monsterPlacer = Items.spawn_egg */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$monsterPlacer() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.spawn_egg);
    }

    /** A mod assigned {@code monsterPlacer}: later reads of it see the mod's object. */
    public static void mcc$set$monsterPlacer(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.spawn_egg, value);
    }

    /** Item.nameTag = Items.name_tag */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$nameTag() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.name_tag);
    }

    /** A mod assigned {@code nameTag}: later reads of it see the mod's object. */
    public static void mcc$set$nameTag(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.name_tag, value);
    }

    /** Item.netherQuartz = Items.quartz */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$netherQuartz() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.quartz);
    }

    /** A mod assigned {@code netherQuartz}: later reads of it see the mod's object. */
    public static void mcc$set$netherQuartz(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.quartz, value);
    }

    /** Item.netherStalkSeeds = Items.nether_wart */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$netherStalkSeeds() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.nether_wart);
    }

    /** A mod assigned {@code netherStalkSeeds}: later reads of it see the mod's object. */
    public static void mcc$set$netherStalkSeeds(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.nether_wart, value);
    }

    /** Item.netherStar = Items.nether_star */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$netherStar() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.nether_star);
    }

    /** A mod assigned {@code netherStar}: later reads of it see the mod's object. */
    public static void mcc$set$netherStar(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.nether_star, value);
    }

    /** Item.netherrackBrick = Items.netherbrick */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$netherrackBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.netherbrick);
    }

    /** A mod assigned {@code netherrackBrick}: later reads of it see the mod's object. */
    public static void mcc$set$netherrackBrick(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.netherbrick, value);
    }

    /** Item.painting = Items.painting */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$painting() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.painting);
    }

    /** A mod assigned {@code painting}: later reads of it see the mod's object. */
    public static void mcc$set$painting(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.painting, value);
    }

    /** Item.paper = Items.paper */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$paper() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.paper);
    }

    /** A mod assigned {@code paper}: later reads of it see the mod's object. */
    public static void mcc$set$paper(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.paper, value);
    }

    /** Item.pickaxeDiamond = Items.diamond_pickaxe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pickaxeDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_pickaxe);
    }

    /** A mod assigned {@code pickaxeDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$pickaxeDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_pickaxe, value);
    }

    /** Item.pickaxeGold = Items.golden_pickaxe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pickaxeGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_pickaxe);
    }

    /** A mod assigned {@code pickaxeGold}: later reads of it see the mod's object. */
    public static void mcc$set$pickaxeGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_pickaxe, value);
    }

    /** Item.pickaxeIron = Items.iron_pickaxe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pickaxeIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_pickaxe);
    }

    /** A mod assigned {@code pickaxeIron}: later reads of it see the mod's object. */
    public static void mcc$set$pickaxeIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_pickaxe, value);
    }

    /** Item.pickaxeStone = Items.stone_pickaxe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pickaxeStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stone_pickaxe);
    }

    /** A mod assigned {@code pickaxeStone}: later reads of it see the mod's object. */
    public static void mcc$set$pickaxeStone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stone_pickaxe, value);
    }

    /** Item.pickaxeWood = Items.wooden_pickaxe */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pickaxeWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_pickaxe);
    }

    /** A mod assigned {@code pickaxeWood}: later reads of it see the mod's object. */
    public static void mcc$set$pickaxeWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_pickaxe, value);
    }

    /** Item.plateChain = Items.chainmail_chestplate */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$plateChain() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_chestplate);
    }

    /** A mod assigned {@code plateChain}: later reads of it see the mod's object. */
    public static void mcc$set$plateChain(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.chainmail_chestplate, value);
    }

    /** Item.plateDiamond = Items.diamond_chestplate */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$plateDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_chestplate);
    }

    /** A mod assigned {@code plateDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$plateDiamond(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_chestplate, value);
    }

    /** Item.plateGold = Items.golden_chestplate */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$plateGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_chestplate);
    }

    /** A mod assigned {@code plateGold}: later reads of it see the mod's object. */
    public static void mcc$set$plateGold(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_chestplate, value);
    }

    /** Item.plateIron = Items.iron_chestplate */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$plateIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_chestplate);
    }

    /** A mod assigned {@code plateIron}: later reads of it see the mod's object. */
    public static void mcc$set$plateIron(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_chestplate, value);
    }

    /** Item.plateLeather = Items.leather_chestplate */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemArmor mcc$get$plateLeather() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.class, legacyconnector.v1_7_10.net.minecraft.init.Items.leather_chestplate);
    }

    /** A mod assigned {@code plateLeather}: later reads of it see the mod's object. */
    public static void mcc$set$plateLeather(legacyconnector.v1_7_10.net.minecraft.item.ItemArmor value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.leather_chestplate, value);
    }

    /** Item.pocketSundial = Items.clock */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pocketSundial() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.clock);
    }

    /** A mod assigned {@code pocketSundial}: later reads of it see the mod's object. */
    public static void mcc$set$pocketSundial(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.clock, value);
    }

    /** Item.poisonousPotato = Items.poisonous_potato */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$poisonousPotato() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.poisonous_potato);
    }

    /** A mod assigned {@code poisonousPotato}: later reads of it see the mod's object. */
    public static void mcc$set$poisonousPotato(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.poisonous_potato, value);
    }

    /** Item.porkCooked = Items.cooked_porkchop */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$porkCooked() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_porkchop);
    }

    /** A mod assigned {@code porkCooked}: later reads of it see the mod's object. */
    public static void mcc$set$porkCooked(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.cooked_porkchop, value);
    }

    /** Item.porkRaw = Items.porkchop */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$porkRaw() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.porkchop);
    }

    /** A mod assigned {@code porkRaw}: later reads of it see the mod's object. */
    public static void mcc$set$porkRaw(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.porkchop, value);
    }

    /** Item.potato = Items.potato */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$potato() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.potato);
    }

    /** A mod assigned {@code potato}: later reads of it see the mod's object. */
    public static void mcc$set$potato(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.potato, value);
    }

    /** Item.potion = Items.potion */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemPotion mcc$get$potion() {
        return Ids.as(legacyconnector.v1_7_10.net.minecraft.item.ItemPotion.class, Ids.vanillaItem("potion"));
    }

    /** Item.pumpkinPie = Items.pumpkin_pie */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pumpkinPie() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.pumpkin_pie);
    }

    /** A mod assigned {@code pumpkinPie}: later reads of it see the mod's object. */
    public static void mcc$set$pumpkinPie(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.pumpkin_pie, value);
    }

    /** Item.pumpkinSeeds = Items.pumpkin_seeds */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$pumpkinSeeds() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.pumpkin_seeds);
    }

    /** A mod assigned {@code pumpkinSeeds}: later reads of it see the mod's object. */
    public static void mcc$set$pumpkinSeeds(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.pumpkin_seeds, value);
    }

    /** Item.record11 = Items.record_11 */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$record11() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_11);
    }

    /** A mod assigned {@code record11}: later reads of it see the mod's object. */
    public static void mcc$set$record11(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_11, value);
    }

    /** Item.record13 = Items.record_13 */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$record13() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_13);
    }

    /** A mod assigned {@code record13}: later reads of it see the mod's object. */
    public static void mcc$set$record13(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_13, value);
    }

    /** Item.recordBlocks = Items.record_blocks */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordBlocks() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_blocks);
    }

    /** A mod assigned {@code recordBlocks}: later reads of it see the mod's object. */
    public static void mcc$set$recordBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_blocks, value);
    }

    /** Item.recordCat = Items.record_cat */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordCat() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_cat);
    }

    /** A mod assigned {@code recordCat}: later reads of it see the mod's object. */
    public static void mcc$set$recordCat(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_cat, value);
    }

    /** Item.recordChirp = Items.record_chirp */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordChirp() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_chirp);
    }

    /** A mod assigned {@code recordChirp}: later reads of it see the mod's object. */
    public static void mcc$set$recordChirp(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_chirp, value);
    }

    /** Item.recordFar = Items.record_far */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordFar() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_far);
    }

    /** A mod assigned {@code recordFar}: later reads of it see the mod's object. */
    public static void mcc$set$recordFar(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_far, value);
    }

    /** Item.recordMall = Items.record_mall */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordMall() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_mall);
    }

    /** A mod assigned {@code recordMall}: later reads of it see the mod's object. */
    public static void mcc$set$recordMall(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_mall, value);
    }

    /** Item.recordMellohi = Items.record_mellohi */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordMellohi() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_mellohi);
    }

    /** A mod assigned {@code recordMellohi}: later reads of it see the mod's object. */
    public static void mcc$set$recordMellohi(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_mellohi, value);
    }

    /** Item.recordStal = Items.record_stal */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordStal() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_stal);
    }

    /** A mod assigned {@code recordStal}: later reads of it see the mod's object. */
    public static void mcc$set$recordStal(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_stal, value);
    }

    /** Item.recordStrad = Items.record_strad */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordStrad() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_strad);
    }

    /** A mod assigned {@code recordStrad}: later reads of it see the mod's object. */
    public static void mcc$set$recordStrad(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_strad, value);
    }

    /** Item.recordWait = Items.record_wait */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordWait() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_wait);
    }

    /** A mod assigned {@code recordWait}: later reads of it see the mod's object. */
    public static void mcc$set$recordWait(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_wait, value);
    }

    /** Item.recordWard = Items.record_ward */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$recordWard() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.record_ward);
    }

    /** A mod assigned {@code recordWard}: later reads of it see the mod's object. */
    public static void mcc$set$recordWard(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.record_ward, value);
    }

    /** Item.redstone = Items.redstone */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$redstone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.redstone);
    }

    /** A mod assigned {@code redstone}: later reads of it see the mod's object. */
    public static void mcc$set$redstone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.redstone, value);
    }

    /** Item.redstoneRepeater = Items.repeater */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$redstoneRepeater() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.repeater);
    }

    /** A mod assigned {@code redstoneRepeater}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneRepeater(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.repeater, value);
    }

    /** Item.reed = Items.reeds */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$reed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.reeds);
    }

    /** A mod assigned {@code reed}: later reads of it see the mod's object. */
    public static void mcc$set$reed(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.reeds, value);
    }

    /** Item.rottenFlesh = Items.rotten_flesh */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$rottenFlesh() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.rotten_flesh);
    }

    /** A mod assigned {@code rottenFlesh}: later reads of it see the mod's object. */
    public static void mcc$set$rottenFlesh(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.rotten_flesh, value);
    }

    /** Item.saddle = Items.saddle */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$saddle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.saddle);
    }

    /** A mod assigned {@code saddle}: later reads of it see the mod's object. */
    public static void mcc$set$saddle(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.saddle, value);
    }

    /** Item.seeds = Items.wheat_seeds */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$seeds() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wheat_seeds);
    }

    /** A mod assigned {@code seeds}: later reads of it see the mod's object. */
    public static void mcc$set$seeds(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wheat_seeds, value);
    }

    /** Item.shears = Items.shears */
    public static legacyconnector.v1_7_10.net.minecraft.item.ItemShears mcc$get$shears() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.ItemShears.class, legacyconnector.v1_7_10.net.minecraft.init.Items.shears);
    }

    /** A mod assigned {@code shears}: later reads of it see the mod's object. */
    public static void mcc$set$shears(legacyconnector.v1_7_10.net.minecraft.item.ItemShears value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.shears, value);
    }

    /** Item.shovelDiamond = Items.diamond_shovel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$shovelDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_shovel);
    }

    /** A mod assigned {@code shovelDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$shovelDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_shovel, value);
    }

    /** Item.shovelGold = Items.golden_shovel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$shovelGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_shovel);
    }

    /** A mod assigned {@code shovelGold}: later reads of it see the mod's object. */
    public static void mcc$set$shovelGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_shovel, value);
    }

    /** Item.shovelIron = Items.iron_shovel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$shovelIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_shovel);
    }

    /** A mod assigned {@code shovelIron}: later reads of it see the mod's object. */
    public static void mcc$set$shovelIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_shovel, value);
    }

    /** Item.shovelStone = Items.stone_shovel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$shovelStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stone_shovel);
    }

    /** A mod assigned {@code shovelStone}: later reads of it see the mod's object. */
    public static void mcc$set$shovelStone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stone_shovel, value);
    }

    /** Item.shovelWood = Items.wooden_shovel */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$shovelWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_shovel);
    }

    /** A mod assigned {@code shovelWood}: later reads of it see the mod's object. */
    public static void mcc$set$shovelWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_shovel, value);
    }

    /** Item.sign = Items.sign */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$sign() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.sign);
    }

    /** A mod assigned {@code sign}: later reads of it see the mod's object. */
    public static void mcc$set$sign(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.sign, value);
    }

    /** Item.silk = Items.string */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$silk() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.string);
    }

    /** A mod assigned {@code silk}: later reads of it see the mod's object. */
    public static void mcc$set$silk(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.string, value);
    }

    /** Item.skull = Items.skull */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$skull() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.skull);
    }

    /** A mod assigned {@code skull}: later reads of it see the mod's object. */
    public static void mcc$set$skull(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.skull, value);
    }

    /** Item.slimeBall = Items.slime_ball */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$slimeBall() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.slime_ball);
    }

    /** A mod assigned {@code slimeBall}: later reads of it see the mod's object. */
    public static void mcc$set$slimeBall(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.slime_ball, value);
    }

    /** Item.snowball = Items.snowball */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$snowball() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.snowball);
    }

    /** A mod assigned {@code snowball}: later reads of it see the mod's object. */
    public static void mcc$set$snowball(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.snowball, value);
    }

    /** Item.speckledMelon = Items.speckled_melon */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$speckledMelon() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.speckled_melon);
    }

    /** A mod assigned {@code speckledMelon}: later reads of it see the mod's object. */
    public static void mcc$set$speckledMelon(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.speckled_melon, value);
    }

    /** Item.spiderEye = Items.spider_eye */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$spiderEye() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.spider_eye);
    }

    /** A mod assigned {@code spiderEye}: later reads of it see the mod's object. */
    public static void mcc$set$spiderEye(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.spider_eye, value);
    }

    /** Item.stick = Items.stick */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$stick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stick);
    }

    /** A mod assigned {@code stick}: later reads of it see the mod's object. */
    public static void mcc$set$stick(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stick, value);
    }

    /** Item.sugar = Items.sugar */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$sugar() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.sugar);
    }

    /** A mod assigned {@code sugar}: later reads of it see the mod's object. */
    public static void mcc$set$sugar(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.sugar, value);
    }

    /** Item.swordDiamond = Items.diamond_sword */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$swordDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_sword);
    }

    /** A mod assigned {@code swordDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$swordDiamond(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.diamond_sword, value);
    }

    /** Item.swordGold = Items.golden_sword */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$swordGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.golden_sword);
    }

    /** A mod assigned {@code swordGold}: later reads of it see the mod's object. */
    public static void mcc$set$swordGold(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.golden_sword, value);
    }

    /** Item.swordIron = Items.iron_sword */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$swordIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.iron_sword);
    }

    /** A mod assigned {@code swordIron}: later reads of it see the mod's object. */
    public static void mcc$set$swordIron(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.iron_sword, value);
    }

    /** Item.swordStone = Items.stone_sword */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$swordStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.stone_sword);
    }

    /** A mod assigned {@code swordStone}: later reads of it see the mod's object. */
    public static void mcc$set$swordStone(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.stone_sword, value);
    }

    /** Item.swordWood = Items.wooden_sword */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$swordWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_sword);
    }

    /** A mod assigned {@code swordWood}: later reads of it see the mod's object. */
    public static void mcc$set$swordWood(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wooden_sword, value);
    }

    /** Item.wheat = Items.wheat */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$wheat() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.wheat);
    }

    /** A mod assigned {@code wheat}: later reads of it see the mod's object. */
    public static void mcc$set$wheat(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.wheat, value);
    }

    /** Item.writableBook = Items.writable_book */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$writableBook() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.writable_book);
    }

    /** A mod assigned {@code writableBook}: later reads of it see the mod's object. */
    public static void mcc$set$writableBook(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.writable_book, value);
    }

    /** Item.writtenBook = Items.written_book */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item mcc$get$writtenBook() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.item.Item.class, legacyconnector.v1_7_10.net.minecraft.init.Items.written_book);
    }

    /** A mod assigned {@code writtenBook}: later reads of it see the mod's object. */
    public static void mcc$set$writtenBook(legacyconnector.v1_7_10.net.minecraft.item.Item value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Items.written_book, value);
    }

    // END GENERATED

    /** 1.6.4 {@code Item.getStatName()}: the localized name the statistics screen shows. */
    public static String getStatName(legacyconnector.v1_7_10.net.minecraft.item.Item self) {
        return legacyconnector.v1_7_10.net.minecraft.util.StatCollector.translateToLocal(self.getUnlocalizedName() + ".name");
    }

    /** 1.4.7 {@code getIconIndex(stack, pass)}: the tile of one render pass, by default the one of the stack's damage. */
    public static int getIconIndex(legacyconnector.v1_7_10.net.minecraft.item.Item self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, int pass) {
        return org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.itemIconIndexFromDamagePass(self, stack.getItemDamage(), pass);
    }

    /**
     * Forge for 1.2.5 to 1.4.7 {@code getIconIndex(stack, pass, player, usingItem, useRemaining)}: the tile while the player holds or uses the item. A mod item
     * that has the method answers itself; the others show {@code getIconIndex(stack)}.
     */
    public static int getIconIndex(legacyconnector.v1_7_10.net.minecraft.item.Item self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, int pass, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_7_10.net.minecraft.item.ItemStack usingItem, int useRemaining) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "getIconIndex", legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, int.class,
                legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, int.class);
        if (own != null) return (Integer) org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, stack, pass, player, usingItem, useRemaining);
        return mcc$super$getIconIndex(self, stack, pass, player, usingItem, useRemaining);
    }

    /** {@code super.getIconIndex(stack, pass, player, usingItem, useRemaining)} of an override: Forge's own answer (the plain form would call the override again). */
    public static int mcc$super$getIconIndex(legacyconnector.v1_7_10.net.minecraft.item.Item self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, int pass,
            legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_7_10.net.minecraft.item.ItemStack usingItem, int useRemaining) {
        return org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.itemIconIndexOfStack(self, stack);
    }
}
