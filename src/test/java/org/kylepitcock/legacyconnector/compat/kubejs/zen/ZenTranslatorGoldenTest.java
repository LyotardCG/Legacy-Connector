package org.kylepitcock.legacyconnector.compat.kubejs.zen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** Exact JavaScript for each ZenScript construct; every output is also parsed by KubeJS's Rhino. */
class ZenTranslatorGoldenTest {

    private static ZenTranslator.Result translate(String zs) {
        ZenTranslator.Result r = ZenTranslator.translate(zs, "1.12.2", "t.zs");
        assertNull(RhinoCheck.syntaxError(r.js(), "t.js"), () -> "Rhino rejects:\n" + r.js());
        return r;
    }

    /** The script body (between the header and the closing line), one indentation level removed. */
    private static String body(String zs) {
        ZenTranslator.Result r = translate(zs);
        assertEquals(List.of(), r.diagnostics(), () -> "diagnostics for:\n" + zs + "\n" + r.js());
        return bodyOf(r.js());
    }

    private static String bodyOf(String js) {
        List<String> lines = Arrays.asList(js.split("\n"));
        assertTrue(lines.get(0).startsWith("// legacy-scripts/"), js);
        assertTrue(lines.get(lines.size() - 1).startsWith("}"), js);
        return lines.subList(2, lines.size() - 1).stream().map(l -> l.startsWith("  ") ? l.substring(2) : l)
                .collect(Collectors.joining("\n"));
    }

    private static String lines(String... lines) {
        return String.join("\n", lines);
    }

    // ---- file frame and preprocessors ----

    @Test
    void headerAndPreprocessors() {
        ZenTranslator.Result r = translate(lines(
                "#priority 5",
                "#loader crafttweaker",
                "#modloaded thermalfoundation ic2",
                "#Name: Example (an ordinary comment)",
                "recipes.addShaped(<minecraft:stone>, [[<ore:ingotCopper>, null]]);"));
        assertEquals(List.of(), r.diagnostics());
        assertEquals(lines(
                "// legacy-scripts/1.12.2/t.zs, translated by Legacy Connector",
                "LegacyZen.script(\"1.12.2\", \"t.zs\", 5, \"crafttweaker\", [\"thermalfoundation\", \"ic2\"], function (Z) {",
                "  Z.call(Z.global(\"recipes\"), \"addShaped\", [Z.bracket(\"minecraft:stone\"), [[Z.bracket(\"ore:ingotCopper\"), null]]]);",
                "});",
                ""), r.js());
    }

    @Test
    void defaultsAndVersion() {
        ZenTranslator.Result r = ZenTranslator.translate("print(\"hi\");", "1.7.10", "sub/dir/a.zs");
        assertEquals(lines(
                "// legacy-scripts/1.7.10/sub/dir/a.zs, translated by Legacy Connector",
                "LegacyZen.script(\"1.7.10\", \"sub/dir/a.zs\", 0, null, [], function (Z) {",
                "  Z.invoke(Z.global(\"print\"), [\"hi\"]);",
                "});",
                ""), r.js());
    }

    @Test
    void norunEmitsOnlySkipped() {
        ZenTranslator.Result r = translate("#norun\nrecipes.remove(<minecraft:stone>);\nval = broken;");
        assertEquals(List.of(), r.diagnostics());
        assertEquals(lines(
                "// legacy-scripts/1.12.2/t.zs, translated by Legacy Connector",
                "LegacyZen.skipped(\"1.12.2\", \"t.zs\");",
                ""), r.js());
    }

    @Test
    void ignoreBracketErrorsIsSeventhArgument() {
        ZenTranslator.Result r = translate("#ignoreBracketErrors\n#priority -3\nprint(1);");
        assertEquals(lines(
                "// legacy-scripts/1.12.2/t.zs, translated by Legacy Connector",
                "LegacyZen.script(\"1.12.2\", \"t.zs\", -3, null, [], function (Z) {",
                "  Z.invoke(Z.global(\"print\"), [1]);",
                "}, true);",
                ""), r.js());
    }

    @Test
    void unsupportedPreprocessorIsReported() {
        ZenTranslator.Result r = translate("#sideonly client\n#priority high\nprint(1);");
        assertEquals(List.of(new ZenTranslator.Diagnostic(1, "preprocessor: #sideonly is not supported"),
                new ZenTranslator.Diagnostic(2, "preprocessor: #priority needs one whole number")), r.diagnostics());
        assertEquals("Z.invoke(Z.global(\"print\"), [1]);", bodyOf(r.js()));
    }

    // ---- expressions ----

    @Test
    void brackets() {
        assertEquals(lines(
                "let a = Z.bracket(\"minecraft:wool:3\");",
                "let b = Z.bracket(\"ore:ingotCopper\");",
                "let c = Z.bracket(\"liquid:water\");",
                "let d = Z.bracket(\"entity:minecraft:pig\");",
                "let e = Z.bracket(\"*\");",
                "let f = Z.bracket(\"minecraft:stone:*\");",
                "let g = Z.op(\"<\", Z.bracket(\"x:y\"), Z.bracket(\"x:z\"));"),
                body(lines(
                        "val a = <minecraft:wool:3>;",
                        "val b = <ore:ingotCopper>;",
                        "val c = <liquid:water>;",
                        "val d = <entity:minecraft:pig>;",
                        "val e = <*>;",
                        "val f = < minecraft:stone:* >;",
                        "val g = <x:y> < <x:z>;")));
    }

    @Test
    void freeNamesMembersCallsAndIndexes() {
        assertEquals(lines(
                "Z.call(Z.global(\"furnace\"), \"remove\", [Z.bracket(\"minecraft:glass\")]);",
                "Z.call(Z.get(Z.global(\"oreDict\"), \"ingotFoo\"), \"add\", [Z.bracket(\"a:b\")]);",
                "let x = Z.get(Z.get(Z.global(\"mods\"), \"ic2\"), \"Macerator\");",
                "Z.call(x, \"addRecipe\", [Z.op(\"*\", Z.bracket(\"a:b\"), 2), Z.bracket(\"c:d\")]);",
                "let i = Z.index(Z.get(Z.bracket(\"ore:x\"), \"items\"), 0);",
                "Z.invoke(Z.index(Z.global(\"list\"), 1), [i]);"),
                body(lines(
                        "furnace.remove(<minecraft:glass>);",
                        "oreDict.ingotFoo.add(<a:b>);",
                        "val x = mods.ic2.Macerator;",
                        "x.addRecipe(<a:b> * 2, <c:d>);",
                        "val i = <ore:x>.items[0];",
                        "list[1](i);")));
    }

    @Test
    void assignments() {
        assertEquals(lines(
                "let a = Z.global(\"thing\");",
                "Z.set(a, \"b\", 1);",
                "Z.setIndex(a, 0, 2);",
                "Z.set(a, \"c\", Z.op(\"+\", Z.get(a, \"c\"), 3));",
                "Z.setIndex(a, 1, Z.op(\"~\", Z.index(a, 1), \"s\"));",
                "let n = 0;",
                "n = Z.op(\"+\", n, 1);",
                "n = Z.op(\"*\", n, 2);",
                "n = Z.op(\"|\", n, 4);",
                "n = 5;",
                "let m = (n = 6);"),
                body(lines(
                        "val a = thing;",
                        "a.b = 1;",
                        "a[0] = 2;",
                        "a.c += 3;",
                        "a[1] ~= \"s\";",
                        "var n = 0;",
                        "n += 1;",
                        "n *= 2;",
                        "n |= 4;",
                        "n = 5;",
                        "var m = n = 6;")));
    }

    @Test
    void operatorsFollowZenScriptPrecedence() {
        assertEquals(lines(
                "let a = Z.op(\"|\", Z.global(\"p\"), Z.op(\"*\", Z.global(\"q\"), 2));",
                "let b = Z.op(\"~\", Z.op(\"+\", 1, Z.op(\"%\", Z.op(\"/\", 2, 3), 4)), \"x\");",
                "let c = Z.op(\"^\", Z.op(\"&\", Z.global(\"p\"), Z.global(\"q\")), Z.global(\"r\"));",
                "let d = Z.op(\"!=\", Z.op(\"-\", Z.global(\"p\"), 1), Z.global(\"q\"));",
                "let e = Z.op(\"in\", Z.global(\"p\"), Z.global(\"q\"));",
                "let f = Z.op(\"has\", Z.global(\"p\"), Z.global(\"q\"));",
                "let g = ((Z.truthy(Z.op(\"<=\", Z.global(\"p\"), 1)) && Z.truthy(Z.op(\">\", Z.global(\"q\"), 2))) || Z.truthy(Z.global(\"r\")));",
                "let h = !Z.truthy(Z.global(\"p\"));",
                "let i = Z.op1(\"-\", Z.global(\"p\"));",
                "let j = -5;",
                "let k = (Z.truthy(Z.global(\"p\")) ? 1 : (Z.truthy(Z.global(\"q\")) ? 2 : 3));",
                "let l = Z.cast(Z.global(\"p\"), \"int[]\");",
                "let m = Z.cast(Z.global(\"p\"), \"string[string]\");",
                "let n = Z.op(\"instanceof\", Z.global(\"p\"), \"IItemStack\");",
                "let o = Z.op(\"==\", Z.global(\"p\"), null);",
                "let r = Z.op(\"..\", 1, 5);"),
                body(lines(
                        "val a = p | q * 2;",
                        "val b = 1 + 2 / 3 % 4 ~ \"x\";",
                        "val c = p & q ^ r;",
                        "val d = p - 1 != q;",
                        "val e = p in q;",
                        "val f = p has q;",
                        "val g = p <= 1 && q > 2 || r;",
                        "val h = !p;",
                        "val i = -p;",
                        "val j = -5;",
                        "val k = p ? 1 : q ? 2 : 3;",
                        "val l = p as int[];",
                        "val m = p as string[string];",
                        "val n = p instanceof IItemStack;",
                        "val o = p == null;",
                        "val r = 1 .. 5;")));
    }

    @Test
    void literals() {
        assertEquals(lines(
                "let a = [0x1F, 1.5, 5, Z.float(2), 7, Z.float(1.5e3), 0, Z.float(2.0), Z.float(-3.0)];",
                "let b = [\"it's\", \"say \\\"hi\\\"\", \"tab\\tnew\\nline\", \"\\u00e9\", \"back\\\\slash\"];",
                "let c = [true, false, null, []];",
                "let d = Z.map([[\"a\", 1], [\"b c\", 2], [Z.bracket(\"minecraft:stone\"), 3], [\"for\", Z.map([])]]);",
                "let e = [[1, 2], [3]];"),
                body(lines(
                        "val a = [0x1F, 1.5f, 5L, 2d, 007, 1.5e3, 0, 2.0, -3.0];",
                        "val b = ['it\\'s', \"say \\\"hi\\\"\", \"tab\\tnew\\nline\", \"\\u00e9\", \"back\\\\slash\"];",
                        "val c = [true, false, null, []];",
                        "val d = {a: 1, \"b c\": 2, <minecraft:stone>: 3, for: {}};",
                        "val e = [[1, 2], [3],];")));
    }

    @Test
    void commentsAreDropped() {
        assertEquals("Z.invoke(Z.global(\"print\"), [1]);", body(lines(
                "// line comment",
                "# hash comment",
                "/* block",
                "   comment */ print(1); # trailing")));
    }

    // ---- declarations ----

    @Test
    void typedDeclarations() {
        assertEquals(lines(
                "let a = 5;",
                "let b = Z.cast(1, \"float\");",
                "let c = null;",
                "let d = 0;",
                "let e = false;",
                "let f = Z.cast([Z.bracket(\"a:b\")], \"IIngredient[]\");",
                "let g = Z.cast([\"x\"], \"string[]\");",
                "let h = \"s\";",
                "let i = Z.cast(Z.global(\"x\"), \"crafttweaker.item.IItemStack\");"),
                body(lines(
                        "val a as int = 5;",
                        "val b as float = 1;",
                        "var c as IItemStack;",
                        "var d as int;",
                        "var e as bool;",
                        "val f as IIngredient[] = [<a:b>];",
                        "val g as string[] = [\"x\"] as string[];",
                        "val h as string = \"s\";",
                        "val i as crafttweaker.item.IItemStack = x;")));
    }

    @Test
    void importsAreHoistedInOrder() {
        assertEquals(lines(
                "const IItemStack = Z.import(\"crafttweaker.item.IItemStack\");",
                "const rh = Z.import(\"mods.jei.JEI.removeAndHide\");",
                "Z.invoke(Z.global(\"print\"), [\"a\"]);",
                "Z.invoke(rh, [Z.bracket(\"a:b\")]);",
                "let s = Z.cast(Z.bracket(\"a:b\"), \"IItemStack\");"),
                body(lines(
                        "import crafttweaker.item.IItemStack;",
                        "print(\"a\");",
                        "import mods.jei.JEI.removeAndHide as rh;",
                        "rh(<a:b>);",
                        "val s as IItemStack = <a:b>;")));
    }

    @Test
    void staticsAndGlobals() {
        assertEquals(lines(
                "let items = Z.cast([Z.bracket(\"a:b\")], \"IItemStack[]\");",
                "Z.setStatic(\"t.zs\", \"items\", items);",
                "Z.setGlobal(\"total\", 3);",
                "Z.setGlobal(\"half\", function (x) {",
                "  return Z.op(\"/\", x, 2);",
                "});",
                "Z.invoke(Z.global(\"print\"), [Z.global(\"total\")]);",
                "Z.invoke(Z.global(\"print\"), [items]);",
                "Z.invoke(Z.global(\"print\"), [Z.get(Z.get(Z.global(\"scripts\"), \"other\"), \"value\")]);"),
                body(lines(
                        "print(total);",
                        "static items as IItemStack[] = [<a:b>];",
                        "print(items);",
                        "global total as int = 3;",
                        "global half as function(int)int = function(x as int) as int { return x / 2; };",
                        "print(scripts.other.value);")));
    }

    @Test
    void reservedAndClashingNamesAreRenamed() {
        assertEquals(lines(
                "let default_ = 1;",
                "let Z_ = 2;",
                "let new_ = Z.op(\"+\", default_, Z_);",
                "let __x_ = 4;",
                "Z.invoke(Z.global(\"print\"), [new_, __x_]);"),
                body(lines(
                        "val default = 1;",
                        "val Z = 2;",
                        "val new = default + Z;",
                        "val __x = 4;",
                        "print(new, __x);")));
    }

    @Test
    void redeclarationAndSelfShadowingGetFreshNames() {
        assertEquals(lines(
                "let a = 1;",
                "let a$1 = 2;",
                "Z.invoke(Z.global(\"print\"), [a$1]);",
                "let x = 1;",
                "{",
                "  let x$1 = Z.op(\"+\", x, 1);",
                "  Z.invoke(Z.global(\"print\"), [x$1]);",
                "}",
                "Z.invoke(Z.global(\"print\"), [x]);"),
                body(lines(
                        "val a = 1;",
                        "val a = 2;",
                        "print(a);",
                        "val x = 1;",
                        "{",
                        "  val x = x + 1;",
                        "  print(x);",
                        "}",
                        "print(x);")));
    }

    // ---- statements ----

    @Test
    void ifElseChains() {
        assertEquals(lines(
                "if (Z.truthy(Z.op(\">\", Z.global(\"a\"), 1))) {",
                "  Z.invoke(Z.global(\"print\"), [1]);",
                "} else if (Z.truthy(Z.global(\"b\"))) {",
                "  Z.invoke(Z.global(\"print\"), [2]);",
                "} else {",
                "  Z.invoke(Z.global(\"print\"), [3]);",
                "}",
                "if (!Z.truthy(Z.invoke(Z.global(\"isNull\"), [Z.global(\"c\")]))) {",
                "  return;",
                "}"),
                body(lines(
                        "if (a > 1) { print(1); } else if b print(2); else { print(3); }",
                        "if (!isNull(c)) return;")));
    }

    @Test
    void forLoops() {
        assertEquals(lines(
                "for (let i = 0; i < 10; i++) {",
                "  Z.invoke(Z.global(\"print\"), [i]);",
                "}",
                "for (let j = 1, __end1 = Z.get(Z.global(\"list\"), \"length\"); j < __end1; j++) {",
                "  continue;",
                "}",
                "for (const item of Z.iter(Z.get(Z.bracket(\"ore:x\"), \"items\"))) {",
                "  Z.call(Z.global(\"recipes\"), \"remove\", [item]);",
                "  break;",
                "}",
                "for (const __e2 of Z.entries(Z.global(\"map\"))) {",
                "  let k = __e2[0];",
                "  let v = __e2[1];",
                "  Z.invoke(Z.global(\"print\"), [k, v]);",
                "}"),
                body(lines(
                        "for i in 0 .. 10 { print(i); }",
                        "for j in 1 to list.length { continue; }",
                        "for item in <ore:x>.items { recipes.remove(item); break; }",
                        "for k, v in map print(k, v);")));
    }

    @Test
    void whileLoop() {
        assertEquals(lines(
                "let k = 0;",
                "while ((Z.truthy(Z.op(\"<\", k, 3)) && Z.truthy(Z.global(\"go\")))) {",
                "  k = Z.op(\"+\", k, 1);",
                "}"),
                body(lines(
                        "var k = 0;",
                        "while k < 3 && go {",
                        "  k += 1;",
                        "}")));
    }

    @Test
    void functionsAndLambdas() {
        assertEquals(lines(
                "Z.setStatic(\"t.zs\", \"add\", add);",
                "Z.setStatic(\"t.zs\", \"opt\", opt);",
                "Z.invoke(Z.global(\"print\"), [add(1, 2)]);",
                "function add(a, b) {",
                "  return Z.op(\"+\", a, b);",
                "}",
                "function opt(a, b) {",
                "  if (b === undefined) b = 5;",
                "  return add(a, b);",
                "}",
                "Z.call(Z.global(\"recipes\"), \"addShapeless\", [Z.bracket(\"a:b\"), [Z.bracket(\"c:d\")], function (out, ins, cInfo) {",
                "  return Z.call(out, \"withTag\", [Z.map([[\"x\", 1]])]);",
                "}]);",
                "let f = function (x) {",
                "  return x;",
                "};",
                "Z.invoke(f, [1]);"),
                body(lines(
                        "print(add(1, 2));",
                        "function add(a as int, b as int) as int { return a + b; }",
                        "function opt(a as int, b as int = 5) as int { return add(a, b); }",
                        "recipes.addShapeless(<a:b>, [<c:d>], function(out, ins, cInfo) { return out.withTag({x: 1}); });",
                        "val f = function (x as int) as int { return x; };",
                        "f(1);")));
    }

    @Test
    void overloadedFunctionsDispatchOnArgumentCountAndTypes() {
        assertEquals(lines(
                "Z.setStatic(\"t.zs\", \"show\", show);",
                "function show$1(a) {",
                "  Z.invoke(Z.global(\"print\"), [a]);",
                "}",
                "function show() {",
                "  switch (arguments.length) {",
                "    case 1:",
                "      if (Z.truthy(Z.op(\"instanceof\", arguments[0], \"string\"))) { return show$1.apply(null, arguments); }",
                "      return show$2.apply(null, arguments);",
                "    case 2: return show$3.apply(null, arguments);",
                "    default: return Z.unsupported(\"no overload of show takes this many arguments\", 1);",
                "  }",
                "}",
                "function show$2(a) {",
                "  show(Z.call(a, \"join\", [\",\"]));",
                "}",
                "function show$3(a, b) {",
                "  show(Z.op(\"~\", a, b));",
                "}",
                "show(\"x\", \"y\");"),
                body(lines(
                        "function show(a as string) { print(a); }",
                        "function show(a as string[]) { show(a.join(\",\")); }",
                        "function show(a as string, b as string) { show(a ~ b); }",
                        "show(\"x\", \"y\");")));
    }

    @Test
    void lambdaInLoopBindsLoopVariablesByValue() {
        assertEquals(lines(
                "for (const item of Z.iter(Z.global(\"items\"))) {",
                "  let tag = Z.get(item, \"tag\");",
                "  Z.call(Z.global(\"recipes\"), \"addShapeless\", [item, [item], (function (tag) { return function (out, ins, cInfo) {",
                "    return Z.call(out, \"withTag\", [tag]);",
                "  }; })(tag)]);",
                "  Z.call(Z.global(\"recipes\"), \"addShapeless\", [item, [item], (function (item) { return function (out, ins, cInfo) {",
                "    return item;",
                "  }; })(item)]);",
                "}"),
                body(lines(
                        "for item in items {",
                        "  val tag = item.tag;",
                        "  recipes.addShapeless(item, [item], function(out, ins, cInfo) { return out.withTag(tag); });",
                        "  recipes.addShapeless(item, [item], function(out, ins, cInfo) { return item; });",
                        "}")));
    }

    @Test
    void zenClass() {
        assertEquals(lines(
                "function Counter() {",
                "  const __this = Object.create(Counter.prototype);",
                "  __this.count = 0;",
                "  __this.name = null;",
                "  Counter.__new.apply(__this, arguments);",
                "  return __this;",
                "}",
                "Counter.__new = function (name) {",
                "  const __this = this;",
                "  __this.name = name;",
                "  Counter.made = Z.op(\"+\", Counter.made, 1);",
                "};",
                "Counter.prototype.add$1 = function () {",
                "  const __this = this;",
                "  return __this.add(1);",
                "};",
                "Counter.prototype.add$2 = function (n) {",
                "  const __this = this;",
                "  __this.count = Z.op(\"+\", __this.count, n);",
                "  Z.call(Z.global(\"items\"), \"forEach\", [function (x) {",
                "    __this.count = Z.op(\"+\", __this.count, 1);",
                "  }]);",
                "  return __this;",
                "};",
                "Counter.prototype.add = function () {",
                "  switch (arguments.length) {",
                "    case 0: return this.add$1.apply(this, arguments);",
                "    case 1: return this.add$2.apply(this, arguments);",
                "    default: return Z.unsupported(\"no overload of Counter.add takes this many arguments\", 6);",
                "  }",
                "};",
                "Counter.describe = function () {",
                "  return Z.op(\"~\", \"made \", Counter.made);",
                "};",
                "Counter.made = 0;",
                "Z.setStatic(\"t.zs\", \"Counter\", Counter);",
                "let c = new Counter(\"a\");",
                "Z.call(c, \"add\", [2]);",
                "Z.invoke(Z.global(\"print\"), [Z.get(c, \"count\"), Counter.made, Counter.describe()]);"),
                body(lines(
                        "zenClass Counter {",
                        "  var count as int = 0;",
                        "  val name as string;",
                        "  static made as int = 0;",
                        "  zenConstructor(name as string) { this.name = name; made += 1; }",
                        "  function add() as Counter { return add(1); }",
                        "  function add(n as int) as Counter {",
                        "    count += n;",
                        "    items.forEach(function(x) { this.count += 1; });",
                        "    return this;",
                        "  }",
                        "  static function describe() as string { return \"made \" ~ made; }",
                        "}",
                        "val c as Counter = Counter(\"a\");",
                        "c.add(2);",
                        "print(c.count, Counter.made, Counter.describe());")));
    }

    // ---- errors ----

    @Test
    void brokenStatementBecomesUnsupportedAndTheRestIsTranslated() {
        ZenTranslator.Result r = translate(lines(
                "print(1);",
                "val a = ;",
                "recipes.remove(<a:b>)",
                "if (x) { y = ; }",
                "print(2);"));
        assertEquals(List.of(
                new ZenTranslator.Diagnostic(2, "parse error: expected an expression, found ';'"),
                new ZenTranslator.Diagnostic(3, "parse error: expected ';' at the end of the line"),
                new ZenTranslator.Diagnostic(4, "parse error: expected an expression, found ';'")), r.diagnostics());
        assertEquals(lines(
                "Z.invoke(Z.global(\"print\"), [1]);",
                "Z.unsupported(\"val a = ;\", 2);",
                "Z.unsupported(\"recipes.remove(<a:b>)\", 3);",
                "if (Z.truthy(Z.global(\"x\"))) {",
                "  Z.unsupported(\"y = ;\", 4);",
                "}",
                "Z.invoke(Z.global(\"print\"), [2]);"), bodyOf(r.js()));
    }

    @Test
    void assignmentToUndeclaredNameIsUnsupported() {
        ZenTranslator.Result r = translate("foo = 5;\nval z = foo.bar = 2 + nope;\nprint(z);");
        assertEquals(List.of(new ZenTranslator.Diagnostic(1, "unsupported: assignment to foo, which is not declared in this script")),
                r.diagnostics());
        assertEquals(lines(
                "Z.unsupported(\"foo = 5;\", 1);",
                "let z = (Z.set(Z.global(\"foo\"), \"bar\", Z.op(\"+\", 2, Z.global(\"nope\"))));",
                "Z.invoke(Z.global(\"print\"), [z]);"), bodyOf(r.js()));
    }

    @Test
    void garbageNeverThrows() {
        for (String s : new String[]{"", "}", "{{{", "<", "val", "\"unterminated", "function", "zenClass X { var }", "for in", "@@@",
                "a.b.c(", "x = [1, 2", "{a: }", "<minecraft:stone", "import ;", "/* open", "#priority"}) {
            ZenTranslator.Result r = ZenTranslator.translate(s, "1.12.2", "g.zs");
            assertNull(RhinoCheck.syntaxError(r.js(), "g.js"), () -> s + " ->\n" + r.js());
        }
    }
}
