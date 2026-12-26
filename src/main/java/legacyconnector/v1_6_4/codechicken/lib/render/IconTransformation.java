package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;

/** The 1.6.4 library's class: coordinates count in steps of two, so that a block's side is part of them ({@link MultiIconTransformation}). */
public class IconTransformation extends legacyconnector.v1_7_10.codechicken.lib.render.uv.IconTransformation implements IUVTransformation {
    public IconTransformation(IIcon icon) {
        super(icon);
    }

    @Override
    public void transform(UV uv) {
        uv.u = icon.getInterpolatedU(uv.u % 2 * 16);
        uv.v = icon.getInterpolatedV(uv.v % 2 * 16);
    }

    @Override
    public void apply(UV uv) {
        transform(uv);
    }
}
