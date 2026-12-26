package legacyconnector.v1_6_4.net.minecraft.src.forge;

/** Forge 1.x's item renderer (Minecraft 1.0 and 1.1): draws the item as a block, in a slot, in the hand and on the ground. {@link MinecraftForgeClient#registerCustomItemRenderer} adapts it. */
public interface ICustomItemRenderer {
    void renderInventory(legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks renderer, int itemId, int metadata);
}
