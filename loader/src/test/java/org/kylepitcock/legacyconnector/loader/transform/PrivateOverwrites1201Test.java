package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.HostIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Private overwrites of a mixin: widened over a 1.21.1 method, given the row's access over a method the layer's own mixin puts back (E row). */
class PrivateOverwrites1201Test {

    private static final String LAYER = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
    /** 1.18.2 renderModel, put back by the layer (E row of forward/1.20.1/mixin-targets.tsv). */
    private static final String PUT_BACK = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZLnet/minecraft/client/model/Model;"
            + "FFFLnet/minecraft/resources/ResourceLocation;)V";
    /** FilePackResources.getOrCreateZipFile, put back public (E row) though 1.20.1's was private. */
    private static final String PACK = "net/minecraft/server/packs/FilePackResources";
    private static final String ZIP = "()Ljava/util/zip/ZipFile;";
    /** A descriptor the index below calls a real 1.21.1 method of the class. */
    private static final String REAL = "(Lcom/mojang/blaze3d/vertex/PoseStack;)V";

    @Test
    void anOverwriteOfAPublicPutBackIsMadePublic() {
        ClassNode node = mixin("getOrCreateZipFile", ZIP);
        assertEquals(1, Mixin1201.widenPrivateOverwrites(node, List.of(PACK), INDEX));
        assertEquals(Opcodes.ACC_PUBLIC, node.methods.get(0).access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC));
    }

    private static ClassNode mixin(String name, String desc) {
        ClassNode node = new ClassNode();
        node.name = "example/mixin/ArmorLayerMixin";
        node.methods = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, name, desc, null, null);
        m.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        node.methods.add(m);
        return node;
    }

    private static final HostIndex INDEX = new HostIndex() {
        @Override
        public boolean hasClass(String owner) {
            return LAYER.equals(owner) || PACK.equals(owner);
        }

        @Override
        public Lookup methods(String owner, String name) {
            if (PACK.equals(owner)) return new Lookup(new ArrayList<>(List.of(ZIP)), new ArrayList<>(List.of(ZIP)), true);
            if (!LAYER.equals(owner)) return null;
            List<String> declared = new ArrayList<>(List.of(REAL, PUT_BACK));
            return new Lookup(declared, declared, true);
        }

        @Override
        public Boolean isStatic(String owner, String name, String desc) {
            return null;
        }

        @Override
        public Boolean hasField(String owner, String name) {
            return null;
        }
    };

    @Test
    void anOverwriteOfAMethodTheLayerPutsBackStaysPrivate() {
        ClassNode node = mixin("renderModel", PUT_BACK);
        assertEquals(0, Mixin1201.widenPrivateOverwrites(node, List.of(LAYER), INDEX));
        assertEquals(Opcodes.ACC_PRIVATE, node.methods.get(0).access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC));
    }

    @Test
    void anOverwriteOfA1211MethodIsWidened() {
        ClassNode node = mixin("renderModel", REAL);
        assertEquals(1, Mixin1201.widenPrivateOverwrites(node, List.of(LAYER), INDEX));
        assertEquals(Opcodes.ACC_PUBLIC, node.methods.get(0).access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC));
    }

    /** Forge 36-40's public static ItemBlockRenderTypes.canRenderInLayer, put back private (E row). */
    private static final String RENDER_TYPES = "net/minecraft/client/renderer/ItemBlockRenderTypes";
    private static final String CAN_RENDER = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/RenderType;)Z";

    private static ClassNode shadowing(String name, String desc, int access) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/RenderTypesMixin";
        node.methods = new ArrayList<>();
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        node.methods.add(m);
        return node;
    }

    @Test
    void aPublicShadowOfAPrivatePutBackTakesItsAccess() {
        ClassNode node = shadowing("canRenderInLayer", CAN_RENDER, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC);
        assertEquals(1, Mixin1201.narrowShadowsOfPutBacks(node, List.of(RENDER_TYPES)));
        assertEquals(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, node.methods.get(0).access);
    }

    @Test
    void shadowsOfOtherMethodsAndNarrowerShadowsAreLeftAlone() {
        ClassNode other = shadowing("getChunkRenderType", CAN_RENDER, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC);
        assertEquals(0, Mixin1201.narrowShadowsOfPutBacks(other, List.of(RENDER_TYPES)));
        ClassNode narrow = shadowing("getOrCreateZipFile", ZIP, Opcodes.ACC_PRIVATE);
        assertEquals(0, Mixin1201.narrowShadowsOfPutBacks(narrow, List.of(PACK)));
    }
}
