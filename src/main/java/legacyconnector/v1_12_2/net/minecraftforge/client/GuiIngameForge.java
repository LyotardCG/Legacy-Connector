package legacyconnector.v1_12_2.net.minecraftforge.client;

/**
 * Forge's HUD. Its static switches turn HUD elements off (a mod drawing its own hearts clears {@code renderHealth}): a switched-off element's
 * game layer is skipped. {@code left_height}/{@code right_height} are the heights of the rows above the hotbar, reset to 39 every frame;
 * handlers that draw rows of their own add to them.
 */
public class GuiIngameForge extends legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame {
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation ICONS =
            new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("textures/gui/icons.png");
    public static boolean renderVignette = true;
    public static boolean renderHelmet = true;
    public static boolean renderPortal = true;
    public static boolean renderHotbar = true;
    public static boolean renderCrosshairs = true;
    public static boolean renderBossHealth = true;
    public static boolean renderHealth = true;
    public static boolean renderArmor = true;
    public static boolean renderFood = true;
    public static boolean renderHealthMount = true;
    public static boolean renderAir = true;
    public static boolean renderExperiance = true;
    public static boolean renderJumpBar = true;
    public static boolean renderObjective = true;
    public static int left_height = 39;
    public static int right_height = 39;

    public GuiIngameForge(legacyconnector.v1_12_2.net.minecraft.client.Minecraft mc) {
        super(mc);
    }

    /** Forge's HUD, posting its events per element: the modern HUD's layers, for which the layer posts them. */
    @Override
    public void renderGameOverlay(float partialTicks) {
        super.renderGameOverlay(partialTicks);
    }

    public legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution getResolution() {
        return new legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution(null);
    }

    // The elements of Forge's HUD, each with its two events. The game draws its own and asks a mod's HUD in ingameGUI for the ones that class has
    // methods of its own for (HudElements1122); called from there, these draw the game's element above left_height or right_height.

    protected void renderBossHealth() {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.bossHealth();
    }

    public void renderHealth(int width, int height) {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.health();
    }

    protected void renderArmor(int width, int height) {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.armor();
    }

    public void renderFood(int width, int height) {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.food();
    }

    /** The bar and the level. */
    protected void renderExperience(int width, int height) {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.experience();
    }

    /** The name of the item just chosen (1.8's spelling of {@link #renderToolHighlight}). */
    protected void renderToolHightlight(legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution res) {
        renderToolHighlight(res);
    }

    protected void renderToolHighlight(legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution res) {
        org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.toolHighlight();
    }

    /** Draws one element the way this HUD has it. */
    public final void mcc$draw(org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.Element element, legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution res) {
        int width = res.getScaledWidth(), height = res.getScaledHeight();
        rand.setSeed((long) (mcc$get$updateCounter(this) * 312871)); // every frame of a tick alike: rows that shake do so by the tick
        switch (element) {
            case BOSS_HEALTH -> renderBossHealth();
            case HEALTH -> renderHealth(width, height);
            case ARMOR -> renderArmor(width, height);
            case FOOD -> renderFood(width, height);
            case EXPERIENCE -> renderExperience(width, height);
            case TOOL_HIGHLIGHT -> renderToolHightlight(res);
        }
    }
}
