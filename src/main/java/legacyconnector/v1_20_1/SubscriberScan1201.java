package legacyconnector.v1_20_1;

/** Reads the {@code @SubscribeEvent} methods of a class from its class file, without listing (and so resolving) its methods ({@link ForgeApi1201#busRegister}). */
final class SubscriberScan1201 {
    private SubscriberScan1201() {}

    /** {@code {name, descriptor, static-or-null, priority-or-null, receiveCanceled-or-null}} of each one-argument {@code @SubscribeEvent} method declared in {@code c}. */
    static java.util.List<String[]> subscriberMethods(Class<?> c) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        ClassLoader loader = c.getClassLoader();
        String resource = c.getName().replace('.', '/') + ".class";
        try (java.io.InputStream in = loader == null ? ClassLoader.getSystemResourceAsStream(resource) : loader.getResourceAsStream(resource)) {
            if (in == null) return out;
            new org.objectweb.asm.ClassReader(in).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    if (org.objectweb.asm.Type.getArgumentTypes(desc).length != 1 || org.objectweb.asm.Type.getArgumentTypes(desc)[0].getSort() != org.objectweb.asm.Type.OBJECT) return null;
                    String[] row = {name, desc, (access & org.objectweb.asm.Opcodes.ACC_STATIC) != 0 ? "static" : null, null, null};
                    return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM9) {
                        @Override
                        public org.objectweb.asm.AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                            if (!annotation.equals("Lnet/neoforged/bus/api/SubscribeEvent;")) return null;
                            out.add(row);
                            return new org.objectweb.asm.AnnotationVisitor(org.objectweb.asm.Opcodes.ASM9) {
                                @Override
                                public void visit(String key, Object value) {
                                    if (key.equals("receiveCanceled")) row[4] = String.valueOf(value);
                                }

                                @Override
                                public void visitEnum(String key, String enumDesc, String value) {
                                    if (key.equals("priority")) row[3] = value;
                                }
                            };
                        }
                    };
                }
            }, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_FRAMES);
        } catch (java.io.IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Forge1201").warn("Cannot read the class file of {}: {}", c.getName(), e.toString());
        }
        return out;
    }
}
