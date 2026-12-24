package org.kylepitcock.legacyconnector.compat.kubejs.zen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Function;
import dev.latvian.mods.rhino.NativeArray;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import dev.latvian.mods.rhino.Undefined;
import dev.latvian.mods.rhino.Wrapper;
import dev.latvian.mods.rhino.util.RemapForJS;
import org.junit.jupiter.api.Test;

/**
 * Runs translated scripts in KubeJS's Rhino against a small Java stand-in for {@code LegacyZen} and {@code Z} that records
 * what the script asks for. Also shows what the real runtime has to cope with: Rhino numbers arrive as {@link Double},
 * strings may be {@code ConsString}, arrays are {@link NativeArray} (a {@link List}), zenClass instances are plain
 * {@link Scriptable} objects, {@code for...of} accepts Java lists, and {@code Z.import} needs {@link RemapForJS} because
 * {@code import} is not a Java method name.
 */
class ZenSemanticTest {

    /** An item stack stand-in: {@code <raw>} times {@code amount}. */
    record Item(String raw, int amount) {
        @Override
        public String toString() {
            return "<" + raw + ">" + (amount == 1 ? "" : "*" + amount);
        }
    }

    /** What {@code Z.global} returns for names the mock does not model. */
    record Named(String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    public static final class MockLegacyZen {
        final MockZ z;

        MockLegacyZen(MockZ z) {
            this.z = z;
        }

        public void script(String version, String rel, Object priority, Object loader, Object mods, Function body) {
            z.log.add("script " + version + " " + rel + " " + MockZ.describe(priority));
            body.call(z.cx, z.scope, z.scope, new Object[]{z.cx.javaToJS(z, z.scope)});
        }

        public void script(String version, String rel, Object priority, Object loader, Object mods, Function body, boolean ignore) {
            script(version, rel, priority, loader, mods, body);
        }

        public void skipped(String version, String rel) {
            z.log.add("skipped " + rel);
        }
    }

    public static final class MockZ {
        final List<String> log = new ArrayList<>();
        final Map<String, Object> globals = new LinkedHashMap<>();
        final List<Object> recipeFunctions = new ArrayList<>();
        Context cx;
        Scriptable scope;

        public Object bracket(String raw) {
            return new Item(raw, 1);
        }

        public Object global(String name) {
            return globals.containsKey(name) ? globals.get(name) : new Named(name);
        }

        @RemapForJS("import")
        public Object importPath(String path) {
            log.add("import " + path);
            return new Named(path);
        }

        public Object get(Object target, String name) {
            target = unwrap(target);
            if (target instanceof Scriptable s) {
                return ScriptableObject.getProperty(s, name, cx);
            }
            if (target instanceof Item item && name.equals("name")) {
                return item.raw();
            }
            return new Named(target + "." + name);
        }

        public Object set(Object target, String name, Object value) {
            log.add("set " + describe(target) + "." + name + " = " + describe(value));
            return value;
        }

        public Object call(Object target, String name, Object args) {
            target = unwrap(target);
            List<Object> list = list(args);
            if (target instanceof Scriptable s && ScriptableObject.getProperty(s, name, cx) instanceof Function f) {
                return f.call(cx, scope, s, list.toArray());
            }
            log.add("call " + describe(target) + "." + name + "(" + list.stream().map(MockZ::describe).collect(Collectors.joining(", "))
                    + ")");
            for (Object a : list) {
                if (a instanceof Function) {
                    recipeFunctions.add(a);
                }
            }
            return null;
        }

        public Object invoke(Object fn, Object args) {
            fn = unwrap(fn);
            List<Object> list = list(args);
            if (fn instanceof Function f) {
                return f.call(cx, scope, scope, list.toArray());
            }
            if (fn instanceof Named n && n.name().equals("print")) {
                log.add("print " + list.stream().map(MockZ::describe).collect(Collectors.joining(" ")));
                return null;
            }
            log.add("invoke " + describe(fn));
            return null;
        }

        public Object index(Object target, Object i) {
            return list(target).get(((Number) i).intValue());
        }

        public Object setIndex(Object target, Object i, Object value) {
            log.add("setIndex " + describe(i) + " = " + describe(value));
            return value;
        }

        public Object op(String op, Object a, Object b) {
            a = unwrap(a);
            b = unwrap(b);
            if (op.equals("~")) {
                return describeBare(a) + describeBare(b);
            }
            if (op.equals("instanceof")) {
                return switch (String.valueOf(b)) {
                    case "string" -> a instanceof CharSequence;
                    case "int" -> a instanceof Number;
                    default -> false;
                };
            }
            if (op.equals("*") && a instanceof Item item) {
                return new Item(item.raw(), item.amount() * ((Number) b).intValue());
            }
            if (op.equals("==")) {
                return a instanceof Number x && b instanceof Number y ? x.doubleValue() == y.doubleValue()
                        : String.valueOf(a).equals(String.valueOf(b));
            }
            double x = ((Number) a).doubleValue();
            double y = ((Number) b).doubleValue();
            return switch (op) {
                case "+" -> x + y;
                case "-" -> x - y;
                case "*" -> x * y;
                case "<" -> x < y;
                case "<=" -> x <= y;
                case ">" -> x > y;
                default -> throw new IllegalArgumentException(op);
            };
        }

        public Object op1(String op, Object a) {
            return -((Number) a).doubleValue();
        }

        public boolean truthy(Object v) {
            v = unwrap(v);
            if (v instanceof Boolean b) {
                return b;
            }
            if (v instanceof Number n) {
                return n.doubleValue() != 0;
            }
            return v != null && !Undefined.isUndefined(v);
        }

        public Object cast(Object v, String type) {
            return v;
        }

        public Object map(Object entries) {
            Map<Object, Object> map = new LinkedHashMap<>();
            for (Object e : list(entries)) {
                List<Object> pair = list(e);
                map.put(unwrap(pair.get(0)) instanceof CharSequence cs ? cs.toString() : pair.get(0), pair.get(1));
            }
            return map;
        }

        /** A Java list: for...of in this Rhino iterates Java iterables. */
        public Object iter(Object e) {
            e = unwrap(e);
            if (e instanceof Map<?, ?> m) {
                return new ArrayList<>(m.keySet());
            }
            return new ArrayList<>(list(e));
        }

        /** Java lists of [key, value]; {@code __e[0]} indexes a Java list directly. */
        public Object entries(Object e) {
            e = unwrap(e);
            List<Object> out = new ArrayList<>();
            if (e instanceof Map<?, ?> m) {
                m.forEach((k, v) -> out.add(Arrays.asList(k, v)));
            } else {
                List<Object> l = list(e);
                for (int i = 0; i < l.size(); i++) {
                    out.add(Arrays.asList(i, l.get(i)));
                }
            }
            return out;
        }

        public void setStatic(String file, String name, Object value) {
            log.add("setStatic " + file + " " + name + " = " + describe(value));
        }

        public void setGlobal(String name, Object value) {
            globals.put(name, value);
            log.add("setGlobal " + name + " = " + describe(value));
        }

        public Object unsupported(String text, int line) {
            log.add("unsupported " + line + " " + text);
            return null;
        }

        @SuppressWarnings("unchecked")
        private static List<Object> list(Object o) {
            o = unwrap(o);
            if (o instanceof List<?> l) {
                return (List<Object>) l;
            }
            throw new IllegalArgumentException("not a list: " + o);
        }

        private static Object unwrap(Object o) {
            return o instanceof Wrapper w ? w.unwrap() : o;
        }

        static String describe(Object o) {
            o = unwrap(o);
            if (o instanceof CharSequence cs) {
                return "\"" + cs + "\"";
            }
            if (o instanceof Function) {
                return "fn";
            }
            if (o instanceof List<?> l) {
                return l.stream().map(MockZ::describe).collect(Collectors.joining(", ", "[", "]"));
            }
            return describeBare(o);
        }

        static String describeBare(Object o) {
            o = unwrap(o);
            if (o instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) {
                return Long.toString(n.longValue());
            }
            return String.valueOf(o);
        }
    }

    private static MockZ run(String zs) {
        ZenTranslator.Result r = ZenTranslator.translate(zs, "1.12.2", "t.zs");
        assertEquals(List.of(), r.diagnostics(), r.js());
        MockZ z = new MockZ();
        Context cx = RhinoCheck.enter();
        z.cx = cx;
        z.scope = cx.initStandardObjects();
        ScriptableObject.putProperty(z.scope, "LegacyZen", cx.javaToJS(new MockLegacyZen(z), z.scope), cx);
        cx.evaluateString(z.scope, r.js(), "t.js", 1, null);
        return z;
    }

    @Test
    void loopsOverItemsAddingShapedRecipes() {
        MockZ z = run(String.join("\n",
                "import crafttweaker.item.IItemStack;",
                "val plates = [<a:copper_plate>, <a:tin_plate>] as IItemStack[];",
                "val ingots = [<a:copper>, <a:tin>];",
                "for i in 0 .. plates.length {",
                "  recipes.addShaped(plates[i] * 2, [[ingots[i], ingots[i]], [null, <minecraft:stick>]]);",
                "}",
                "for i, plate in plates { print(\"plate \" ~ i ~ \" \" ~ plate.name); }"));
        assertEquals(List.of(
                "script 1.12.2 t.zs 0",
                "import crafttweaker.item.IItemStack",
                "call recipes.addShaped(<a:copper_plate>*2, [[<a:copper>, <a:copper>], [null, <minecraft:stick>]])",
                "call recipes.addShaped(<a:tin_plate>*2, [[<a:tin>, <a:tin>], [null, <minecraft:stick>]])",
                "print \"plate 0 a:copper_plate\"",
                "print \"plate 1 a:tin_plate\""), z.log);
    }

    @Test
    void functionsRecursionAndOverloads() {
        MockZ z = run(String.join("\n",
                "function fact(n as int) as int { return n <= 1 ? 1 : n * fact(n - 1); }",
                "function fmt(a as string) as string { return \"[\" ~ a ~ \"]\"; }",
                "function fmt(a as int) as string { return fmt(\"#\" ~ a); }",
                "print(fmt(fact(5)));",
                "print(fmt(\"x\"));"));
        assertEquals(List.of(
                "script 1.12.2 t.zs 0",
                "setStatic t.zs fact = fn",
                "setStatic t.zs fmt = fn",
                "print \"[#120]\"",
                "print \"[x]\""), z.log);
    }

    @Test
    void mapLoopWithCompoundAssignment() {
        MockZ z = run(String.join("\n",
                "val costs = {iron: 2, \"gold\": 5} as int[string];",
                "var total = 0;",
                "for name, cost in costs {",
                "  total += cost;",
                "  furnace.addRecipe(<a:ingot>, \"dust_\" ~ name);",
                "}",
                "for key in costs { print(key); }",
                "print(\"total \" ~ total);"));
        assertEquals(List.of(
                "script 1.12.2 t.zs 0",
                "call furnace.addRecipe(<a:ingot>, \"dust_iron\")",
                "call furnace.addRecipe(<a:ingot>, \"dust_gold\")",
                "print \"iron\"",
                "print \"gold\"",
                "print \"total 7\""), z.log);
    }

    @Test
    void lambdasCreatedInALoopKeepTheirOwnLoopValue() {
        MockZ z = run(String.join("\n",
                "for item in [<a:x>, <a:y>, <a:z>] {",
                "  val tagged = item * 3;",
                "  recipes.addShapeless(item, [item], function(out, ins, cInfo) { return tagged; });",
                "}"));
        assertEquals(3, z.recipeFunctions.size());
        List<String> results = new ArrayList<>();
        for (Object f : z.recipeFunctions) {
            results.add(String.valueOf(MockZ.unwrap(((Function) f).call(z.cx, z.scope, z.scope, new Object[]{null, null, null}))));
        }
        assertEquals(List.of("<a:x>*3", "<a:y>*3", "<a:z>*3"), results);
    }

    @Test
    void zenClassStaticsGlobalsAndLoopControl() {
        MockZ z = run(String.join("\n",
                "#priority 7",
                "zenClass Counter {",
                "  var n as int = 0;",
                "  zenConstructor(start as int) { n = start; }",
                "  function add(k as int) as Counter { n += k; return this; }",
                "  function get() as int { return n; }",
                "}",
                "static limit as int = 3;",
                "global greeting as string = \"hi\";",
                "val c = Counter(10);",
                "c.add(2).add(3);",
                "print(c.get(), c.n);",
                "var k = 0;",
                "while true {",
                "  k += 1;",
                "  if (k == 2) continue;",
                "  if (k > limit) break;",
                "  print(greeting ~ k);",
                "}"));
        assertEquals(List.of(
                "script 1.12.2 t.zs 7",
                "setStatic t.zs Counter = fn",
                "setStatic t.zs limit = 3",
                "setGlobal greeting = \"hi\"",
                "print 15 15",
                "print \"hi1\"",
                "print \"hi3\""), z.log);
    }
}
