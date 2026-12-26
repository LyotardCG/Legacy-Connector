package org.kylebeep.legacyconnector.v1_14_4.migrate;

/** 1.14's {@code GlStateManager.CullFace} (1.15 removed it; forward/1.14.4/mc-classes.tsv maps the class here, {@link Gl1144#cullFace(CullFace1144)}). */
public enum CullFace1144 {
    FRONT(1028), BACK(1029), FRONT_AND_BACK(1032);

    public final int value;

    CullFace1144(int value) {
        this.value = value;
    }
}
