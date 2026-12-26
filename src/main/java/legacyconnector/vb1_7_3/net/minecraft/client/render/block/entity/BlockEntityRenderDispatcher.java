package legacyconnector.vb1_7_3.net.minecraft.client.render.block.entity;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.SignBlockEntity;
import org.kylebeep.legacyconnector.vb1_7_3.ContentB173;

/**
 * Beta 1.7.3 {@code TileEntityRenderer} ({@code ll}): its {@link #renderers} map (field #0, which mods reach through
 * {@code ModLoader.getPrivateValue(ll.class, ll.a, 0)}) and its single {@link #INSTANCE}. A renderer put into the map is registered the way
 * {@code ModLoader.RegisterTileEntity(class, id, renderer)} registers one; the client renderer bridge draws it. {@link #render} is what a
 * mod's own renderer calls to draw a tile that stands nowhere in the world (the chests and signs a flying ship carries).
 */
public class BlockEntityRenderDispatcher {
    @SuppressWarnings({"rawtypes"})
    public java.util.Map renderers = new java.util.HashMap<Object, Object>() {
        @Override
        public Object put(Object type, Object renderer) {
            if (type instanceof Class<?> c && renderer instanceof BlockEntityRenderer r) ContentB173.registerTileEntityRenderer(c, r);
            return super.put(type, renderer);
        }
    };
    public static BlockEntityRenderDispatcher INSTANCE = new BlockEntityRenderDispatcher();
    /**
     * The game's own sign renderer. It is not in {@link #renderers}: what is there is drawn instead of the native sign, and the signs that
     * stand in the world stay native. Beta's two other own renderers are left out: a spawner's spinning mob (the native spawner draws its
     * own) and the moving piston's block (the native piston has no Beta tile).
     */
    private BlockEntityRenderer signs;

    /** The renderer registered for the class or its nearest superclass, null when there is none. */
    public BlockEntityRenderer getRenderer(Class<?> type) {
        for (Class<?> c = type; c != null && BlockEntity.class.isAssignableFrom(c); c = c.getSuperclass()) {
            if (renderers.get(c) instanceof BlockEntityRenderer own) return own;
            if (ContentB173.tileEntityRenderer(c) instanceof BlockEntityRenderer registered) {
                if (registered.dispatcher == null) registered.setDispatcher(this);
                return registered;
            }
            if (c == SignBlockEntity.class) {
                if (signs == null) {
                    signs = new SignBlockEntityRenderer();
                    signs.setDispatcher(this);
                }
                return signs;
            }
        }
        return null;
    }

    public BlockEntityRenderer getRenderer(BlockEntity tile) {
        return tile == null ? null : getRenderer(tile.getClass());
    }

    public boolean hasRenderer(BlockEntity tile) {
        return getRenderer(tile) != null;
    }

    public void render(BlockEntity tile, double x, double y, double z, float partialTicks) {
        BlockEntityRenderer renderer = getRenderer(tile);
        if (renderer != null) renderer.render(tile, x, y, z, partialTicks);
    }

    public legacyconnector.vb1_7_3.net.minecraft.client.font.TextRenderer getTextRenderer() {
        return legacyconnector.vb1_7_3.net.minecraft.client.font.TextRenderer.mcc$instance();
    }
}
