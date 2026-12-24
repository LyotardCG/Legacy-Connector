package org.kylepitcock.legacyconnector.v1_16_5.migrate;

/**
 * 1.16's {@code GlStateManager.TexGen} (1.17 removed fixed-function texture coordinate generation with its shaders): the coordinate a
 * {@code _texGenMode}/{@code _texGenParam} call names; {@link GlFixed1165} keeps the state per coordinate in this order.
 */
public enum TexGen1165 {
    S,
    T,
    R,
    Q
}
