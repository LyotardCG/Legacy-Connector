package org.kylebeep.legacyconnector.vb1_7_3;

import java.nio.file.*;
import java.util.*;
import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.EntityRenderer;
import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.LivingEntityRenderer;
import legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.EntityModel;
import legacyconnector.vb1_7_3.net.minecraft.src.BaseMod;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.core.LegacyLifecycle;

/** Actual ModLoader renderer registrations, isolated by callback and admitted only with an implemented rendering closure. */
public final class RenderersB173 {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("LegacyConnector/b1.7.3/Renderers");
    public record Info(LegacyModRecord mod,Class<?> entityType,EntityRenderer renderer){}
    private static final Map<Class<?>,Info> REGISTERED=new LinkedHashMap<>();
    private static final Set<String> SUPPORTED=Set.of("render","renderNameTag","renderCape","renderEars","renderHand","animateModel","setAngles","applyTranslation","applyHandSwingRotation","getHandSwingProgress","getHeadBob","renderMore","bindDecorationTexture","bindTexture","getDeathYaw","applyScale","getOverlayColor");
    private static final Set<String> MODEL_GL=Set.of("glColorMask","glGetFloat","glLoadMatrix","glPushMatrix","glPopMatrix","glTranslatef","glTranslated","glScalef","glScaled","glRotatef","glColor3f","glColor4f","glBindTexture","glEnable","glDisable","glBlendFunc","glDepthMask","glDepthFunc","glMatrixMode","glLoadIdentity","glNormal3f");
    private static boolean discovered;
    private RenderersB173(){}
    public static synchronized void discover(){
        if(discovered)return;discovered=true;
        for(LegacyModRecord mod:LegacyMods.ordered()){
            if(!PlatformB173.VERSION.equals(mod.version)||LegacyLifecycle.isFailed(mod.modernId)||!(mod.instance instanceof BaseMod base))continue;
            Map<Object,Object> captured=new LinkedHashMap<>();
            ContentB173.enter(mod);
            try{base.AddRenderer(captured);}
            catch(RuntimeException|LinkageError e){LOG.warn("Beta AddRenderer for {} failed after {} entries; completed registrations remain isolated",mod.modernId,captured.size(),e);INCOMPLETE.add(mod);}
            finally{ContentB173.exit();}
            for(var entry:captured.entrySet()){
                if(!(entry.getKey() instanceof Class<?> type)||!(entry.getValue() instanceof EntityRenderer renderer))continue;
                String reason=unsupported(renderer);
                if(reason!=null){LOG.warn("Beta renderer for {} not admitted: {}",type.getName(),reason);REJECTED.add(type);continue;}
                REGISTERED.put(type,new Info(mod,type,renderer));
                LOG.info("Captured original Beta renderer {} for {}",renderer.getClass().getName(),type.getName());
            }
        }
    }
    private static boolean api(Class<?> type){return type.getName().startsWith("legacyconnector.")||type.getName().startsWith("legacyconnector_synth.");}
    private static Set<String> apiMethods(Class<?> type)throws java.io.IOException{
        Set<String> methods=new HashSet<>();
        for(Class<?> parent=type.getSuperclass();parent!=null&&parent!=Object.class;parent=parent.getSuperclass()){
            if(!api(parent))continue;
            try(var input=parent.getResourceAsStream("/"+parent.getName().replace('.','/')+".class")){
                if(input==null)throw new java.io.IOException("missing API class bytes");
                new org.objectweb.asm.ClassReader(input).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9){
                    @Override public org.objectweb.asm.MethodVisitor visitMethod(int access,String name,String descriptor,String signature,String[] exceptions){
                        if((access&(org.objectweb.asm.Opcodes.ACC_STATIC|org.objectweb.asm.Opcodes.ACC_PRIVATE))==0&&!name.startsWith("<"))methods.add(name+descriptor);return null;
                    }
                },org.objectweb.asm.ClassReader.SKIP_CODE|org.objectweb.asm.ClassReader.SKIP_DEBUG|org.objectweb.asm.ClassReader.SKIP_FRAMES);
            }
        }
        return methods;
    }
    private static String closure(Class<?> type){
        for(Class<?> c=type;c!=null&&c!=Object.class;c=c.getSuperclass())if(c.getName().startsWith("legacyconnector_synth."))return "synthesized renderer/model superclass "+c.getName();
        try{
            Set<String> methods=apiMethods(type);
            for(Class<?> c=type;c!=null&&!api(c);c=c.getSuperclass()){
                String[] reason={null};
                try(var input=c.getResourceAsStream("/"+c.getName().replace('.','/')+".class")){
                    if(input==null)return "missing original renderer/model bytes";
                    new org.objectweb.asm.ClassReader(input).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9){
                        @Override public org.objectweb.asm.MethodVisitor visitMethod(int access,String name,String descriptor,String signature,String[] exceptions){
                            if((access&(org.objectweb.asm.Opcodes.ACC_STATIC|org.objectweb.asm.Opcodes.ACC_PRIVATE|org.objectweb.asm.Opcodes.ACC_SYNTHETIC|org.objectweb.asm.Opcodes.ACC_BRIDGE))==0&&methods.contains(name+descriptor)&&!SUPPORTED.contains(name))reason[0]="unsupported renderer/model override "+name;
                            return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM9){
                                @Override public void visitMethodInsn(int opcode,String owner,String called,String desc,boolean itf){
                                    if(owner.startsWith("legacyconnector_synth/vb1_7_3/")&&!AnimalsB173.supportedVanillaStatic(type,opcode,owner,called,desc))reason[0]="unsupported synthesized renderer/model callback "+owner+"."+called;
                                    if(owner.equals("legacyconnector/vb1_7_3/org/lwjgl/opengl/GL11")&&!MODEL_GL.contains(called))reason[0]="unsupported model GL call "+called;
                                }
                                @Override public void visitFieldInsn(int opcode,String owner,String field,String desc){if(owner.startsWith("legacyconnector_synth/vb1_7_3/"))reason[0]="unsupported synthesized renderer/model field "+owner+"."+field;}
                            };
                        }
                    },org.objectweb.asm.ClassReader.SKIP_DEBUG|org.objectweb.asm.ClassReader.SKIP_FRAMES);
                }
                if(reason[0]!=null)return reason[0];
            }
            return null;
        }catch(java.io.IOException|RuntimeException|LinkageError e){return "cannot inspect renderer/model closure: "+e.getClass().getSimpleName();}
    }
    public static String unsupported(EntityRenderer renderer){
        String rendererReason=closure(renderer.getClass());if(rendererReason!=null)return rendererReason;
        try{
            for(Class<?> c=renderer.getClass();c!=null&&c!=Object.class;c=c.getSuperclass())for(var field:c.getDeclaredFields()){
                if(java.lang.reflect.Modifier.isStatic(field.getModifiers())||!EntityModel.class.isAssignableFrom(field.getType()))continue;
                if(!field.trySetAccessible())return "inaccessible renderer model field "+field.getName();
                if(field.get(renderer) instanceof EntityModel model){String reason=closure(model.getClass());if(reason!=null)return reason;}
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError error){return "cannot inspect renderer models: "+error.getClass().getSimpleName();}
        if(!(renderer instanceof LivingEntityRenderer living))return null;
        return unsupportedLiving(living);
    }
    private static String unsupportedLiving(LivingEntityRenderer renderer){
        if(renderer.mcc$model()==null)return "no original model";
        String reason=closure(renderer.getClass());if(reason!=null)return reason;
        reason=closure(renderer.mcc$model().getClass());if(reason!=null)return reason;
        EntityModel decoration=renderer.mcc$decorationModel();return decoration==null?null:closure(decoration.getClass());
    }
    public static Info info(Class<?> type){
        for(Class<?> c=type;c!=null;c=c.getSuperclass()){var info=REGISTERED.get(c);if(info!=null)return info;}
        return inherited(type);
    }
    private static final Map<Class<?>,Info> INHERITED=new java.util.concurrent.ConcurrentHashMap<>();
    /**
     * Beta's {@code RenderManager} table for the base-game classes a mod's mob can extend; it looked an entity's class up and then its superclasses, so every
     * mob ended at the plain biped of {@code EntityLiving} at the latest.
     */
    private static final Map<Class<?>,java.util.function.Supplier<EntityRenderer>> FAMILIES=new LinkedHashMap<>();
    static{
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.PigEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.PigEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.PigEntityModel(),new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.PigEntityModel(.5F),.7F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.ChickenEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.ChickenEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.ChickenEntityModel(),.3F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.CowEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.LivingEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.CowEntityModel(),.7F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.SpiderEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.SpiderEntityRenderer());
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.WolfEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.WolfEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.WolfEntityModel(),.5F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.CreeperEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.CreeperEntityRenderer());
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.SheepEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.SheepEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SheepEntityModel(),new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SheepWoolEntityModel(),.7F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.ZombieEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.UndeadEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.ZombieEntityModel(),.5F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.SkeletonEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.UndeadEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SkeletonEntityModel(),.5F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.passive.SquidEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.SquidEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SquidEntityModel(),.7F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.SlimeEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.SlimeEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SlimeEntityModel(16),new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.SlimeEntityModel(0),.25F));
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.mob.GhastEntity.class,()->new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.GhastEntityRenderer());
        FAMILIES.put(legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity.class,()->new LivingEntityRenderer(new legacyconnector.vb1_7_3.net.minecraft.client.render.entity.model.BipedEntityModel(),.5F));
    }
    /** The base-game class whose renderer a mob without one of its own gets: the nearest ancestor in the table. Players have their own rendering. */
    static Class<?> family(Class<?> type){
        if(legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity.class.isAssignableFrom(type))return null;
        for(Class<?> c=type;c!=null;c=c.getSuperclass())if(FAMILIES.containsKey(c))return c;
        return null;
    }
    static EntityRenderer familyRenderer(Class<?> family){return FAMILIES.get(family).get();}
    /** Classes whose own renderer was not admitted: they do not pass for a plain biped. */
    private static final Set<Class<?>> REJECTED=java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Mods whose AddRenderer failed: which of their mobs would have got a renderer is not known. */
    private static final Set<LegacyModRecord> INCOMPLETE=java.util.concurrent.ConcurrentHashMap.newKeySet();
    static boolean rejected(Class<?> type,Set<Class<?>> rejected){for(Class<?> c=type;c!=null;c=c.getSuperclass())if(rejected.contains(c))return true;return false;}
    /** A subclass of a base-game mob the mod gave no renderer of its own is drawn as Beta's renderer manager did: by the nearest base-game ancestor's renderer. */
    private static Info inherited(Class<?> type){
        Info cached=INHERITED.get(type);if(cached!=null)return cached;
        Class<?> family=family(type);if(family==null)return null;
        LegacyModRecord owner=ContentB173.ownerOf(type);if(owner==null)return null;
        if(family==legacyconnector.vb1_7_3.net.minecraft.entity.LivingEntity.class&&(api(type)||rejected(type,REJECTED)||INCOMPLETE.contains(owner)))return null;
        Info info=new Info(owner,type,familyRenderer(family));INHERITED.put(type,info);return info;
    }
    private static final Map<Class<?>,EntityRenderer> BASE_GAME=new java.util.concurrent.ConcurrentHashMap<>();
    /** What {@code RenderManager.getEntityRenderObject} answers: the mods' renderer, else the base game's own; null for neither. */
    public static EntityRenderer rendererOf(Class<?> type){
        Info info=info(type);if(info!=null)return info.renderer();
        Class<?> family=family(type);
        return family==null?null:BASE_GAME.computeIfAbsent(family,RenderersB173::familyRenderer);
    }
    /** Whether the mod itself registered a renderer for the class or one of its superclasses. */
    static boolean registered(Class<?> type){for(Class<?> c=type;c!=null;c=c.getSuperclass())if(REGISTERED.containsKey(c))return true;return false;}
    public static boolean supports(Class<?> type){return info(type)!=null;}
    public static List<Info> all(){return List.copyOf(REGISTERED.values());}
    public static byte[] textureBytes(Info info,String name){
        if(info==null||name==null)return null;String path=name.startsWith("/")?name.substring(1):name;
        if(path.contains(":")||Arrays.asList(path.replace('\\','/').split("/")).contains(".."))return null;
        try{Path file=info.mod().container.getModInfo().getOwningFile().getFile().findResource(path.split("/"));return Files.isRegularFile(file)?Files.readAllBytes(file):null;}
        catch(java.io.IOException|RuntimeException e){return null;}
    }
}
