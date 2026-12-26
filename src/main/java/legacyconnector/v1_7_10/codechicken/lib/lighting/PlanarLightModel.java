package legacyconnector.v1_7_10.codechicken.lib.lighting;

import legacyconnector.v1_7_10.codechicken.lib.colour.ColourRGBA;
import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;

/** A light model for faces along the axes: one colour (0xRRGGBBAA) per side. */
public class PlanarLightModel implements CCRenderState.IVertexOperation {
    public static PlanarLightModel standardLightModel = LightModel.standardLightModel.reducePlanar();

    public int[] colours;

    public PlanarLightModel(int[] colours) {
        this.colours = colours;
    }

    @Override
    public boolean load() {
        if (!CCRenderState.computeLighting) return false;
        CCRenderState.pipeline.addDependency(CCRenderState.sideAttrib);
        CCRenderState.pipeline.addDependency(CCRenderState.colourAttrib);
        return true;
    }

    @Override
    public void operate() {
        if (CCRenderState.side >= 0) CCRenderState.setColour(ColourRGBA.multiply(CCRenderState.colour, colours[CCRenderState.side]));
    }

    @Override
    public int operationID() {
        return LightModel.operationIndex;
    }
}
