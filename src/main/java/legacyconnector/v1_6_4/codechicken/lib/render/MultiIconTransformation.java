package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;

/** The 1.6.4 library's class: u / 2 is the number of the icon. The models made here have that number apart ({@link UV#tex}); the two add up. */
public class MultiIconTransformation extends legacyconnector.v1_7_10.codechicken.lib.render.uv.MultiIconTransformation implements IUVTransformation {
    public MultiIconTransformation(IIcon... icons) {
        super(icons);
    }

    @Override
    public void transform(UV uv) {
        IIcon icon = icons[(((int) uv.u >> 1) + uv.tex) % icons.length];
        uv.u = icon.getInterpolatedU(uv.u % 2 * 16);
        uv.v = icon.getInterpolatedV(uv.v % 2 * 16);
    }

    @Override
    public void apply(UV uv) {
        transform(uv);
    }

    public static CCModel setIconIndex(CCModel model, int index) {
        return setIconIndex(model, 0, model.verts.length, index);
    }

    public static CCModel setIconIndex(CCModel model, int start, int end, int index) {
        for (int i = start; i < end; i++) {
            UV uv = model.verts[i].uv;
            uv.set(uv.u % 2 + index * 2, uv.v % 2, 0);
        }
        return model;
    }
}
