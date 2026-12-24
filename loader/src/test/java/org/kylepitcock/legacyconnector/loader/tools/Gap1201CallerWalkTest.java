package org.kylepitcock.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * A method holding a stand-in is data generation when only data generation code calls it, up some levels of callers: a run-time recipe class's
 * condition getter that only a library's JSON writer calls, which only the library's data provider calls. Each exclusion has a run-time twin: the
 * same shape with one run-time caller, a reflective name, a handle from run-time code, a mixin or an override of a game method stays counted.
 */
class Gap1201CallerWalkTest {

    private static final String GETTER = "rec/Crusher.getOutputCondition()Lp/Pair;";
    private static final String WRITE = "lib/GenericSerializer.write(Llib/SerializableRecipe;)Lcom/google/gson/JsonObject;";
    private static final String PROVIDER_RUN = "lib/SerializableProvider.run(Ljava/lang/Object;)V";

    private static final Map<String, Set<String>> ANCESTORS = Map.of(
            "rec/Crusher", Set.of("rec/Crusher", "lib/SerializableRecipe", "java/lang/Object"),
            "lib/SerializableRecipe", Set.of("lib/SerializableRecipe", "java/lang/Object"),
            "lib/GenericSerializer", Set.of("lib/GenericSerializer", "java/lang/Object"));
    private static final BiPredicate<String, String> RELATED = (owner, cls) -> ANCESTORS.getOrDefault(owner, Set.of(owner)).contains(cls)
            || ANCESTORS.getOrDefault(cls, Set.of(cls)).contains(owner);
    private static final Predicate<String> PROVIDER = key -> key.startsWith("lib/SerializableProvider.");

    /** A pass over a fixed set of calls and strings: the calls of the asked names. */
    private static Function<Set<String>, Gap1201.Calls> pass(List<Gap1201.Call> calls, Set<String> strings) {
        return names -> new Gap1201.Calls(calls.stream().filter(c -> names.contains(c.name())).toList(), strings);
    }

    private static List<Gap1201.Call> libraryChain() {
        List<Gap1201.Call> calls = new ArrayList<>();
        calls.add(new Gap1201.Call("lib/SerializableRecipe", "getOutputCondition", WRITE));
        calls.add(new Gap1201.Call("lib/GenericSerializer", "write", PROVIDER_RUN));
        return calls;
    }

    @Test
    void aGetterOnlyTheLibrarysJsonWriterCallsIsDataGeneration() {
        Set<String> found = Gap1201.walkCallers(Set.of(GETTER), pass(libraryChain(), Set.of()), RELATED, PROVIDER, k -> false);
        assertEquals(Set.of(GETTER), found);
    }

    @Test
    void oneRunTimeCallerUpTheChainKeepsItCounted() {
        List<Gap1201.Call> calls = libraryChain();
        calls.add(new Gap1201.Call("lib/GenericSerializer", "write", "lib/ReloadListener.apply(Ljava/lang/Object;)V"));
        assertTrue(Gap1201.walkCallers(Set.of(GETTER), pass(calls, Set.of()), RELATED, PROVIDER, k -> false).isEmpty());
    }

    @Test
    void aMethodNothingCallsStaysCounted() {
        assertTrue(Gap1201.walkCallers(Set.of(GETTER), pass(List.of(), Set.of()), RELATED, PROVIDER, k -> false).isEmpty());
    }

    @Test
    void aCallOnAnUnrelatedOwnerIsNoCaller() {
        // a call of another class's getOutputCondition (not in the getter's hierarchy) is neither a caller nor a run-time one
        List<Gap1201.Call> calls = libraryChain();
        calls.add(new Gap1201.Call("other/Thing", "getOutputCondition", "other/Runtime.tick()V"));
        assertEquals(Set.of(GETTER), Gap1201.walkCallers(Set.of(GETTER), pass(calls, Set.of()), RELATED, PROVIDER, k -> false));
    }

    @Test
    void constructorsAndStaticInitializersStayCounted() {
        String ctor = "rec/Crusher.<init>()V", clinit = "rec/Crusher.<clinit>()V";
        List<Gap1201.Call> calls = List.of(new Gap1201.Call("rec/Crusher", "<init>", PROVIDER_RUN));
        assertTrue(Gap1201.walkCallers(Set.of(ctor, clinit), pass(calls, Set.of()), RELATED, PROVIDER, k -> false).isEmpty());
        // the twin: the same provider call of a plain method
        List<Gap1201.Call> plain = List.of(new Gap1201.Call("rec/Crusher", "describe", PROVIDER_RUN));
        assertEquals(Set.of("rec/Crusher.describe()V"),
                Gap1201.walkCallers(Set.of("rec/Crusher.describe()V"), pass(plain, Set.of()), RELATED, PROVIDER, k -> false));
    }

    @Test
    void aNameThatIsAStringConstantInTheSetStaysCounted() {
        // reflection: getMethod("getOutputCondition") finds it with no call the walk could see
        assertTrue(Gap1201.walkCallers(Set.of(GETTER), pass(libraryChain(), Set.of("getOutputCondition")), RELATED, PROVIDER, k -> false).isEmpty());
        // a constant naming a method of the chain above counts too
        assertTrue(Gap1201.walkCallers(Set.of(GETTER), pass(libraryChain(), Set.of("write")), RELATED, PROVIDER, k -> false).isEmpty());
    }

    @Test
    void aBridgeOfTheSameNameIsNoRunTimeCaller() {
        // the library's write(Recipe) bridge calls write(SerializableRecipe); by name each is the other's caller, and the bridge's own way in is the provider
        String bridge = "lib/GenericSerializer.write(Lnet/minecraft/world/item/crafting/Recipe;)Lcom/google/gson/JsonObject;";
        List<Gap1201.Call> calls = libraryChain();
        calls.add(new Gap1201.Call("lib/GenericSerializer", "write", bridge));
        assertEquals(Set.of(GETTER), Gap1201.walkCallers(Set.of(GETTER), pass(calls, Set.of()), RELATED, PROVIDER, k -> false));
    }

    @Test
    void aCycleWithoutADataGeneratorStaysCounted() {
        List<Gap1201.Call> calls = List.of(new Gap1201.Call("rec/Crusher", "a", "rec/Crusher.b()V"), new Gap1201.Call("rec/Crusher", "b", "rec/Crusher.a()V"));
        assertTrue(Gap1201.walkCallers(Set.of("rec/Crusher.a()V"), pass(calls, Set.of()), RELATED, PROVIDER, k -> false).isEmpty());
    }

    @Test
    void aMixinOrAnOverrideOfAGameMethodIsExcludedButAPlainMethodIsNot() {
        Function<String, Set<String>> ancestors = c -> c.equals("rec/Crusher") ? Set.of("rec/Crusher", "lib/SerializableRecipe", "net/minecraft/world/item/crafting/Recipe", "java/lang/Object")
                : Set.of(c);
        Predicate<String> inSet = c -> c.startsWith("rec/") || c.startsWith("lib/");
        Map<String, Set<String>> declared = Map.of(
                "net/minecraft/world/item/crafting/Recipe", Set.of("matches(Ljava/lang/Object;)Z", "getSerializer()Ljava/lang/Object;"),
                "java/lang/Object", Set.of("toString()Ljava/lang/String;"));
        Function<String, Set<String>> methodsOf = declared::get;
        assertTrue(Gap1201.excludedFromWalk("rec/Crusher.getSerializer()Ljava/lang/Object;", Set.of(), ancestors, inSet, methodsOf), "overrides a game method");
        assertTrue(Gap1201.excludedFromWalk("rec/Crusher.toString()Ljava/lang/String;", Set.of(), ancestors, inSet, methodsOf), "overrides Object's");
        assertFalse(Gap1201.excludedFromWalk(GETTER, Set.of(), ancestors, inSet, methodsOf), "the twin: a method no outside type declares");
        assertTrue(Gap1201.excludedFromWalk(GETTER, Set.of("rec/Crusher"), ancestors, inSet, methodsOf), "a mixin's method");
        Function<String, Set<String>> unknown = c -> c.equals("java/lang/Object") ? declared.get(c) : null;
        assertTrue(Gap1201.excludedFromWalk(GETTER, Set.of(), ancestors, inSet, unknown), "an unknown super type may declare it");
        // and the walk honours it: an excluded method is never taken, even with only data generation callers
        assertTrue(Gap1201.walkCallers(Set.of(GETTER), pass(libraryChain(), Set.of()), RELATED, PROVIDER, k -> k.equals(GETTER)).isEmpty());
    }

    /** A class whose method {@code run} makes a lambda from a method handle of {@code target}: the handle is a call like an invoke instruction. */
    private static byte[] lambdaMaker(String name, String targetOwner, String targetName, String targetDesc) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()Ljava/util/function/Supplier;", null, null);
        m.visitCode();
        Handle bsm = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        m.visitInvokeDynamicInsn("get", "()Ljava/util/function/Supplier;", bsm, Type.getType("()Ljava/lang/Object;"),
                new Handle(Opcodes.H_INVOKESTATIC, targetOwner, targetName, targetDesc, false), Type.getType(targetDesc));
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void aMethodHandleFromRunTimeCodeIsARunTimeCaller() {
        String target = "rec/Crusher.makeCondition()Lp/Pair;";
        List<Gap1201.Call> calls = new ArrayList<>();
        Set<String> strings = new HashSet<>();
        Gap1201.scanCalls(lambdaMaker("lib/SerializableProvider", "rec/Crusher", "makeCondition", "()Lp/Pair;"), Set.of("makeCondition"), calls, strings);
        assertEquals(List.of(new Gap1201.Call("rec/Crusher", "makeCondition", "lib/SerializableProvider.run()Ljava/util/function/Supplier;")), calls);
        assertEquals(Set.of(target), Gap1201.walkCallers(Set.of(target), pass(calls, strings), RELATED, PROVIDER, k -> false), "a handle made only by the provider");
        // the twin: a run-time class makes the same handle
        Gap1201.scanCalls(lambdaMaker("rec/Machine", "rec/Crusher", "makeCondition", "()Lp/Pair;"), Set.of("makeCondition"), calls, strings);
        assertTrue(Gap1201.walkCallers(Set.of(target), pass(calls, strings), RELATED, PROVIDER, k -> false).isEmpty());
    }

    @Test
    void aStringConstantEqualToANameIsFound() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "rec/Reflect", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "find", "()Ljava/lang/Object;", null, null);
        m.visitCode();
        m.visitLdcInsn("getOutputCondition");
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        List<Gap1201.Call> calls = new ArrayList<>();
        Set<String> strings = new HashSet<>();
        Gap1201.scanCalls(w.toByteArray(), Set.of("getOutputCondition"), calls, strings);
        assertEquals(Set.of("getOutputCondition"), strings);
        assertTrue(calls.isEmpty());
    }

    @Test
    void theMethodNameOfAKey() {
        assertEquals("getOutputCondition", Gap1201.methodName(GETTER));
        assertEquals("<init>", Gap1201.methodName("a/B$C.<init>(I)V"));
    }
}
