package legacyconnector.v1_12_2.net.minecraft.client.gui;

import com.google.common.base.Predicate;
import com.google.common.primitives.Floats;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings;

/**
 * The settings of a "Customized" world on four pages. The modern game has no such worlds; mods open the screen for world types of their own, whose
 * generators read the settings, and these go to the screen before.
 */
public class GuiCustomizeWorldScreen extends GuiScreen implements GuiSlider.FormatHelper, GuiPageButtonList.GuiResponder {
    private static final int DONE = 300, RANDOMIZE = 301, PREVIOUS = 302, NEXT = 303, DEFAULTS = 304, PRESETS = 305, YES = 306, NO = 307;
    /** The first of the sixteen sliders of page 3 and of their text fields on page 4. */
    private static final int NOISE = 100, NOISE_TEXT = 132, FIXED_BIOME = 162;

    /** What a control sets: a field of the settings with its bounds (none for a switch). */
    private record Setting(String field, float min, float max) {
    }

    private static final Map<Integer, Setting> SETTINGS = new HashMap<>();
    /** Page 1, in its order. */
    private static final int[] BASIC = {160, 148, 150, 151, 152, 153, 210, 211, 154, 149, 157, 155, 158, 156, 159, 161, FIXED_BIOME, 163, 164};
    /** Page 2: per ore the four controls. */
    private static final int[][] ORES = {{165, 166, 167, 168}, {169, 170, 171, 172}, {173, 174, 175, 176}, {177, 178, 179, 180}, {181, 182, 183, 184},
            {185, 186, 187, 189}, {190, 191, 192, 193}, {194, 195, 196, 197}, {198, 199, 200, 201}, {202, 203, 204, 205}, {206, 207, 208, 209}};

    private static void add(int id, String field, float min, float max) {
        SETTINGS.put(id, new Setting(field, min, max));
    }

    static {
        String[] switches = {"useCaves", "useDungeons", "useStrongholds", "useVillages", "useMineShafts", "useTemples", "useRavines", "useWaterLakes", "useLavaLakes"};
        for (int i = 0; i < switches.length; i++) add(148 + i, switches[i], 0, 0);
        add(157, "dungeonChance", 1, 100);
        add(158, "waterLakeChance", 1, 100);
        add(159, "lavaLakeChance", 10, 100);
        add(160, "seaLevel", 1, 255);
        add(161, "useLavaOceans", 0, 0);
        add(FIXED_BIOME, "fixedBiome", -1, 37);
        add(163, "biomeSize", 1, 8);
        add(164, "riverSize", 1, 5);
        add(210, "useMonuments", 0, 0);
        add(211, "useMansions", 0, 0);
        String[] ores = {"dirt", "gravel", "granite", "diorite", "andesite", "coal", "iron", "gold", "redstone", "diamond", "lapis"};
        for (int i = 0; i < ores.length; i++) {
            boolean spread = ores[i].equals("lapis");
            add(ORES[i][0], ores[i] + "Size", 1, 50);
            add(ORES[i][1], ores[i] + "Count", 0, 40);
            add(ORES[i][2], ores[i] + (spread ? "CenterHeight" : "MinHeight"), 0, 255);
            add(ORES[i][3], ores[i] + (spread ? "Spread" : "MaxHeight"), 0, 255);
        }
        Object[][] noise = {{"mainNoiseScaleX", 1F, 5000F}, {"mainNoiseScaleY", 1F, 5000F}, {"mainNoiseScaleZ", 1F, 5000F}, {"depthNoiseScaleX", 1F, 2000F},
                {"depthNoiseScaleZ", 1F, 2000F}, {"depthNoiseScaleExponent", 0.01F, 20F}, {"baseSize", 1F, 25F}, {"coordinateScale", 1F, 6000F},
                {"heightScale", 1F, 6000F}, {"stretchY", 0.01F, 50F}, {"upperLimitScale", 1F, 5000F}, {"lowerLimitScale", 1F, 5000F},
                {"biomeDepthWeight", 1F, 20F}, {"biomeDepthOffset", 0F, 20F}, {"biomeScaleWeight", 1F, 20F}, {"biomeScaleOffset", 0F, 20F}};
        for (int i = 0; i < noise.length; i++) add(NOISE + i, (String) noise[i][0], (float) noise[i][1], (float) noise[i][2]);
    }

    private final GuiCreateWorld parent;
    protected String title = "Customize World Settings";
    protected String subtitle = "Page 1 of 3";
    protected String pageTitle = "Basic Settings";
    protected String[] pageNames = new String[4];
    private GuiPageButtonList list;
    private GuiButton done, randomize, defaults, previousPage, nextPage, confirm, cancel, presets;
    private boolean settingsModified;
    /** The button whose question is on the screen, 0 for none. */
    private int confirmMode;
    /** The click that answered it still has to be let go. */
    private boolean confirmDismissed;
    private final Predicate<String> numberFilter = text -> {
        Float value = Floats.tryParse(text);
        return text.isEmpty() || value != null && Floats.isFinite(value) && value >= 0.0F;
    };
    private final ChunkGeneratorSettings.Factory defaultSettings = new ChunkGeneratorSettings.Factory();
    private ChunkGeneratorSettings.Factory settings;
    private final Random random = new Random();

    public GuiCustomizeWorldScreen(GuiScreen parentIn, String settingsJson) {
        this.parent = (GuiCreateWorld) parentIn;
        loadValues(settingsJson);
    }

    private static String text(String key) {
        return I18n.format("createWorld.customize.custom." + key);
    }

    // ------------------------------------------------------------------ the settings

    public String saveValues() {
        return settings.toString().replace("\n", "");
    }

    public void loadValues(String json) {
        settings = json == null || json.isEmpty() ? new ChunkGeneratorSettings.Factory() : ChunkGeneratorSettings.Factory.jsonToFactory(json);
    }

    static Object mcc$get(ChunkGeneratorSettings.Factory settings, int id) {
        try {
            return ChunkGeneratorSettings.Factory.class.getField(SETTINGS.get(id).field).get(settings);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A number goes into a whole-number setting without its fraction. */
    static void mcc$set(ChunkGeneratorSettings.Factory settings, int id, Object value) {
        Setting setting = SETTINGS.get(id);
        if (setting == null) return;
        try {
            var field = ChunkGeneratorSettings.Factory.class.getField(setting.field);
            boolean wantsSwitch = field.getType() == boolean.class;
            if (wantsSwitch != value instanceof Boolean) return;
            field.set(settings, field.getType() == int.class ? (Object) (int) (float) value : value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private float number(int id) {
        return ((Number) mcc$get(settings, id)).floatValue();
    }

    private void modified() {
        if (!settings.equals(defaultSettings)) setSettingsModified(true);
    }

    private void setSettingsModified(boolean value) {
        settingsModified = value;
        defaults.enabled = value;
    }

    /** A text field of page 4 was changed: the value is brought into the bounds, and the slider of page 3 follows. */
    @Override
    public void setEntryValue(int id, String value) {
        float typed;
        try {
            typed = Float.parseFloat(value);
        } catch (NumberFormatException e) {
            typed = 0.0F;
        }
        int slider = id - NOISE_TEXT + NOISE;
        Setting setting = SETTINGS.get(slider);
        float used = Math.max(setting.min, Math.min(setting.max, typed));
        mcc$set(settings, slider, used);
        if (used != typed && typed != 0.0F) ((GuiTextField) list.getComponent(id)).setText(getFormattedValue(id, used));
        ((GuiSlider) list.getComponent(slider)).setSliderValue(used, false);
        modified();
    }

    @Override
    public void setEntryValue(int id, boolean value) {
        mcc$set(settings, id, value);
        modified();
    }

    @Override
    public void setEntryValue(int id, float value) {
        mcc$set(settings, id, value);
        if (id >= NOISE && id < NOISE + 16 && list.getComponent(id - NOISE + NOISE_TEXT) instanceof GuiTextField field) field.setText(getFormattedValue(id, value));
        modified();
    }

    @Override
    public String getText(int id, String name, float value) {
        return name + ": " + getFormattedValue(id, value);
    }

    /** (With a point whatever the system's language: the original wrote "1,000" on some and could not read it back.) */
    private String getFormattedValue(int id, float value) {
        int noise = id >= NOISE_TEXT && id < NOISE_TEXT + 16 ? id - NOISE_TEXT : id - NOISE;
        if (noise >= 0 && noise < 16) {
            boolean small = noise == 5 || noise == 6 || noise == 9 || noise >= 12;
            return String.format(Locale.ROOT, small ? "%2.3f" : "%5.3f", value);
        }
        if (id != FIXED_BIOME) return String.format(Locale.ROOT, "%d", (int) value);
        if (value < 0.0F) return I18n.format("gui.all");
        // the slider leaves out the biomes of the two other dimensions
        int number = (int) value >= Biome.getIdForBiome(Biomes.HELL) ? (int) value + 2 : (int) value;
        Biome biome = Biome.getBiomeForId(number);
        return biome != null ? biome.getBiomeName() : "?";
    }

    // ------------------------------------------------------------------ the pages

    private GuiPageButtonList.GuiListEntry slider(int id, String caption, boolean firstPage) {
        Setting setting = SETTINGS.get(id);
        return new GuiPageButtonList.GuiSlideEntry(id, text(caption), firstPage, this, setting.min, setting.max, number(id));
    }

    private void createPagedList() {
        List<GuiPageButtonList.GuiListEntry> basic = new ArrayList<>(), ores = new ArrayList<>(), sliders = new ArrayList<>(), fields = new ArrayList<>();
        for (int id : BASIC) {
            String field = SETTINGS.get(id).field;
            basic.add(mcc$get(settings, id) instanceof Boolean on ? new GuiPageButtonList.GuiButtonEntry(id, text(field), true, on) : slider(id, field, true));
        }
        String[] names = {Blocks.DIRT.getLocalizedName(), Blocks.GRAVEL.getLocalizedName(), stone(1), stone(3), stone(5), Blocks.COAL_ORE.getLocalizedName(),
                Blocks.IRON_ORE.getLocalizedName(), Blocks.GOLD_ORE.getLocalizedName(), Blocks.REDSTONE_ORE.getLocalizedName(),
                Blocks.DIAMOND_ORE.getLocalizedName(), Blocks.LAPIS_ORE.getLocalizedName()};
        for (int i = 0; i < ORES.length; i++) {
            boolean spread = i == ORES.length - 1;
            ores.add(new GuiPageButtonList.GuiLabelEntry(416 + i, names[i], false));
            ores.add(null);
            ores.add(slider(ORES[i][0], "size", false));
            ores.add(slider(ORES[i][1], "count", false));
            ores.add(slider(ORES[i][2], spread ? "center" : "minHeight", false));
            ores.add(slider(ORES[i][3], spread ? "spread" : "maxHeight", false));
        }
        for (int i = 0; i < 16; i++) {
            String field = SETTINGS.get(NOISE + i).field;
            sliders.add(slider(NOISE + i, field, false));
            fields.add(new GuiPageButtonList.GuiLabelEntry(400 + i, text(field) + ":", false));
            fields.add(new GuiPageButtonList.EditBoxEntry(NOISE_TEXT + i, getFormattedValue(NOISE + i, number(NOISE + i)), false, numberFilter));
        }
        list = new GuiPageButtonList(mc, width, height, 32, height - 32, 25, this, page(basic), page(ores), page(sliders), page(fields));
        for (int i = 0; i < 4; i++) pageNames[i] = text("page" + i);
        updatePageControls();
    }

    private static String stone(int meta) {
        return new ItemStack(Blocks.STONE, 1, meta).getDisplayName();
    }

    private static GuiPageButtonList.GuiListEntry[] page(List<GuiPageButtonList.GuiListEntry> entries) {
        return entries.toArray(new GuiPageButtonList.GuiListEntry[0]);
    }

    private void updatePageControls() {
        int page = list.getPage(), last = list.getPageCount() - 1;
        previousPage.enabled = page != 0;
        nextPage.enabled = page != last;
        randomize.enabled = page != last;
        subtitle = I18n.format("book.pageIndicator", page + 1, last + 1);
        pageTitle = pageNames[page];
    }

    @Override
    public void initGui() {
        int page = 0, scrolled = 0;
        if (list != null) {
            page = list.getPage();
            scrolled = list.getAmountScrolled();
        }
        title = I18n.format("options.customizeTitle");
        buttonList.clear();
        int middle = width / 2, row = height - 27;
        previousPage = addButton(new GuiButton(PREVIOUS, 20, 5, 80, 20, text("prev")));
        nextPage = addButton(new GuiButton(NEXT, width - 100, 5, 80, 20, text("next")));
        defaults = addButton(new GuiButton(DEFAULTS, middle - 187, row, 90, 20, text("defaults")));
        randomize = addButton(new GuiButton(RANDOMIZE, middle - 92, row, 90, 20, text("randomize")));
        presets = addButton(new GuiButton(PRESETS, middle + 3, row, 90, 20, text("presets")));
        done = addButton(new GuiButton(DONE, middle + 98, row, 90, 20, I18n.format("gui.done")));
        defaults.enabled = settingsModified;
        confirm = addButton(new GuiButton(YES, middle - 55, 160, 50, 20, I18n.format("gui.yes")));
        cancel = addButton(new GuiButton(NO, middle + 5, 160, 50, 20, I18n.format("gui.no")));
        confirm.visible = cancel.visible = confirmMode != 0;
        createPagedList();
        if (page != 0) {
            list.setPage(page);
            list.scrollBy(scrolled);
            updatePageControls();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        if (!button.enabled) return;
        switch (button.id) {
            case DONE -> {
                parent.chunkProviderSettingsJson = settings.toString();
                mc.displayGuiScreen(parent);
            }
            case RANDOMIZE -> {
                for (int i = 0; i < list.getSize(); i++) {
                    randomize(list.getListEntry(i).getComponent1());
                    randomize(list.getListEntry(i).getComponent2());
                }
            }
            case PREVIOUS -> {
                list.previousPage();
                updatePageControls();
            }
            case NEXT -> {
                list.nextPage();
                updatePageControls();
            }
            case DEFAULTS -> {
                if (settingsModified) enterConfirmation(DEFAULTS);
            }
            case PRESETS -> mc.displayGuiScreen(new GuiScreenCustomizePresets(this));
            case YES -> exitConfirmation();
            case NO -> {
                confirmMode = 0;
                exitConfirmation();
            }
            default -> {
            }
        }
    }

    /** Moves a slider about where it stands, throws a switch by chance. */
    private void randomize(Gui component) {
        if (component instanceof GuiSlider slider) {
            float position = slider.getSliderPosition() * (0.75F + random.nextFloat() * 0.5F) + (random.nextFloat() * 0.1F - 0.05F);
            slider.setSliderPosition(Math.max(0.0F, Math.min(1.0F, position)));
        } else if (component instanceof GuiListButton button) {
            button.setValue(random.nextBoolean());
        }
    }

    private void restoreDefaults() {
        settings.setDefaults();
        createPagedList();
        setSettingsModified(false);
    }

    private void enterConfirmation(int what) {
        confirmMode = what;
        setConfirmationControls(true);
    }

    private void exitConfirmation() throws java.io.IOException {
        if (confirmMode == DEFAULTS) restoreDefaults();
        confirmMode = 0;
        confirmDismissed = true;
        setConfirmationControls(false);
    }

    private void setConfirmationControls(boolean asking) {
        confirm.visible = cancel.visible = asking;
        for (GuiButton button : new GuiButton[] {randomize, done, previousPage, nextPage, presets}) button.enabled = !asking;
        defaults.enabled = settingsModified && !asking;
        list.setActive(!asking);
    }

    // ------------------------------------------------------------------ input

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        list.handleMouseInput();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        super.keyTyped(typedChar, keyCode);
        if (confirmMode != 0) return;
        if (keyCode == 200) modifyFocusValue(1.0F); // up
        else if (keyCode == 208) modifyFocusValue(-1.0F); // down
        else list.onKeyPressed(typedChar, keyCode);
    }

    /** One step up or down in the text field in use: a tenth or a hundredth with Shift, ten or a hundred with Control. */
    private void modifyFocusValue(float step) {
        if (!(list.getFocusedControl() instanceof GuiTextField field)) return;
        if (isShiftKeyDown()) step *= isCtrlKeyDown() ? 0.1F * 0.1F : 0.1F;
        else if (isCtrlKeyDown()) step *= isAltKeyDown() ? 100.0F : 10.0F;
        Float value = Floats.tryParse(field.getText());
        if (value == null) return;
        String text = getFormattedValue(field.getId(), value + step);
        field.setText(text);
        setEntryValue(field.getId(), text);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (confirmMode == 0 && !confirmDismissed) list.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (confirmDismissed) confirmDismissed = false;
        else if (confirmMode == 0) list.mouseReleased(mouseX, mouseY, state);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        list.drawScreen(mouseX, mouseY, partialTicks);
        int middle = width / 2;
        drawCenteredString(fontRenderer, title, middle, 2, 0xFFFFFF);
        drawCenteredString(fontRenderer, subtitle, middle, 12, 0xFFFFFF);
        drawCenteredString(fontRenderer, pageTitle, middle, 22, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (confirmMode == 0) return;
        drawRect(0, 0, width, height, 0x80000000);
        drawHorizontalLine(middle - 91, middle + 90, 99, 0xFFE0E0E0);
        drawHorizontalLine(middle - 91, middle + 90, 185, 0xFFA0A0A0);
        drawVerticalLine(middle - 91, 99, 185, 0xFFE0E0E0);
        drawVerticalLine(middle + 90, 99, 185, 0xFFA0A0A0);
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        mc.getTextureManager().bindTexture(OPTIONS_BACKGROUND);
        GlStateManager.color(0.25F, 0.25F, 0.25F, 1.0F);
        drawModalRectWithCustomSizedTexture(middle - 90, 100, 0.0F, 0.0F, 180, 85, 32.0F, 32.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        drawCenteredString(fontRenderer, text("confirmTitle"), middle, 105, 0xFFFFFF);
        drawCenteredString(fontRenderer, text("confirm1"), middle, 125, 0xFFFFFF);
        drawCenteredString(fontRenderer, text("confirm2"), middle, 135, 0xFFFFFF);
        confirm.drawButton(mc, mouseX, mouseY, partialTicks);
        cancel.drawButton(mc, mouseX, mouseY, partialTicks);
    }
}
