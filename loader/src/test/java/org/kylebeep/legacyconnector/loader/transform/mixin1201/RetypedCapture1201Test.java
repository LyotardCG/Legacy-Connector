package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code @ModifyReturnValue} handler that captures the target's parameters, one of which 1.21.1 retyped (EnchantmentHelper.getAvailableEnchantmentResults:
 * {@code (int, ItemStack, boolean)} became {@code (int, ItemStack, Stream)}): a captured parameter the handler never reads is dropped (the handler captures
 * the prefix that still fits); one it reads is rebuilt by a wrapper from the table row.
 */
class RetypedCapture1201Test {
    private static final String HOST = "net/minecraft/world/item/enchantment/EnchantmentHelper";
    private static final String TARGET = "(ILnet/minecraft/world/item/ItemStack;Ljava/util/stream/Stream;)Ljava/util/List;";
    private static final String OLD_HANDLER = "(Ljava/util/List;ILnet/minecraft/world/item/ItemStack;Z)Ljava/util/List;";
    private static final String MODIFY_RETURN = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";

    private static final HostIndex INDEX = new HostIndex() {
        public boolean hasClass(String owner) { return HOST.equals(owner); }
        public Lookup methods(String owner, String name) {
            if (!HOST.equals(owner)) return null;
            return "getAvailableEnchantmentResults".equals(name) ? new Lookup(List.of(TARGET), List.of(TARGET), true) : new Lookup(List.of(), List.of(), true);
        }
        public Boolean isStatic(String owner, String name, String desc) { return HOST.equals(owner) ? Boolean.TRUE : null; }
        public Boolean hasField(String owner, String name) { return null; }
    };

    private static MethodNode handler(boolean readsFlag) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "filter", OLD_HANDLER, null, null);
        AnnotationNode a = new AnnotationNode(MODIFY_RETURN);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getAvailableEnchantmentResults"))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        if (readsFlag) {
            m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 3));
            m.instructions.add(new InsnNode(Opcodes.POP));
        }
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxLocals = 4;
        return m;
    }

    private static ClassNode mixin(MethodNode handler) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/EnchantmentHelperMixin";
        node.methods.add(handler);
        return node;
    }

    @Test
    void anUnreadRetypedCaptureIsDropped() {
        MethodNode h = handler(false);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(HOST), INDEX, java.util.Map.of(), counts));
        assertEquals("(Ljava/util/List;ILnet/minecraft/world/item/ItemStack;)Ljava/util/List;", h.desc);
        assertEquals(1, h.visibleAnnotations.size(), "the injection stays");
        assertEquals(1, counts.handlersChanged);
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("boolean dropped")), counts.notes.toString());
    }

    @Test
    void aReadRetypedCaptureIsRebuiltFromTheRow() {
        MethodNode h = handler(true);
        ClassNode node = mixin(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(HOST), INDEX, java.util.Map.of(), counts));
        assertEquals(OLD_HANDLER, h.desc, "the mod's handler is as it was");
        assertTrue(h.visibleAnnotations == null || h.visibleAnnotations.isEmpty(), "the wrapper has its annotation");
        MethodNode w = node.methods.stream().filter(m -> m.name.equals("filter$mcc1201")).findFirst().orElseThrow();
        assertEquals("(Ljava/util/List;ILnet/minecraft/world/item/ItemStack;Ljava/util/stream/Stream;)Ljava/util/List;", w.desc);
        assertEquals(List.of("getAvailableEnchantmentResults" + TARGET), w.visibleAnnotations.get(0).values.get(1));
        List<String> calls = new ArrayList<>();
        for (org.objectweb.asm.tree.AbstractInsnNode i : w.instructions) if (i instanceof org.objectweb.asm.tree.MethodInsnNode c) calls.add(c.name);
        assertEquals(List.of("treasureOf", "filter"), calls);
    }

    private static final String PLAYER = "net/minecraft/world/level/saveddata/maps/MapItemSavedData$HoldingPlayer";
    private static final String MAP_ID = "Lnet/minecraft/world/level/saveddata/maps/MapId;";
    private static final String PACKET = "Lnet/minecraft/network/protocol/Packet;";
    private static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    private static final String HOLDER = "Lnet/minecraft/core/Holder;";
    private static final String ATTRIBUTE = "Lnet/minecraft/world/entity/ai/attributes/Attribute;";

    private static HostIndex single(String host, String method, String desc) {
        return new HostIndex() {
            public boolean hasClass(String owner) { return host.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!host.equals(owner)) return null;
                return method.equals(name) ? new Lookup(List.of(desc), List.of(desc), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return host.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
    }

    private static MethodNode reader(String method, String desc, int loadOpcode, int slot) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "modify", desc, null, null);
        AnnotationNode a = new AnnotationNode(MODIFY_RETURN);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        m.instructions.add(new VarInsnNode(loadOpcode, slot));
        m.instructions.add(new InsnNode(loadOpcode == Opcodes.ILOAD ? Opcodes.POP : Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxLocals = slot + 1;
        m.maxStack = 1;
        return m;
    }

    @Test
    void aReadMapIdCaptureIsConvertedBackToTheIntId() {
        // 1.20.1: nextUpdatePacket(int mapId); 1.21.1: nextUpdatePacket(MapId)
        MethodNode h = reader("nextUpdatePacket", "(" + PACKET + "I)" + PACKET, Opcodes.ILOAD, 2);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(PLAYER), single(PLAYER, "nextUpdatePacket", "(" + MAP_ID + ")" + PACKET), java.util.Map.of(), counts));
        assertEquals("(" + PACKET + MAP_ID + ")" + PACKET, h.desc);
        var first = h.instructions.getFirst();
        assertEquals(Opcodes.ALOAD, first.getOpcode());
        assertEquals("id", ((org.objectweb.asm.tree.MethodInsnNode) first.getNext()).name);
        assertEquals(Opcodes.ISTORE, first.getNext().getNext().getOpcode());
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("converted back")), counts.notes.toString());
    }

    @Test
    void aReadHolderCaptureIsConvertedBackToItsValue() {
        // 1.20.1: getAttributeValue(Attribute); 1.21.1: getAttributeValue(Holder<Attribute>)
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "modify", "(D" + ATTRIBUTE + ")D", null, null);
        AnnotationNode a = new AnnotationNode(MODIFY_RETURN);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getAttributeValue"))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new VarInsnNode(Opcodes.DLOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.DRETURN));
        h.maxLocals = 4;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(LIVING), single(LIVING, "getAttributeValue", "(" + HOLDER + ")D"), java.util.Map.of(), counts));
        assertEquals("(D" + HOLDER + ")D", h.desc);
        var first = h.instructions.getFirst();
        assertEquals(3, ((VarInsnNode) first).var, "the slot after the double");
        assertEquals("value", ((org.objectweb.asm.tree.MethodInsnNode) first.getNext()).name);
        assertEquals(Opcodes.CHECKCAST, first.getNext().getNext().getOpcode());
        assertEquals(Opcodes.ASTORE, first.getNext().getNext().getNext().getOpcode());
    }

    private static final String SKULL = "net/minecraft/client/renderer/blockentity/SkullBlockRenderer";
    private static final String RENDER_TYPE = "net/minecraft/client/renderer/RenderType";
    private static final String CUTOUT = "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;";
    private static final String SKULL_TYPE = "Lnet/minecraft/world/level/block/SkullBlock$Type;";
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";

    @Test
    void aWrapOperationHandlerGetsAReadProfileCaptureBack() {
        // 1.20.1: getRenderType(SkullBlock.Type, GameProfile); 1.21.1: getRenderType(SkullBlock.Type, ResolvableProfile). The handler wraps the
        // entityCutoutNoCull call inside it and captures both target parameters (Amendments' dragon head eyes)
        String newTarget = "(" + SKULL_TYPE + "Lnet/minecraft/world/item/component/ResolvableProfile;)Lnet/minecraft/client/renderer/RenderType;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return SKULL.equals(owner) || RENDER_TYPE.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (SKULL.equals(owner)) return "getRenderType".equals(name) ? new Lookup(List.of(newTarget), List.of(newTarget), true) : new Lookup(List.of(), List.of(), true);
                if (RENDER_TYPE.equals(owner)) return "entityCutoutNoCull".equals(name) ? new Lookup(List.of(CUTOUT), List.of(CUTOUT), true) : new Lookup(List.of(), List.of(), true);
                return null;
            }
            public Boolean isStatic(String owner, String name, String d) { return RENDER_TYPE.equals(owner) || SKULL.equals(owner) ? Boolean.TRUE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = skullHandler();
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(SKULL), idx, java.util.Map.of(), counts));
        assertEquals("(Lnet/minecraft/resources/ResourceLocation;" + OPERATION + SKULL_TYPE + "Lnet/minecraft/world/item/component/ResolvableProfile;)"
                + "Lnet/minecraft/client/renderer/RenderType;", h.desc);
        var first = h.instructions.getFirst();
        assertEquals(3, ((VarInsnNode) first).var);
        assertEquals("gameProfile", ((org.objectweb.asm.tree.MethodInsnNode) first.getNext()).name);
        assertEquals(Opcodes.ASTORE, first.getNext().getNext().getNext().getOpcode());
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("converted back")), counts.notes.toString());
    }

    @Test
    void theLayersOwnOverloadIsNotTheTargetAndTheSelectorIsPinned() {
        // the real index also lists getRenderType(Type, GameProfile), put back by the layer for 1.16.5 mods (E row of mixin-targets.tsv)
        String newTarget = "(" + SKULL_TYPE + "Lnet/minecraft/world/item/component/ResolvableProfile;)Lnet/minecraft/client/renderer/RenderType;";
        String emulated = "(" + SKULL_TYPE + "Lcom/mojang/authlib/GameProfile;)Lnet/minecraft/client/renderer/RenderType;";
        assertTrue(TargetRemap.emulated(SKULL, "getRenderType").contains(emulated), "the E row this test relies on");
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return SKULL.equals(owner) || RENDER_TYPE.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (SKULL.equals(owner)) return "getRenderType".equals(name) ? new Lookup(List.of(newTarget, emulated), List.of(newTarget, emulated), true) : new Lookup(List.of(), List.of(), true);
                if (RENDER_TYPE.equals(owner)) return "entityCutoutNoCull".equals(name) ? new Lookup(List.of(CUTOUT), List.of(CUTOUT), true) : new Lookup(List.of(), List.of(), true);
                return null;
            }
            public Boolean isStatic(String owner, String name, String d) { return RENDER_TYPE.equals(owner) || SKULL.equals(owner) ? Boolean.TRUE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = skullHandler();
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(SKULL), idx, java.util.Map.of(), counts));
        assertEquals("getRenderType" + newTarget, ((List<?>) h.visibleAnnotations.get(0).values.get(1)).get(0), "only the 1.21.1 method is wrapped");
        assertTrue(h.desc.contains("ResolvableProfile"), h.desc);
    }

    private static MethodNode skullHandler() {
        String old = "(Lnet/minecraft/resources/ResourceLocation;" + OPERATION + SKULL_TYPE + "Lcom/mojang/authlib/GameProfile;)Lnet/minecraft/client/renderer/RenderType;";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "overrideRenderType", old, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + RENDER_TYPE + ";entityCutoutNoCull" + CUTOUT));
        AnnotationNode a = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getRenderType")), "at", new ArrayList<>(List.of(at))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        h.instructions.add(new InsnNode(Opcodes.ARETURN));
        h.maxLocals = 4;
        // the profile parameter is @Nullable (a plain annotation: it does not change what the parameter receives, unlike @Local)
        @SuppressWarnings("unchecked")
        List<AnnotationNode>[] params = new List[4];
        params[3] = new ArrayList<>(List.of(new AnnotationNode("Lorg/jetbrains/annotations/Nullable;")));
        h.invisibleParameterAnnotations = params;
        h.invisibleAnnotableParameterCount = 4;
        return h;
    }

    @Test
    void anInjectHandlerGetsItsRetypedParameterBack() {
        // Botania's hook: @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true) (SkullBlock.Type, GameProfile, CallbackInfoReturnable)
        String newTarget = "(" + SKULL_TYPE + "Lnet/minecraft/world/item/component/ResolvableProfile;)Lnet/minecraft/client/renderer/RenderType;";
        String emulated = "(" + SKULL_TYPE + "Lcom/mojang/authlib/GameProfile;)Lnet/minecraft/client/renderer/RenderType;";
        String cir = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return SKULL.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!SKULL.equals(owner)) return null;
                return "getRenderType".equals(name) ? new Lookup(List.of(newTarget, emulated), List.of(newTarget, emulated), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return SKULL.equals(owner) ? Boolean.TRUE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "hookGetRenderType", "(" + SKULL_TYPE + "Lcom/mojang/authlib/GameProfile;" + cir + ")V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getRenderType")), "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 3;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(SKULL), idx, java.util.Map.of(), counts));
        assertEquals("(" + SKULL_TYPE + "Lnet/minecraft/world/item/component/ResolvableProfile;" + cir + ")V", h.desc);
        assertEquals("getRenderType" + newTarget, ((List<?>) a.values.get(1)).get(0));
        var first = h.instructions.getFirst();
        assertEquals(1, ((VarInsnNode) first).var);
        assertEquals("gameProfile", ((org.objectweb.asm.tree.MethodInsnNode) first.getNext()).name);
    }

    @Test
    void aCapturedLocalTheTargetNoLongerStoresIsComputedOnEntry() {
        // JourneyMap's hook: @Inject(method = "handleDisguisedChat(...)V", at = @At(INVOKE, ...), locals = CAPTURE_FAILSOFT) (packet, CallbackInfo, Optional)
        String listener = "net/minecraft/client/multiplayer/ClientPacketListener";
        String packet = "Lnet/minecraft/network/protocol/game/ClientboundDisguisedChatPacket;";
        String target = "(" + packet + ")V";
        String ci = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return listener.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!listener.equals(owner)) return null;
                return "handleDisguisedChat".equals(name) ? new Lookup(List.of(target), List.of(target), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return listener.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "onChat", "(" + packet + ci + "Ljava/util/Optional;)V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("handleDisguisedChat" + target)), "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE,
                "locals", new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT"}));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 4;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(listener), idx, java.util.Map.of(), counts));
        assertEquals("(" + packet + ci + ")V", h.desc);
        assertTrue(!a.values.contains("locals"), "the injector captures no locals any more");
        var first = h.instructions.getFirst();
        assertEquals(1, ((VarInsnNode) first).var);
        var call = (org.objectweb.asm.tree.MethodInsnNode) first.getNext();
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/MixinTargetCompat.disguisedChatType", call.owner + "." + call.name);
        assertEquals(3, ((VarInsnNode) call.getNext()).var);
    }

    @Test
    void aLostLocalMayComeFromTheTargetItself() {
        // PortalMod's hook (1.16.5): @Inject(method = "updateInWaterStateAndDoFluidPushing", at = RETURN, locals = ...) (CallbackInfoReturnable, double, boolean)
        String entity = "net/minecraft/world/entity/Entity", name = "updateInWaterStateAndDoFluidPushing";
        String cir = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return entity.equals(owner); }
            public Lookup methods(String owner, String n) {
                if (!entity.equals(owner)) return null;
                return name.equals(n) ? new Lookup(List.of("()Z"), List.of("()Z"), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String n, String d) { return entity.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String n) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "goo", "(" + cir + "DZ)V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(name)), "at", new ArrayList<>(List.of(at)),
                "locals", new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT"}));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 5;
        ClassNode node = mixin(h);
        assertTrue(InjectionRepair.run(node, List.of(entity), idx, java.util.Map.of(), new InjectionRepair.Counts()));
        assertEquals("(" + cir + ")V", h.desc);
        assertTrue(!a.values.contains("locals"));
        List<String> code = new ArrayList<>();
        for (var in : h.instructions) {
            if (in instanceof VarInsnNode v) code.add(v.getOpcode() + ":" + v.var);
            else if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) code.add(c.name + c.desc);
        }
        assertEquals(List.of(Opcodes.ALOAD + ":0", "lavaPush(Ljava/lang/Object;)D", Opcodes.DSTORE + ":2",
                Opcodes.ALOAD + ":0", "touchesLava(Ljava/lang/Object;)Z", Opcodes.ISTORE + ":4"), code);
        assertEquals(0, CaptureSurrogates.add(node), "nothing is captured any more");
    }

    @Test
    void aModifyVariableOfARetypedLocalGoesThroughAConvertingWrapper() {
        // Polymorph's hook: @ModifyVariable(method = "createResult", at = @At(value = "INVOKE_ASSIGN", target = "List.get(I)Object")) (SmithingRecipe)SmithingRecipe
        String menu = "net/minecraft/world/inventory/SmithingMenu";
        String recipe = "Lnet/minecraft/world/item/crafting/SmithingRecipe;";
        String holder = "Lnet/minecraft/world/item/crafting/RecipeHolder;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return menu.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!menu.equals(owner)) return null;
                return "createResult".equals(name) ? new Lookup(List.of("()V"), List.of("()V"), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return menu.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "updateOutput", "(" + recipe + ")" + recipe, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE_ASSIGN", "target", "java/util/List.get(I)Ljava/lang/Object;"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        a.values = new ArrayList<>(List.of("at", at, "method", new ArrayList<>(List.of("createResult"))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.ARETURN));
        h.maxLocals = 2;
        ClassNode node = mixin(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(menu), idx, java.util.Map.of(), counts));
        MethodNode w = node.methods.stream().filter(m -> m.name.equals("updateOutput$mcc1201local")).findFirst().orElseThrow();
        assertEquals("(" + holder + ")" + holder, w.desc);
        assertTrue(w.visibleAnnotations.contains(a), "the injector moved to the wrapper");
        assertTrue(h.visibleAnnotations.stream().noneMatch(x -> x == a), "the handler keeps no injector");
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) calls.add(mi.name);
        assertEquals(List.of("localRecipe", "updateOutput", "localHolder"), calls);
    }

    @Test
    void anEnchantmentParameterGetsTheLayersViewOfTheHolder() {
        // AE2's hook: @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true) (Enchantment, ItemStack, CallbackInfoReturnable);
        // 1.20.1's Enchantment is the layer's LegacyEnchantment, 1.21.1 passes a Holder<Enchantment>
        String helper = "net/minecraft/world/item/enchantment/EnchantmentHelper";
        String legacy = "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyEnchantment;";
        String newTarget = "(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemStack;)I";
        String cir = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return helper.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!helper.equals(owner)) return null;
                return "getItemEnchantmentLevel".equals(name) ? new Lookup(List.of(newTarget), List.of(newTarget), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return helper.equals(owner) ? Boolean.TRUE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "hookLevel", "(" + legacy + "Lnet/minecraft/world/item/ItemStack;" + cir + ")V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getItemEnchantmentLevel")), "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 3;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(helper), idx, java.util.Map.of(), counts));
        assertEquals("(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemStack;" + cir + ")V", h.desc);
        var call = (org.objectweb.asm.tree.MethodInsnNode) h.instructions.getFirst().getNext();
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyEnchantment.of", call.owner + "." + call.name);
    }

    @Test
    void anArmorMaterialParameterGetsTheLegacyMaterialOfTheHolder() {
        // Create's hook: @Inject(method = "getColorPaletteSuffix", ...) (ArmorMaterial, CallbackInfoReturnable); 1.21.1 passes a Holder<ArmorMaterial>
        String trim = "net/minecraft/world/item/armortrim/ArmorTrim";
        String legacy = "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyArmorMaterial;";
        String newTarget = "(Lnet/minecraft/core/Holder;)Ljava/lang/String;";
        String cir = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return trim.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!trim.equals(owner)) return null;
                return "getColorPaletteSuffix".equals(name) ? new Lookup(List.of(newTarget), List.of(newTarget), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return trim.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "suffix", "(" + legacy + cir + ")V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getColorPaletteSuffix")), "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 3;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(h), List.of(trim), idx, java.util.Map.of(), counts));
        assertEquals("(Lnet/minecraft/core/Holder;" + cir + ")V", h.desc);
        var call = (org.objectweb.asm.tree.MethodInsnNode) h.instructions.getFirst().getNext();
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/ArmorCompat.material", call.owner + "." + call.name);
    }

    private static final String ARMOR_LAYER = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
    private static final String TRIM_TAIL = "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/armortrim/ArmorTrim;";
    private static final String LEGACY_MATERIAL = "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyArmorMaterial;";

    private static HostIndex armorLayer(List<String> overloads) {
        return new HostIndex() {
            public boolean hasClass(String owner) { return ARMOR_LAYER.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!ARMOR_LAYER.equals(owner)) return null;
                return "renderTrim".equals(name) ? new Lookup(overloads, overloads, true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return ARMOR_LAYER.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
    }

    private static MethodNode trimLight(String model) {
        // @ModifyVariable(method = "renderTrim(ArmorMaterial, PoseStack, MultiBufferSource, int, ArmorTrim, <model>, boolean)", at = HEAD, ordinal = 0)
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "light", "(I" + LEGACY_MATERIAL + TRIM_TAIL + ")I", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("renderTrim(Lnet/minecraft/world/item/ArmorMaterial;" + TRIM_TAIL + model + "Z)V")),
                "at", at, "ordinal", 0));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 6)); // reads the trim
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxLocals = 7;
        m.maxStack = 1;
        return m;
    }

    @Test
    void aSelectorNamingTheOldDescriptorFollowsTheOverloadThatOnlyRetypedACapturedParameter() {
        // 1.21.1 renderTrim(Holder<ArmorMaterial>, ...) in both overloads (Model, and the layer's model type): each old selector finds its own
        String model = "Lnet/minecraft/client/model/Model;";
        String humanoid = "Lnet/minecraft/client/model/HumanoidModel;";
        List<String> overloads = List.of("(" + HOLDER + TRIM_TAIL + humanoid + "Z)V", "(" + HOLDER + TRIM_TAIL + model + "Z)V");
        for (String which : List.of(model, humanoid)) {
            MethodNode h = trimLight(which);
            InjectionRepair.Counts counts = new InjectionRepair.Counts();
            assertTrue(InjectionRepair.run(mixin(h), List.of(ARMOR_LAYER), armorLayer(overloads), java.util.Map.of(), counts));
            assertEquals("(I" + HOLDER + TRIM_TAIL + ")I", h.desc);
            AnnotationNode a = h.visibleAnnotations.get(0);
            assertEquals(List.of("renderTrim(" + HOLDER + TRIM_TAIL + which + "Z)V"), a.values.get(1));
            var first = h.instructions.getFirst();
            assertEquals(2, ((VarInsnNode) first).var, "the material's slot after the light value");
            assertEquals("material", ((org.objectweb.asm.tree.MethodInsnNode) first.getNext()).name);
            assertTrue(counts.notes.stream().anyMatch(n -> n.contains("converted back")), counts.notes.toString());
        }
    }

    @Test
    void anOldDescriptorWithAnotherDifferenceThanARetypedCaptureStaysAsItWas() {
        // the overload also changed a parameter the handler does not capture: nothing proves it is the old method
        List<String> overloads = List.of("(" + HOLDER + TRIM_TAIL + "Lnet/minecraft/client/model/Model;I)V");
        MethodNode h = trimLight("Lnet/minecraft/client/model/Model;");
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(mixin(h), List.of(ARMOR_LAYER), armorLayer(overloads), java.util.Map.of(), counts);
        assertEquals("(I" + LEGACY_MATERIAL + TRIM_TAIL + ")I", h.desc);
        assertTrue(counts.notes.stream().noneMatch(n -> n.contains("converted back")), counts.notes.toString());
    }

    private static final String REPOSITORY = "net/minecraft/server/packs/repository/PackRepository";
    private static final String SOURCES = "[Lnet/minecraft/server/packs/repository/RepositorySource;";
    private static final String LEGACY_SOURCES = "[Lorg/kylebeep/legacyconnector/v1_19_2/migrate/RepositorySource1192;";
    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";

    @Test
    void constructorSourcesTakenInTheOldShapeAreViewedFromThe1211Ones() {
        // a 1.16 mod's @Inject(method = "<init>([RepositorySource;)V", at = TAIL) taking (IPackFinder[], CallbackInfo); IPackFinder is the stand-in now
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "addPack", "(" + LEGACY_SOURCES + CALLBACK + ")V", null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("<init>(" + SOURCES + ")V"))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 3;
        m.maxStack = 1;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(mixin(m), List.of(REPOSITORY), single(REPOSITORY, "<init>", "(" + SOURCES + ")V"), java.util.Map.of(), counts),
                counts.notes.toString());
        assertEquals("(" + SOURCES + CALLBACK + ")V", m.desc);
        var call = (org.objectweb.asm.tree.MethodInsnNode) m.instructions.getFirst().getNext();
        assertEquals("legacySources", call.name);
    }
}
