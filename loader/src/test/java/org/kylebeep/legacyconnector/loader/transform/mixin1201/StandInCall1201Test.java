package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * T rows: 1.16's {@code DataPackRegistries.loadResources} handed the data packs to {@code resourceManager.reload(..)}, a call 1.21.1 no longer makes;
 * the stand-in ServerResources1165 makes it as a static call with the same arguments. A {@code @ModifyArg} on the pack list (a 1.16 mod adding its
 * own data packs) follows the call there; a {@code @Redirect}, whose handler takes the old receiver, cannot.
 */
class StandInCall1201Test {
    private static final String OLD = "Lnet/minecraft/server/packs/resources/ReloadableResourceManager;reload(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;"
            + "Ljava/util/List;Ljava/util/concurrent/CompletableFuture;)Ljava/util/concurrent/CompletableFuture;";
    private static final String STAND_IN = "org/kylebeep/legacyconnector/v1_16_5/migrate/ServerResources1165";
    private static final HostIndex HOST = new HostIndex() {
        public boolean hasClass(String owner) { return owner.startsWith("net/minecraft/"); }
        public Lookup methods(String owner, String name) { return null; }
        public Boolean isStatic(String owner, String name, String desc) { return null; }
        public Boolean hasField(String owner, String name) { return null; }
    };

    private static AnnotationNode injector(String desc, AnnotationNode at) {
        AnnotationNode a = new AnnotationNode(desc);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("loadResources")), "at", at));
        return a;
    }

    private static AnnotationNode at() {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        a.values = new ArrayList<>(List.of("value", "INVOKE", "target", OLD));
        return a;
    }

    private static Object target(AnnotationNode at) {
        for (int i = 0; i + 1 < at.values.size(); i += 2) if ("target".equals(at.values.get(i))) return at.values.get(i + 1);
        return null;
    }

    @Test
    void theRowNamesTheStandInsStaticCopy() {
        String desc = OLD.substring(OLD.indexOf('('));
        assertEquals("L" + STAND_IN + ";reload" + desc,
                TargetRemap.standInCall("net/minecraft/server/packs/resources/ReloadableResourceManager", "reload", desc));
        assertNull(TargetRemap.standInCall("net/minecraft/server/packs/resources/ReloadableResourceManager", "createReload", desc));
    }

    @Test
    void aModifyArgOnThePackListFollowsTheCallToTheStandIn() {
        AnnotationNode at = at();
        AnnotationNode modifyArg = injector("Lorg/spongepowered/asm/mixin/injection/ModifyArg;", at);
        MethodNode handler = new MethodNode(0x8, "resourcePackList", "(Ljava/util/List;)Ljava/util/List;", null, null);
        assertTrue(InjectionRepair.atProof(modifyArg, handler, "test", HOST, new InjectionRepair.Counts(), List.of(STAND_IN)));
        assertEquals("L" + STAND_IN + ";reload" + OLD.substring(OLD.indexOf('(')), target(at));
    }

    @Test
    void aRedirectWhichTakesTheReceiverStaysOnTheOldCall() {
        AnnotationNode at = at();
        AnnotationNode redirect = injector("Lorg/spongepowered/asm/mixin/injection/Redirect;", at);
        MethodNode handler = new MethodNode(0, "reload", "(Lnet/minecraft/server/packs/resources/ReloadableResourceManager;Ljava/util/concurrent/Executor;"
                + "Ljava/util/concurrent/Executor;Ljava/util/List;Ljava/util/concurrent/CompletableFuture;)Ljava/util/concurrent/CompletableFuture;", null, null);
        InjectionRepair.atProof(redirect, handler, "test", HOST, new InjectionRepair.Counts(), List.of(STAND_IN));
        assertEquals(OLD, target(at));
    }

    /** The mixin's only target is the stand-in, a layer class the 1.21.1 index does not know: the call is still followed. */
    @Test
    void aMixinOnTheStandInAloneHasItsCallMoved() {
        AnnotationNode at = at();
        AnnotationNode modifyArg = injector("Lorg/spongepowered/asm/mixin/injection/ModifyArg;", at);
        MethodNode handler = new MethodNode(0x8, "resourcePackList", "(Ljava/util/List;)Ljava/util/List;", null, null);
        handler.visibleAnnotations = new ArrayList<>(List.of(modifyArg));
        org.objectweb.asm.tree.ClassNode mixin = new org.objectweb.asm.tree.ClassNode();
        mixin.name = "mod/mixin/DataPackRegistriesMixin";
        mixin.methods.add(handler);
        assertTrue(InjectionRepair.run(mixin, List.of(STAND_IN), HOST, java.util.Map.of(), new InjectionRepair.Counts()));
        assertEquals("L" + STAND_IN + ";reload" + OLD.substring(OLD.indexOf('(')), target(at));
    }

    /** 1.18.2's chat listener called {@code chat.enqueueMessage(message)}; the stand-in's own method of that name takes the message. */
    @Test
    void theChatListenersCallIsFollowed() {
        String chat = "net/minecraft/client/gui/components/ChatComponent", desc = "(Lnet/minecraft/network/chat/Component;)V";
        assertEquals("Lorg/kylebeep/legacyconnector/v1_18_2/client/StandardChatListener1182;enqueueMessage" + desc, TargetRemap.standInCall(chat, "enqueueMessage", desc));
        assertNull(TargetRemap.standInCall(chat, "addMessage", desc), "still the chat's own");
    }

    /** A handler that takes the old receiver finds no such call in the stand-in: the report says so. */
    @Test
    void aRedirectInAMixinOnTheStandInAloneIsReported() {
        AnnotationNode at = at();
        MethodNode handler = new MethodNode(0x8, "reload", "()V", null, null);
        handler.visibleAnnotations = new ArrayList<>(List.of(injector("Lorg/spongepowered/asm/mixin/injection/Redirect;", at)));
        org.objectweb.asm.tree.ClassNode mixin = new org.objectweb.asm.tree.ClassNode();
        mixin.name = "mod/mixin/DataPackRegistriesMixin";
        mixin.methods.add(handler);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(mixin, List.of(STAND_IN), HOST, java.util.Map.of(), counts);
        assertEquals(OLD, target(at));
        assertEquals(1, counts.atDropped);
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("DataPackRegistriesMixin.reload: @Redirect at " + OLD + " is lost")), counts.notes.toString());
        assertEquals(1, counts.droppedTargets.size());
    }
}
