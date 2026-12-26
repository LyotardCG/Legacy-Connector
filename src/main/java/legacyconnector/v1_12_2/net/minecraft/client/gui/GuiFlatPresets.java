package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatGeneratorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatLayerInfo;
import legacyconnector.v1_12_2.org.lwjgl.input.Keyboard;

/** The superflat presets and the text to share one by. The list is 1.12.2's: 1.8's eight and the void. */
public class GuiFlatPresets extends GuiScreen {
    private static final List<LayerItem> FLAT_WORLD_PRESETS = new ArrayList<>();

    private final GuiCreateFlatWorld parentScreen;
    private String presetsTitle, presetsShare, listText;
    private ListSlot list;
    private GuiButton btnSelect;
    private GuiTextField export;

    public GuiFlatPresets(GuiCreateFlatWorld parent) {
        this.parentScreen = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        Keyboard.enableRepeatEvents(true);
        presetsTitle = I18n.format("createWorld.customize.presets.title");
        presetsShare = I18n.format("createWorld.customize.presets.share");
        listText = I18n.format("createWorld.customize.presets.list");
        export = new GuiTextField(2, fontRenderer, 50, 40, width - 100, 20);
        export.setMaxStringLength(1230);
        export.setText(parentScreen.getPreset());
        list = new ListSlot();
        btnSelect = addButton(new GuiButton(0, width / 2 - 155, height - 28, 150, 20, I18n.format("createWorld.customize.presets.select")));
        addButton(new GuiButton(1, width / 2 + 5, height - 28, 150, 20, I18n.format("gui.cancel")));
        updateButtonValidity();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        export.updateCursorCounter();
        super.updateScreen();
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        list.handleMouseInput();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        export.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        if (!export.textboxKeyTyped(typedChar, keyCode)) super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        if (button.id == 0 && hasValidSelection()) parentScreen.setPreset(export.getText());
        else if (button.id != 1) return;
        mc.displayGuiScreen(parentScreen);
    }

    public void updateButtonValidity() {
        btnSelect.enabled = hasValidSelection();
    }

    private boolean hasValidSelection() {
        return list.selected >= 0 && list.selected < FLAT_WORLD_PRESETS.size() || export.getText().length() > 1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        list.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRenderer, presetsTitle, width / 2, 8, 0xFFFFFF);
        drawString(fontRenderer, presetsShare, 50, 30, 0xA0A0A0);
        drawString(fontRenderer, listText, 50, 70, 0xA0A0A0);
        export.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** One preset; {@code name} is the key the modern game has its name under, the layers are given from the top. */
    private static void preset(String name, Item icon, int iconMetadata, Biome biome, List<String> features, FlatLayerInfo... layers) {
        FlatGeneratorInfo info = new FlatGeneratorInfo();
        for (int i = layers.length - 1; i >= 0; i--) info.getFlatLayers().add(layers[i]);
        info.setBiome(Biome.getIdForBiome(biome));
        info.updateLayers();
        for (String feature : features) info.getWorldFeatures().put(feature, new HashMap<>());
        FLAT_WORLD_PRESETS.add(new LayerItem(icon, iconMetadata, I18n.format("flat_world_preset.minecraft." + name), info.toString()));
    }

    private static FlatLayerInfo layer(int height, legacyconnector.v1_12_2.net.minecraft.block.Block block) {
        return new FlatLayerInfo(height, block);
    }

    static {
        preset("classic_flat", Item.getItemFromBlock(Blocks.GRASS), 0, Biomes.PLAINS, List.of("village"), layer(1, Blocks.GRASS), layer(2, Blocks.DIRT),
                layer(1, Blocks.BEDROCK));
        preset("tunnelers_dream", Item.getItemFromBlock(Blocks.STONE), 0, Biomes.EXTREME_HILLS,
                List.of("biome_1", "dungeon", "decoration", "stronghold", "mineshaft"), layer(1, Blocks.GRASS), layer(5, Blocks.DIRT), layer(230, Blocks.STONE),
                layer(1, Blocks.BEDROCK));
        preset("water_world", Items.WATER_BUCKET, 0, Biomes.DEEP_OCEAN, List.of("biome_1", "oceanmonument"), layer(90, Blocks.WATER), layer(5, Blocks.SAND),
                layer(5, Blocks.DIRT), layer(5, Blocks.STONE), layer(1, Blocks.BEDROCK));
        preset("overworld", Item.getItemFromBlock(Blocks.TALLGRASS), 1, Biomes.PLAINS,
                List.of("village", "biome_1", "decoration", "stronghold", "mineshaft", "dungeon", "lake", "lava_lake"), layer(1, Blocks.GRASS),
                layer(3, Blocks.DIRT), layer(59, Blocks.STONE), layer(1, Blocks.BEDROCK));
        preset("snowy_kingdom", Item.getItemFromBlock(Blocks.SNOW_LAYER), 0, Biomes.ICE_PLAINS, List.of("village", "biome_1"), layer(1, Blocks.SNOW_LAYER),
                layer(1, Blocks.GRASS), layer(3, Blocks.DIRT), layer(59, Blocks.STONE), layer(1, Blocks.BEDROCK));
        preset("bottomless_pit", Items.FEATHER, 0, Biomes.PLAINS, List.of("village", "biome_1"), layer(1, Blocks.GRASS), layer(3, Blocks.DIRT),
                layer(2, Blocks.COBBLESTONE));
        preset("desert", Item.getItemFromBlock(Blocks.SAND), 0, Biomes.DESERT,
                List.of("village", "biome_1", "decoration", "stronghold", "mineshaft", "dungeon"), layer(8, Blocks.SAND), layer(52, Blocks.SANDSTONE),
                layer(3, Blocks.STONE), layer(1, Blocks.BEDROCK));
        preset("redstone_ready", Items.REDSTONE, 0, Biomes.DESERT, List.of(), layer(52, Blocks.SANDSTONE), layer(3, Blocks.STONE), layer(1, Blocks.BEDROCK));
        preset("the_void", Item.getItemFromBlock(Blocks.BARRIER), 0, Biomes.VOID, List.of("decoration"), layer(1, Blocks.AIR));
    }

    static class LayerItem {
        public Item icon;
        public int iconMetadata;
        public String name;
        public String generatorInfo;

        LayerItem(Item icon, int iconMetadata, String name, String generatorInfo) {
            this.icon = icon;
            this.iconMetadata = iconMetadata;
            this.name = name;
            this.generatorInfo = generatorInfo;
        }
    }

    class ListSlot extends GuiSlot {
        public int selected = -1;

        ListSlot() {
            super(GuiFlatPresets.this.mc, GuiFlatPresets.this.width, GuiFlatPresets.this.height, 80, GuiFlatPresets.this.height - 37, 24);
        }

        @Override
        protected int getSize() {
            return FLAT_WORLD_PRESETS.size();
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
            selected = slotIndex;
            updateButtonValidity();
            export.setText(FLAT_WORLD_PRESETS.get(slotIndex).generatorInfo);
        }

        @Override
        protected boolean isSelected(int slotIndex) {
            return slotIndex == selected;
        }

        @Override
        protected void drawBackground() {
        }

        @Override
        protected void drawSlot(int slotIndex, int xPos, int yPos, int heightIn, int mouseXIn, int mouseYIn, float partialTicks) {
            LayerItem preset = FLAT_WORLD_PRESETS.get(slotIndex);
            GuiCreateFlatWorld.mcc$drawSlot(GuiFlatPresets.this, new ItemStack(preset.icon, 1, preset.icon.getHasSubtypes() ? preset.iconMetadata : 0), xPos, yPos);
            GuiFlatPresets.this.fontRenderer.drawString(preset.name, xPos + 23, yPos + 6, 0xFFFFFF);
        }
    }
}
