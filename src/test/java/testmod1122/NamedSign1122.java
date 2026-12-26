package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;

/** A mod's named tile entity, and a renderer that leaves the name plate to the class it extends. */
public final class NamedSign1122 {
    public static class Tile extends TileEntity {
        @Override public ITextComponent getDisplayName() { return new TextComponentString("Mine"); }
    }

    public static class Renderer extends TileEntitySpecialRenderer<Tile> {
        public final List<String> log = new ArrayList<>();
        @Override public void setLightmapDisabled(boolean disabled) { log.add("dark " + disabled); }
        @Override public void drawNameplate(Tile te, String text, double x, double y, double z, int maxDistance) { log.add(text + " " + maxDistance); }
    }

    private NamedSign1122() { }
}
