package legacyconnector.v1_12_2.net.minecraft.item;

public class ItemFood extends Item {
    public final int itemUseDuration = 32;
    private final int healAmount;
    private final float saturationModifier;
    private final boolean isWolfsFavoriteMeat;
    private boolean alwaysEdible;

    public ItemFood(int amount, float saturation, boolean isWolfFood) {
        this.healAmount = amount;
        this.saturationModifier = saturation;
        this.isWolfsFavoriteMeat = isWolfFood;
        // 1.12 put it in this tab unless the mod chose another
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.FOOD);
    }

    public ItemFood(int amount, boolean isWolfFood) {
        this(amount, 0.6F, isWolfFood);
    }

    public int getHealAmount(ItemStack stack) {
        return healAmount;
    }

    public float getSaturationModifier(ItemStack stack) {
        return saturationModifier;
    }

    /** Constructor defaults, available before a subclass's other registrations are initialized. */
    public final int mcc$rawHealAmount() { return healAmount; }

    public final float mcc$rawSaturationModifier() { return saturationModifier; }

    public boolean isWolfsFavoriteMeat() {
        return isWolfsFavoriteMeat;
    }

    public ItemFood setAlwaysEdible() {
        this.alwaysEdible = true;
        return this;
    }

    public boolean mcc$alwaysEdible() {
        return alwaysEdible;
    }

    private legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect potionId;
    private float potionEffectProbability;

    /** An effect eating gives, with a chance (rotten flesh's hunger). */
    /** 1.8: the effect by potion id, its duration in seconds (1.8's onFoodEaten multiplied it by 20) and amplifier. */
    public ItemFood setPotionEffect(int potionId, int seconds, int amplifier, float probability) {
        legacyconnector.v1_12_2.net.minecraft.potion.Potion potion = legacyconnector.v1_12_2.net.minecraft.potion.Potion.getPotionById(potionId);
        if (potion == null) return this;
        return setPotionEffect(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(potion, seconds * 20, amplifier), probability);
    }

    public ItemFood setPotionEffect(legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect effect, float probability) {
        this.potionId = effect;
        this.potionEffectProbability = probability;
        return this;
    }

    public legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect mcc$potionEffect() {
        return potionId;
    }

    public float mcc$potionEffectProbability() {
        return potionEffectProbability;
    }

    /** After eating (the modern food component gave hunger, saturation and the potion effect): mods add their own effects. */
    protected void onFoodEaten(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World world,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
    }

    public void mcc$onFoodEaten(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World world,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        onFoodEaten(stack, world, player);
    }

    /**
     * 1.12's ItemFood.onItemRightClick: starts eating when the player can (always-edible food at any hunger). The modern food component eats on
     * its own, but only while the item has no legacy onItemRightClick: a subclass that overrides it (TF2 Stuff's Sandvich and Dalokohs Bar, which
     * call super and add a cooldown) replaces the modern use, so the super call has to do what 1.12's did or nothing is ever eaten.
     */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (player.canEat(alwaysEdible)) {
            player.setActiveHand(hand);
            return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS, held);
        }
        return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.FAIL, held);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return itemUseDuration;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.EAT;
    }
}
