package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The 1.16.5 client resource API the forward tables translate (texture animation metadata, languages, skins, sounds, splashes, model bakery statics):
 * a 1.16 jar's access, run through the whole 1.16.5 chain, must reach the layer's helper with the helper's descriptor.
 */
class ClientResourceRows1165Test {
    static final String CLIENT = "org/kylebeep/legacyconnector/v1_16_5/client/";
    static final String STAGE_C = "org/kylebeep/legacyconnector/v1_19_2/migrate/";

    private static ClassNode modClass(MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/ClientThing";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        return node;
    }

    /** The method's instructions after the 1.16.5 chain, as "owner.name desc" of each call and field access. */
    static List<String> migrated(AbstractInsnNode... body) {
        return migrated("1.16.5", body);
    }

    /** The method's instructions after the chain of {@code source}, as "owner.name desc" of each call and field access. */
    static List<String> migrated(String source, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "run", "()V", null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 10;
        m.maxLocals = 10;
        // the class renames first (mc-classes.tsv, the transformer's remapper), then the member migration
        Mc1201Tables tables = Mc1201Tables.forSource(source);
        ClassNode node = new ClassNode();
        modClass(m).accept(new org.objectweb.asm.commons.ClassRemapper(node, new org.objectweb.asm.commons.SimpleRemapper(tables.classes)));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, tables);
        return Arrays.stream(node.methods.get(0).instructions.toArray()).map(in -> {
            if (in instanceof MethodInsnNode c) return c.owner + "." + c.name + c.desc;
            if (in instanceof FieldInsnNode f) return f.owner + "." + f.name + ":" + f.desc;
            return null;
        }).filter(s -> s != null).toList();
    }

    static MethodInsnNode call(int op, String owner, String name, String desc) {
        return new MethodInsnNode(op, owner, name, desc, op == Opcodes.INVOKEINTERFACE);
    }

    @Test
    void staticDefinitionsAreReadAndReplacedThroughTheLayersMap() {
        String bakery = "net/minecraft/client/resources/model/ModelBakery";
        List<String> calls = migrated(new FieldInsnNode(Opcodes.GETSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"),
                new FieldInsnNode(Opcodes.PUTSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"));
        assertEquals(List.of(CLIENT + "RemovedFields1165.staticDefinitions()Ljava/util/Map;",
                CLIENT + "RemovedFields1165.setStaticDefinitions(Ljava/util/Map;)V"), calls);
    }

    @Test
    void animationMetadataGettersReachTheHelpers() {
        String a = "net/minecraft/client/resources/metadata/animation/";
        String h = CLIENT + "ClientResources1165.";
        assertEquals(List.of(h + "frameTime(L" + a + "AnimationFrame;)I"),
                migrated(call(Opcodes.INVOKEVIRTUAL, a + "AnimationFrame", "getTime", "()I")));
        assertEquals(List.of(h + "frameTimeUnknown(L" + a + "AnimationFrame;)Z"),
                migrated(call(Opcodes.INVOKEVIRTUAL, a + "AnimationFrame", "isTimeUnknown", "()Z")));
        // the Pair-shaped frame size lasted until 1.19.2: stage C translates it for every source version up to 1.19.2
        for (String source : List.of("1.16.5", "1.18.2", "1.19.2")) {
            assertEquals(List.of(STAGE_C + "ClientResources1192.frameSize(L" + a + "AnimationMetadataSection;II)Lcom/mojang/datafixers/util/Pair;"),
                    migrated(source, call(Opcodes.INVOKEVIRTUAL, a + "AnimationMetadataSection", "getFrameSize", "(II)Lcom/mojang/datafixers/util/Pair;")),
                    source);
        }
    }

    @Test
    void languageListApiReachesTheHelpers() {
        String l = "net/minecraft/client/resources/language/";
        String meta = "net/minecraft/client/resources/metadata/language/";
        String h = STAGE_C + "Languages1192.";
        assertEquals(List.of(h + "languages(L" + l + "LanguageManager;)Ljava/util/SortedSet;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, l + "LanguageManager", "getLanguages", "()Ljava/util/SortedSet;")));
        assertEquals(List.of(h + "loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)L" + l + "ClientLanguage;"),
                migrated(call(Opcodes.INVOKESTATIC, l + "ClientLanguage", "loadFrom",
                        "(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)L" + l + "ClientLanguage;")));
        assertEquals(List.of(h + "sectionLanguages(L" + meta + "LanguageMetadataSection;)Ljava/util/Collection;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, meta + "LanguageMetadataSection", "getLanguages", "()Ljava/util/Collection;")));
        // the section serializer is gone (1.19.3 reads the section through LanguageMetadataSection.TYPE): a stand-in answers as that type
        assertEquals(List.of(STAGE_C + "LanguageMetadataSectionSerializer1192.instance()L" + STAGE_C + "LanguageMetadataSectionSerializer1192;"),
                migrated(new FieldInsnNode(Opcodes.GETSTATIC, meta + "LanguageMetadataSection", "SERIALIZER",
                        "L" + meta + "LanguageMetadataSectionSerializer;")));
    }

    @Test
    void splashTextReachesTheHelper() {
        String s = "net/minecraft/client/resources/SplashManager";
        assertEquals(List.of(STAGE_C + "Splashes1192.splash(L" + s + ";)Ljava/lang/String;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, s, "getSplash", "()Ljava/lang/String;")));
    }

    @Test
    void defaultSkinsReachTheHelpers() {
        String d = "net/minecraft/client/resources/DefaultPlayerSkin";
        String rl = "Lnet/minecraft/resources/ResourceLocation;";
        assertEquals(List.of(STAGE_C + "DefaultSkins1192.steve()" + rl, STAGE_C + "DefaultSkins1192.alex()" + rl,
                        STAGE_C + "DefaultSkins1192.isAlexDefault(Ljava/util/UUID;)Z"),
                migrated(new FieldInsnNode(Opcodes.GETSTATIC, d, "STEVE_SKIN_LOCATION", rl), new FieldInsnNode(Opcodes.GETSTATIC, d, "ALEX_SKIN_LOCATION", rl),
                        call(Opcodes.INVOKESTATIC, d, "isAlexDefault", "(Ljava/util/UUID;)Z")));
    }

    @Test
    void skinCallbackApiReachesTheHelpers() {
        String sm = "net/minecraft/client/resources/SkinManager";
        String mpt = "com/mojang/authlib/minecraft/MinecraftProfileTexture";
        String legacyCb = "L" + sm + "$SkinTextureCallback;";
        String d = "org/kylebeep/legacyconnector/v1_20_1/migrate/";
        String cb = "L" + d + "LegacySkinTextureCallback;";
        for (String source : List.of("1.16.5", "1.19.2")) {
            assertEquals(List.of(d + "LegacySkins.registerSkins(L" + sm + ";Lcom/mojang/authlib/GameProfile;" + cb + "Z)V",
                            d + "LegacySkins.registerTexture(L" + sm + ";L" + mpt + ";L" + mpt + "$Type;" + cb + ")Lnet/minecraft/resources/ResourceLocation;",
                            d + "LegacySkins.skinsDirectory(L" + sm + ";)Ljava/io/File;"),
                    migrated(source, call(Opcodes.INVOKEVIRTUAL, sm, "registerSkins", "(Lcom/mojang/authlib/GameProfile;" + legacyCb + "Z)V"),
                            call(Opcodes.INVOKEVIRTUAL, sm, "registerTexture", "(L" + mpt + ";L" + mpt + "$Type;" + legacyCb + ")Lnet/minecraft/resources/ResourceLocation;"),
                            new FieldInsnNode(Opcodes.GETFIELD, sm, "skinsDirectory", "Ljava/io/File;")),
                    source);
        }
    }

    @Test
    void defaultSkinRecordsArePlayerSkins() {
        String skins = "net/minecraft/client/resources/DefaultPlayerSkin";
        String model = "Lnet/minecraft/client/resources/PlayerSkin$Model;";
        String rl = "Lnet/minecraft/resources/ResourceLocation;";
        for (String source : List.of("1.19.2", "1.20.1")) {
            assertEquals(List.of("net/minecraft/client/resources/PlayerSkin.texture()" + rl, "net/minecraft/client/resources/PlayerSkin.model()" + model),
                    migrated(source, call(Opcodes.INVOKEVIRTUAL, skins + "$SkinType", "texture", "()" + rl),
                            call(Opcodes.INVOKEVIRTUAL, skins + "$SkinType", "model", "()L" + skins + "$ModelType;")), source);
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/ClientCompat.newDefaultSkin(" + rl + model + ")Lnet/minecraft/client/resources/PlayerSkin;"),
                    migrated(source, new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, skins + "$SkinType"), new InsnNode(Opcodes.DUP),
                            new InsnNode(Opcodes.ACONST_NULL), new InsnNode(Opcodes.ACONST_NULL),
                            call(Opcodes.INVOKESPECIAL, skins + "$SkinType", "<init>", "(" + rl + "L" + skins + "$ModelType;)V"), new InsnNode(Opcodes.POP)), source);
        }
    }

    @Test
    void soundsTakeSampledVolumeAndPitchAndARandomPick() {
        String sound = "net/minecraft/client/resources/sounds/Sound";
        String type = "L" + sound + "$Type;";
        String sf = "Lnet/minecraft/util/valueproviders/SampledFloat;";
        String b = "org/kylebeep/legacyconnector/v1_18_2/client/Sounds1182.";
        for (String source : List.of("1.16.5", "1.18.2")) {
            List<String> calls = migrated(source, new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, sound), new InsnNode(Opcodes.DUP),
                    new org.objectweb.asm.tree.LdcInsnNode("mod:thing"), new org.objectweb.asm.tree.LdcInsnNode(1f), new org.objectweb.asm.tree.LdcInsnNode(1f),
                    new InsnNode(Opcodes.ICONST_1), new InsnNode(Opcodes.ACONST_NULL), new InsnNode(Opcodes.ICONST_0), new InsnNode(Opcodes.ICONST_0),
                    new InsnNode(Opcodes.ICONST_0),
                    call(Opcodes.INVOKESPECIAL, sound, "<init>", "(Ljava/lang/String;FFI" + type + "ZZI)V"), new InsnNode(Opcodes.POP));
            assertEquals(sound + ".<init>(Lnet/minecraft/resources/ResourceLocation;" + sf + sf + "I" + type + "ZZI)V", calls.get(calls.size() - 1), source);
            assertTrue(calls.contains(b + "sampled(F)" + sf), source + ": " + calls);
            assertTrue(calls.contains("org/kylebeep/legacyconnector/v1_20_1/migrate/Round15ClientCompat.soundLocation(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"),
                    source + ": " + calls);
            assertEquals(List.of(b + "weightedSound(Lnet/minecraft/client/sounds/Weighted;)Ljava/lang/Object;"),
                    migrated(source, call(Opcodes.INVOKEINTERFACE, "net/minecraft/client/sounds/Weighted", "getSound", "()Ljava/lang/Object;")), source);
        }
    }

    @Test
    void mutableSearchTreesKeepTakingValues() {
        String st = "net/minecraft/client/searchtree/";
        String reg = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacySearchRegistry";
        String b = "org/kylebeep/legacyconnector/v1_18_2/client/";
        for (String source : List.of("1.16.5", "1.18.2")) {
            assertEquals(List.of(b + "SearchTrees1182.add(L" + st + "SearchTree;Ljava/lang/Object;)V", reg + ".refresh(L" + st + "SearchTree;)V",
                            b + "ReloadableIdSearchTree1182.<init>(Ljava/util/function/Function;)V",
                            reg + ".getSearchTree(Lnet/minecraft/client/Minecraft;L" + reg + "$Key;)L" + st + "SearchTree;"),
                    migrated(source, call(Opcodes.INVOKEINTERFACE, st + "MutableSearchTree", "add", "(Ljava/lang/Object;)V"),
                            call(Opcodes.INVOKEINTERFACE, st + "MutableSearchTree", "refresh", "()V"),
                            call(Opcodes.INVOKESPECIAL, st + "ReloadableIdSearchTree", "<init>", "(Ljava/util/function/Function;)V"),
                            call(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/Minecraft", "getSearchTree",
                                    "(L" + st + "SearchRegistry$Key;)L" + st + "MutableSearchTree;")),
                    source);
        }
    }

    @Test
    void particleConstructorsAndProvidersReachTheLayer() {
        String p = "net/minecraft/client/particle/";
        String level = "Lnet/minecraft/client/multiplayer/ClientLevel;";
        String sprites = "L" + p + "SpriteSet;";
        List<String> calls = migrated(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, p + "SuspendedParticle"), new InsnNode(Opcodes.DUP),
                new InsnNode(Opcodes.ACONST_NULL), new InsnNode(Opcodes.DCONST_0), new InsnNode(Opcodes.DCONST_0), new InsnNode(Opcodes.DCONST_1),
                call(Opcodes.INVOKESPECIAL, p + "SuspendedParticle", "<init>", "(" + level + "DDD)V"), new InsnNode(Opcodes.POP));
        assertEquals(p + "SuspendedParticle.<init>(" + level + sprites + "DDD)V", calls.get(calls.size() - 1));
        assertTrue(calls.contains(CLIENT + "Particles1165.noSprites()" + sprites), calls.toString());
        assertEquals(List.of(CLIENT + "Particles1165.init(L" + p + "TerrainParticle;)L" + p + "TerrainParticle;"),
                migrated(call(Opcodes.INVOKEVIRTUAL, p + "TerrainParticle", "init", "()L" + p + "TerrainParticle;")));
        // the providers mods register for their own particle types (MobProvider::new): stand-ins of the last version that had them
        for (String source : List.of("1.16.5", "1.19.2")) {
            assertEquals(List.of(STAGE_C + "WaterFallProvider1192.<init>(" + sprites + ")V",
                            "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacySpellParticle$MobProvider.<init>(" + sprites + ")V"),
                    migrated(source, call(Opcodes.INVOKESPECIAL, p + "DripParticle$WaterFallProvider", "<init>", "(" + sprites + ")V"),
                            call(Opcodes.INVOKESPECIAL, p + "SpellParticle$MobProvider", "<init>", "(" + sprites + ")V")),
                    source);
        }
    }

    @Test
    void textureAtlasHoldersExtendTheLayersHolder() {
        String holder = "net/minecraft/client/resources/TextureAtlasHolder";
        String ctor = "(Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)V";
        String sprite = "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;";
        for (String source : List.of("1.16.5", "1.18.2", "1.19.2")) {
            assertEquals(List.of(STAGE_C + "TextureAtlasHolder1192.<init>" + ctor, STAGE_C + "TextureAtlasHolder1192.getSprite" + sprite),
                    migrated(source, call(Opcodes.INVOKESPECIAL, holder, "<init>", ctor), call(Opcodes.INVOKEVIRTUAL, holder, "getSprite", sprite)), source);
        }
    }
}
