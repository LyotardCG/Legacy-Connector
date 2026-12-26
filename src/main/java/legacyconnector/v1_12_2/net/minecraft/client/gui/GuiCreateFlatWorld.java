package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatGeneratorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatLayerInfo;

/** The superflat settings behind "Customize": the layers, top first. Mods open it for world types of their own; the settings go to the screen before. */
public class GuiCreateFlatWorld extends GuiScreen {
    private static final int DONE = 0, CANCEL = 1, ADD = 2, EDIT = 3, REMOVE = 4, PRESETS = 5;

    private final GuiCreateWorld createWorldGui;
    private FlatGeneratorInfo generatorInfo = FlatGeneratorInfo.getDefaultFlatGenerator();
    private String flatWorldTitle, materialText, heightText;
    private Details createFlatWorldListSlotGui;
    private GuiButton addLayerButton, editLayerButton, removeLayerButton;

    public GuiCreateFlatWorld(GuiCreateWorld createWorldGuiIn, String preset) {
        this.createWorldGui = createWorldGuiIn;
        setPreset(preset);
    }

    public String getPreset() {
        return generatorInfo.toString();
    }

    public void setPreset(String preset) {
        generatorInfo = FlatGeneratorInfo.createFlatGeneratorFromString(preset);
    }

    private static String text(String key) {
        return I18n.format("createWorld.customize." + key);
    }

    @Override
    public void initGui() {
        buttonList.clear();
        flatWorldTitle = text("flat.title");
        materialText = text("flat.tile");
        heightText = text("flat.height");
        createFlatWorldListSlotGui = new Details();
        int middle = width / 2, upper = height - 52, lower = height - 28;
        // the game never made the first two work, and hid them; mods of the time do find them in the list
        addLayerButton = addButton(new GuiButton(ADD, middle - 154, upper, 100, 20, text("flat.addLayer") + " (NYI)"));
        editLayerButton = addButton(new GuiButton(EDIT, middle - 50, upper, 100, 20, text("flat.editLayer") + " (NYI)"));
        removeLayerButton = addButton(new GuiButton(REMOVE, middle - 155, upper, 150, 20, text("flat.removeLayer")));
        addButton(new GuiButton(DONE, middle - 155, lower, 150, 20, I18n.format("gui.done")));
        addButton(new GuiButton(PRESETS, middle + 5, upper, 150, 20, text("presets")));
        addButton(new GuiButton(CANCEL, middle + 5, lower, 150, 20, I18n.format("gui.cancel")));
        addLayerButton.visible = editLayerButton.visible = false;
        layersChanged();
    }

    private void layersChanged() {
        generatorInfo.updateLayers();
        onLayersChanged();
    }

    /** Sets the buttons for the layer chosen. */
    public void onLayersChanged() {
        removeLayerButton.enabled = hasSelectedLayer();
        addLayerButton.enabled = editLayerButton.enabled = false;
    }

    private boolean hasSelectedLayer() {
        int selected = createFlatWorldListSlotGui.selectedLayer;
        return selected >= 0 && selected < generatorInfo.getFlatLayers().size();
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        createFlatWorldListSlotGui.handleMouseInput();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        switch (button.id) {
            case DONE -> {
                createWorldGui.chunkProviderSettingsJson = getPreset();
                mc.displayGuiScreen(createWorldGui);
            }
            case CANCEL -> mc.displayGuiScreen(createWorldGui);
            case PRESETS -> mc.displayGuiScreen(new GuiFlatPresets(this));
            case REMOVE -> {
                if (hasSelectedLayer()) {
                    var layers = generatorInfo.getFlatLayers();
                    int selected = createFlatWorldListSlotGui.selectedLayer;
                    layers.remove(layers.size() - 1 - selected);
                    createFlatWorldListSlotGui.selectedLayer = Math.min(selected, layers.size() - 1);
                }
            }
            default -> {
            }
        }
        layersChanged();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        createFlatWorldListSlotGui.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRenderer, flatWorldTitle, width / 2, 8, 0xFFFFFF);
        int left = width / 2 - 108;
        drawString(fontRenderer, materialText, left, 32, 0xFFFFFF);
        drawString(fontRenderer, heightText, left + 215 - fontRenderer.getStringWidth(heightText), 32, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** An item in a slot, as this screen and the presets show it. */
    static void mcc$drawSlot(GuiScreen screen, ItemStack stack, int x, int y) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        screen.mc.getTextureManager().bindTexture(Gui.STAT_ICONS);
        drawModalRectWithCustomSizedTexture(x + 1, y + 1, 0.0F, 0.0F, 18, 18, 128.0F, 128.0F);
        if (stack.isEmpty()) return;
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        screen.itemRender.renderItemIntoGUI(stack, x + 2, y + 2);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
    }

    class Details extends GuiSlot {
        public int selectedLayer = -1;

        Details() {
            super(GuiCreateFlatWorld.this.mc, GuiCreateFlatWorld.this.width, GuiCreateFlatWorld.this.height, 43, GuiCreateFlatWorld.this.height - 60, 24);
        }

        @Override
        protected int getSize() {
            return generatorInfo.getFlatLayers().size();
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
            selectedLayer = slotIndex;
            onLayersChanged();
        }

        @Override
        protected boolean isSelected(int slotIndex) {
            return slotIndex == selectedLayer;
        }

        @Override
        protected void drawBackground() {
        }

        /** The item that stands for a block; a liquid's is its bucket. */
        private Item item(Block block) {
            Item item = Item.getItemFromBlock(block);
            if (item != null && item != Items.AIR) return item;
            if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) return Items.WATER_BUCKET;
            if (block == Blocks.LAVA || block == Blocks.FLOWING_LAVA) return Items.LAVA_BUCKET;
            return Items.AIR;
        }

        @Override
        protected void drawSlot(int slotIndex, int xPos, int yPos, int heightIn, int mouseXIn, int mouseYIn, float partialTicks) {
            int last = getSize() - 1;
            FlatLayerInfo layer = generatorInfo.getFlatLayers().get(last - slotIndex);
            IBlockState state = layer.getLayerMaterial();
            Item item = item(state.getBlock());
            ItemStack stack = new ItemStack(item, 1, item.getHasSubtypes() ? state.getBlock().getMetaFromState(state) : 0);
            mcc$drawSlot(GuiCreateFlatWorld.this, stack, xPos, yPos);
            GuiCreateFlatWorld.this.fontRenderer.drawString(item.getItemStackDisplayName(stack), xPos + 23, yPos + 3, 0xFFFFFF);
            String place = slotIndex == 0 ? ".top" : slotIndex == last ? ".bottom" : "";
            String count = I18n.format("createWorld.customize.flat.layer" + place, layer.getLayerCount());
            GuiCreateFlatWorld.this.fontRenderer.drawString(count, xPos + 215 - GuiCreateFlatWorld.this.fontRenderer.getStringWidth(count), yPos + 3, 0xFFFFFF);
        }

        @Override
        protected int getScrollBarX() {
            return width - 70;
        }
    }
}
