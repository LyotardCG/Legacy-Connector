package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ClassNode;

/** The 1.16.5 rows for removed or reshaped {@code Minecraft}, options, keyboard and screenshot members reach their helpers. */
class ClientCoreRows1165Test implements Opcodes {
    private static final String CLIENT = "org/kylepitcock/legacyconnector/v1_16_5/client/";
    private static final String MC = "net/minecraft/client/Minecraft";
    private static final String TARGET = "com/mojang/blaze3d/pipeline/RenderTarget";

    private static List<String> translated(String source, Consumer<InsnList> body) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/ClientUser";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", "()V", null, null);
        body.accept(m.instructions);
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.owner + "." + f.name + ":" + f.desc);
        }
        return out;
    }

    // cause: screenshot
    @Test
    void screenshotCallsWithTheWindowSizeReachTheHelper() {
        String grab = "(Ljava/io/File;IIL" + TARGET + ";Ljava/util/function/Consumer;)V";
        String take = "(IIL" + TARGET + ";)Lcom/mojang/blaze3d/platform/NativeImage;";
        assertEquals(List.of(CLIENT + "Screenshot1165.grab" + grab, CLIENT + "Screenshot1165.takeScreenshot" + take), translated("1.16.5", l -> {
            l.add(new MethodInsnNode(INVOKESTATIC, "net/minecraft/client/Screenshot", "grab", grab, false));
            l.add(new MethodInsnNode(INVOKESTATIC, "net/minecraft/client/Screenshot", "takeScreenshot", take, false));
        }));
    }
    // end: screenshot

    // cause: ambient
    @Test
    void theAmbientOcclusionLevelIsReadAndWrittenThroughTheOptionHelper() {
        String status = "L" + CLIENT + "AmbientOcclusionStatus1165;";
        assertEquals(List.of(CLIENT + "Options1165.ambientOcclusion(Lnet/minecraft/client/Options;)" + status,
                CLIENT + "Options1165.setAmbientOcclusion(Lnet/minecraft/client/Options;" + status + ")V"), translated("1.16.5", l -> {
            l.add(new FieldInsnNode(GETFIELD, "net/minecraft/client/Options", "ambientOcclusion", status));
            l.add(new FieldInsnNode(PUTFIELD, "net/minecraft/client/Options", "ambientOcclusion", status));
        }));
    }
    // end: ambient

    // cause: keyboard
    @Test
    void theKeyRepeatFlagGoesToTheHelper() {
        String kb = "Lnet/minecraft/client/KeyboardHandler;";
        assertEquals(List.of(CLIENT + "Keyboard1165.sendRepeatsToGui(" + kb + ")Z", CLIENT + "Keyboard1165.setSendRepeatsToGui(" + kb + "Z)V"),
                translated("1.16.5", l -> {
                    l.add(new FieldInsnNode(GETFIELD, "net/minecraft/client/KeyboardHandler", "sendRepeatsToGui", "Z"));
                    l.add(new FieldInsnNode(PUTFIELD, "net/minecraft/client/KeyboardHandler", "sendRepeatsToGui", "Z"));
                }));
    }
    // end: keyboard

    // cause: packsource
    @Test
    void theClientPackSourceGetterReachesTheHelper() {
        // 1.16's ClientPackSource is the layer's DownloadingPackFinder1165 (mc-classes.tsv): the call reaches the row with that return type
        assertEquals(List.of(CLIENT + "ClientPackSource1165.getClientPackSource(L" + MC + ";)L" + CLIENT + "DownloadingPackFinder1165;"),
                translated("1.16.5", l -> l.add(new MethodInsnNode(INVOKEVIRTUAL, MC, "getClientPackSource",
                        "()L" + CLIENT + "DownloadingPackFinder1165;", false))));
    }
    // end: packsource

    // cause: minecraft
    @Test
    void crashReportAndProfilePropertiesReachTheHelper() {
        String fill = "(Lnet/minecraft/client/resources/language/LanguageManager;Ljava/lang/String;Lnet/minecraft/client/Options;Lnet/minecraft/CrashReport;)V";
        assertEquals(List.of(CLIENT + "Minecraft1165.fillReport" + fill,
                CLIENT + "Minecraft1165.getProfileProperties(L" + MC + ";)Lcom/mojang/authlib/properties/PropertyMap;"), translated("1.16.5", l -> {
            l.add(new MethodInsnNode(INVOKESTATIC, MC, "fillReport", fill, false));
            l.add(new MethodInsnNode(INVOKEVIRTUAL, MC, "getProfileProperties", "()Lcom/mojang/authlib/properties/PropertyMap;", false));
        }));
    }
    // end: minecraft

    // cause: font
    @Test
    void selectMainFontReachesTheHelper() {
        assertEquals(List.of(CLIENT + "MainFont1165.selectMainFont(L" + MC + ";Z)V"),
                translated("1.16.5", l -> l.add(new MethodInsnNode(INVOKEVIRTUAL, MC, "selectMainFont", "(Z)V", false))));
    }
    // end: font

    // cause: recipebook
    @Test
    void aClientRecipeBookAskedForARecipeReachesTheHelper() {
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat.contains(Lnet/minecraft/stats/RecipeBook;"
                + "Lnet/minecraft/world/item/crafting/Recipe;)Z"), translated("1.20.1", l -> l.add(new MethodInsnNode(INVOKEVIRTUAL,
                "net/minecraft/client/ClientRecipeBook", "contains", "(Lnet/minecraft/world/item/crafting/Recipe;)Z", false))));
    }
    // end: recipebook
}
