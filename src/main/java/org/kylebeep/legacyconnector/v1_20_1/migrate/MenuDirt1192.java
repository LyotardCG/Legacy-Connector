package org.kylebeep.legacyconnector.v1_20_1.migrate;

/**
 * The three numbers of the dirt that 1.16.5 to 1.19.2 drew behind menus and lists, read in {@code Screen.renderDirtBackground(int)} and
 * {@code AbstractSelectionList.render} of 1.16.5, 1.17.1, 1.18.2 and 1.19.2: the colour 64 of the screen's dirt and of the strips above and below a list, the
 * colour 32 behind a list's rows, and the 32 pixels a tile covers. Mods change them where they stood ({@code @ModifyConstant}: a pack's menu brightness and
 * tile size). 1.21.1's methods hold none of them, so the layer asks a method of its own for them, once per drawing, and those hooks go there
 * ({@code constant} rows of mixin-targets.tsv).
 */
public record MenuDirt1192(int shade, int inner, float tile) {
    /** Every screen and every selection list ({@code ScreenDirt1192Mixin}, {@code ListDirt1192Mixin}). */
    public interface Source {
        MenuDirt1192 legacyconnector$dirt();
    }

    /** What the game drew. */
    public static final MenuDirt1192 GAME = new MenuDirt1192(64, 32, 32.0F);

    public static MenuDirt1192 of(Object drawn) {
        return drawn instanceof Source source ? source.legacyconnector$dirt() : GAME;
    }
}
