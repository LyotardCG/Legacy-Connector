package org.kylebeep.legacyconnector.v1_13_2.migrate;

/** 1.13's {@code OpenGlHelper} fields (1.14 dropped them or made them {@code GLX}'s), by SRG id, answered for the OpenGL 3.2 core context of 1.21.1. */
public final class Glx1132 {
    private Glx1132() {}

    /** A GL number the class chose between core and ARB at start-up: both are the same. */
    public static int number(String field) {
        return switch (field) {
            case "field_77478_a" -> 33984;
            case "field_176096_r" -> 33986;
            case "field_176095_s" -> 34160;
            case "field_176094_t" -> 34165;
            case "field_176093_u" -> 34167;
            case "field_176092_v" -> 34166;
            case "field_176091_w" -> 34168;
            case "field_176099_x" -> 34161;
            case "field_176098_y" -> 34176;
            case "field_176097_z" -> 34177;
            case "field_176080_A" -> 34178;
            case "field_176081_B" -> 34192;
            case "field_176082_C" -> 34193;
            case "field_176076_D" -> 34194;
            case "field_176077_E" -> 34162;
            case "field_176078_F" -> 34184;
            case "field_176079_G" -> 34185;
            case "field_176084_H" -> 34186;
            case "field_176085_I" -> 34200;
            case "field_176086_J" -> 34201;
            case "field_176087_K" -> 34202;
            case "field_153198_e" -> 36160;
            case "field_153199_f" -> 36161;
            case "field_153200_g" -> 36064;
            case "field_153201_h" -> 36096;
            case "field_153202_i" -> 36053;
            case "field_153203_j" -> 36054;
            case "field_153204_k" -> 36055;
            case "field_153205_l" -> 36059;
            case "field_153206_m" -> 36060;
            case "field_153207_o" -> 35714;
            case "field_153208_p" -> 35713;
            case "field_153209_q" -> 35633;
            case "field_153210_r" -> 35632;
            case "field_148826_e" -> 35044;
            case "field_176089_P" -> 34962;
            default -> throw new IllegalArgumentException("not a 1.13 GL number: " + field);
        };
    }

    /** What the card can do: everything that is core, and none of the ARB or EXT paths; no vendor's workaround. */
    public static boolean flag(String field) {
        return switch (field) {
            case "field_148823_f", "field_153213_x", "field_148828_i", "field_148827_a", "field_148824_g", "field_176083_O" -> true;
            default -> false;
        };
    }
}
