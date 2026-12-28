// Classes, fields and methods looked at from inside, and objects made up while the code runs.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", C = "Ljava/lang/Class;", T = "Ljava/lang/Throwable;";
const METHOD = "Ljava/lang/reflect/Method;", FIELD = "Ljava/lang/reflect/Field;", MAKER = "Ljava/lang/reflect/Constructor;", NOTE = "Ljava/lang/annotation/Annotation;";
const dots = (n) => (n.length === 1 ? { I: "int", J: "long", Z: "boolean", B: "byte", C: "char", S: "short", F: "float", D: "double", V: "void" }[n] || n : n.replace(/\//g, "."));
const typeOf = (t) => (t.name[0] === "[" || t.name.length === 1 ? null : J.load(t.name));
const shape = (t) => (t.name[0] === "[" ? t.name : t.name.length === 1 ? t.name : "L" + t.name + ";");
const back = (d) => J.type(d[0] === "L" ? d.slice(1, -1) : d);
const none = (kind, what) => J.error("java/lang/" + kind, what);
const list = (items, kind) => J.list(items, "[" + kind);
// The kinds between the brackets of a key.
const wants = (key) => (key.slice(key.indexOf("(") + 1, key.lastIndexOf(")")).match(/\[*(?:L[^;]+;|.)/g) || []).map(back);
J.wants = wants;

const fieldFrom = (k, key, access, desc) => ({ key, still: (access & 8) !== 0, access, owner: k, name: key.slice(key.lastIndexOf(".") + 1).split(":")[0], desc });
function findField(t, name) {
  const look = (k) => {
    const key = k.n + "." + name;
    for (const [at, access, desc] of (k.def && k.def.f) || []) if (at === key || at.startsWith(key + ":")) return fieldFrom(k, at, access, desc);
    for (const next of [...k.ifs, k.sup]) { const found = next && look(next); if (found) return found; }
    return null;
  };
  const type = typeOf(t);
  return type ? look(type) : null;
}
J.fieldOf = findField;
const field = (f) => Object.assign(new (J.c("java/lang/reflect/Field").N)(), { f });
const method = (type, key, access) => Object.assign(new (J.c("java/lang/reflect/Method").N)(), { type, key, access, still: (access & 8) !== 0, args: wants(key) });
const maker = (t, key, access) => Object.assign(new (J.c("java/lang/reflect/Constructor").N)(), { t, key, access, args: wants(key) });
J.method = method;
// What a class names itself. Classes written in JavaScript only have what they were given.
const named = (type) => (type.def && type.def.m) || [...Object.keys(type.p).filter((k) => k.includes("(")).map((k) => [k, 1]), ...Object.keys(type.s).filter((k) => k.includes("(")).map((k) => [k, 9])];
const plain = (type) => named(type).filter(([key]) => key[0] !== "<").map(([key, access]) => method(type, key, access));
function everyMethod(type) {
  const out = new Map();
  const walk = (k) => {
    if (!k || (type.a & 512 && k.n === "java/lang/Object")) return;
    for (const m of plain(k)) if (m.access & 1 && !out.has(m.key)) out.set(m.key, m);
    walk(k.sup);
    k.ifs.forEach(walk);
  };
  walk(type);
  return [...out.values()];
}
const makers = (type) => named(type).filter(([key]) => key.startsWith("<init>")).map(([key, access]) => maker(type, key, access));
function byName(name) {
  const n = name.replace(/\./g, "/");
  if (n[0] === "[") return J.type(n);
  if (!J.load(n)) throw none("ClassNotFoundException", name);
  return J.type(n);
}

// Files that came along in a JAR.
const packed = (name) => { const b = __jar_file(name); return b === undefined ? null : b; };
J.file = (name) => { const b = packed(name); return b === null ? null : J.of("java/io/ByteArrayInputStream", "([B)V", b); };
const place = (name) => (packed(name) === null ? null : J.of("java/net/URL", "(" + S + ")V", "jar:file:/source.jar!/" + name));
const places = (name) => { const url = place(name); return J.c("java/util/Collections").s["enumeration(Ljava/util/Collection;)Ljava/util/Enumeration;"](J.of("java/util/ArraysList", "([" + O + ")V", J.list(url ? [url] : []))); };
J.change("java/net/URL", { ["packed(" + S + ")Ljava/io/InputStream;"]: (name) => J.file(name) });
let loader = null;
J.loader = () => loader || (loader = new (J.c("java/lang/ClassLoader").N)());
J.def("java/lang/ClassLoader", { p: {
  "<init>()V"() {}, "<init>(Ljava/lang/ClassLoader;)V"() {}, ["loadClass(" + S + ")" + C]: byName, ["getResourceAsStream(" + S + ")Ljava/io/InputStream;"]: (name) => J.file(name), ["getResource(" + S + ")Ljava/net/URL;"]: place, ["getResources(" + S + ")Ljava/util/Enumeration;"]: places, "getParent()Ljava/lang/ClassLoader;": () => null,
}, st: { "getSystemClassLoader()Ljava/lang/ClassLoader;": () => J.loader(), ["getSystemResources(" + S + ")Ljava/util/Enumeration;"]: places, ["getSystemResourceAsStream(" + S + ")Ljava/io/InputStream;"]: (name) => J.file(name) } });
J.change("okhttp3/internal/publicsuffix/ResourcePublicSuffixList", { "listSource()Lokio/Source;"() { return J.of("okio/Buffer", "()V")["write([B)Lokio/Buffer;"](packed("okhttp3/internal/publicsuffix/PublicSuffixDatabase.list")); } });

const noNotes = { ["getAnnotations()[" + NOTE]: () => list([], NOTE), ["getDeclaredAnnotations()[" + NOTE]: () => list([], NOTE), ["getAnnotation(" + C + ")" + NOTE]: () => null, ["isAnnotationPresent(" + C + ")Z"]: () => 0 };
const inside = (type, name) => (name[0] === "/" ? name.slice(1) : type.name.slice(0, type.name.lastIndexOf("/") + 1) + name);
const pick = (all, name, args) => { const start = name + "(" + Array.from(args || []).map(shape).join("") + ")"; return all.find((m) => m.key.startsWith(start)); };
const classMethods = Object.assign({
  ["getName()" + S]() { return dots(this.name); }, ["getTypeName()" + S]() { return dots(this.name); }, ["getCanonicalName()" + S]() { return dots(this.name).replace(/\$/g, "."); }, ["toString()" + S]() { return "class " + dots(this.name); },
  ["getSimpleName()" + S]() { return dots(this.name).split(/[.$]/).pop(); }, ["getPackageName()" + S]() { return dots(this.name).split(".").slice(0, -1).join("."); },
  "isInterface()Z"() { const t = typeOf(this); return t && t.a & 512 ? 1 : 0; }, "isArray()Z"() { return this.name[0] === "[" ? 1 : 0; }, "isPrimitive()Z"() { return this.name.length === 1 ? 1 : 0; }, "isEnum()Z"() { const t = typeOf(this); return t && t.sup && t.sup.n === "java/lang/Enum" ? 1 : 0; }, "isAnonymousClass()Z"() { return /\$\d+$/.test(this.name) ? 1 : 0; }, "isLocalClass()Z"() { return 0; }, "isSynthetic()Z"() { return 0; }, "isMemberClass()Z"() { return /\$[^$\d][^$]*$/.test(this.name) ? 1 : 0; }, "isAnnotation()Z"() { return 0; },
  ["isInstance(" + O + ")Z"](o) { return J.is(o, this.name) ? 1 : 0; }, ["cast(" + O + ")" + O](o) { if (o !== null && !J.is(o, this.name)) throw none("ClassCastException", "Cannot cast to " + dots(this.name)); return o; },
  ["isAssignableFrom(" + C + ")Z"](o) { return J.fits(shape(o), shape(this)) ? 1 : 0; }, ["asSubclass(" + C + ")" + C](o) { if (!J.fits(shape(this), shape(o))) throw none("ClassCastException", "class " + dots(this.name)); return this; }, ["getSuperclass()" + C]() { const t = typeOf(this); return t && t.sup ? J.type(t.sup.n) : null; }, ["getInterfaces()[" + C]() { const t = typeOf(this); return list(t ? t.ifs.map((f) => J.type(f.n)) : [], C); },
  ["getComponentType()" + C]() { return this.name[0] === "[" ? back(this.name.slice(1)) : null; }, ["getEnumConstants()[" + O]() { return J.constants(this.name); }, "desiredAssertionStatus()Z"() { return 0; },
  "getClassLoader()Ljava/lang/ClassLoader;"() { return J.loader(); }, ["getResource(" + S + ")Ljava/net/URL;"](name) { return place(inside(this, name)); }, ["getResourceAsStream(" + S + ")Ljava/io/InputStream;"](name) { return J.file(inside(this, name)); },
  ["getEnclosingClass()" + C]() { const at = this.name.lastIndexOf("$"); return at > 0 && J.load(this.name.slice(0, at)) ? J.type(this.name.slice(0, at)) : null; }, ["getDeclaringClass()" + C]() { return this["getEnclosingClass()" + C](); }, "getModifiers()I"() { const t = typeOf(this); return t ? t.a : 1; },
  ["getDeclaredField(" + S + ")" + FIELD](name) { const f = findField(this, name); if (!f) throw none("NoSuchFieldException", name); return field(f); }, ["getField(" + S + ")" + FIELD](name) { return this["getDeclaredField(" + S + ")" + FIELD](name); },
  ["getDeclaredFields()[" + FIELD]() { const t = typeOf(this); return list(((t && t.def && t.def.f) || []).map(([key, access, desc]) => field(fieldFrom(t, key, access, desc))), FIELD); },
  ["getFields()[" + FIELD]() { const out = []; for (let t = typeOf(this); t; t = t.sup) for (const [key, access, desc] of (t.def && t.def.f) || []) if (access & 1) out.push(field(fieldFrom(t, key, access, desc))); return list(out, FIELD); },
  ["getMethods()[" + METHOD]() { const t = typeOf(this); return list(t ? everyMethod(t) : [], METHOD); }, ["getDeclaredMethods()[" + METHOD]() { const t = typeOf(this); return list(t ? plain(t) : [], METHOD); },
  ["getMethod(" + S + "[" + C + ")" + METHOD](name, args) { const t = typeOf(this), found = t && pick(everyMethod(t), name, args); if (!found) throw none("NoSuchMethodException", dots(this.name) + "." + name); return found; },
  ["getDeclaredMethod(" + S + "[" + C + ")" + METHOD](name, args) { const t = typeOf(this), found = t && pick(plain(t), name, args); return found || this["getMethod(" + S + "[" + C + ")" + METHOD](name, args); },
  ["getConstructors()[" + MAKER]() { const t = typeOf(this); return list(t ? makers(t).filter((m) => m.access & 1) : [], MAKER); }, ["getDeclaredConstructors()[" + MAKER]() { const t = typeOf(this); return list(t ? makers(t) : [], MAKER); },
  ["getConstructor([" + C + ")" + MAKER](args) { const t = typeOf(this), found = t && pick(makers(t), "<init>", args); if (!found) throw none("NoSuchMethodException", dots(this.name) + ".<init>"); return found; },
  ["getDeclaredConstructor([" + C + ")" + MAKER](args) { return this["getConstructor([" + C + ")" + MAKER](args); }, ["newInstance()" + O]() { return J.of(this.name, "()V"); },
}, noNotes);
J.def("java/lang/Class", { i: ["java/lang/reflect/Type", "java/lang/reflect/AnnotatedElement"], p: classMethods, st: { ["forName(" + S + ")" + C]: byName, ["forName(" + S + "ZLjava/lang/ClassLoader;)" + C]: byName } });

const open = Object.assign({ "setAccessible(Z)V"() {}, "isAccessible()Z"() { return 1; }, "isSynthetic()Z"() { return this.access & 4096 ? 1 : 0; }, "getModifiers()I"() { return this.access & 65535; } }, noNotes);
const loose = (args, kinds) => Array.from(args || [], (v, i) => (kinds[i].name.length === 1 ? J.unbox(v, kinds[i].name) : v));
const seen = (v, kind) => (kind === "V" ? null : kind.length === 1 ? J.box(v, kind) : v);
const inner = (run) => { try { return run(); } catch (e) { throw J.of("java/lang/reflect/InvocationTargetException", "(" + T + ")V", J.caught(e)); } };
const kindsOf = { ["getParameterTypes()[" + C]() { return list(this.args.slice(), C); }, "getParameterCount()I"() { return this.args.length; }, ["getExceptionTypes()[" + C]: () => list([], C), "isVarArgs()Z"() { return this.access & 128 ? 1 : 0; } };
const read = (f, o) => (f.still ? J.c(f.owner.n).s[f.key] : J.nn(o)[f.key]);
const write = (f, o, v) => { if (f.still) J.c(f.owner.n).s[f.key] = v; else J.nn(o)[f.key] = v; };
const fieldMethods = Object.assign({
  ["get(" + O + ")" + O](o) { return seen(read(this.f, o), this.f.desc); }, ["set(" + O + O + ")V"](o, v) { write(this.f, o, this.f.desc.length === 1 ? J.unbox(v, this.f.desc) : v); },
  ["getName()" + S]() { return this.f.name; }, ["getType()" + C]() { return back(this.f.desc); }, "getGenericType()Ljava/lang/reflect/Type;"() { return back(this.f.desc); }, ["getDeclaringClass()" + C]() { return J.type(this.f.owner.n); },
}, open, { "getModifiers()I"() { return this.f.access; } });
for (const [name, kind] of [["Boolean", "Z"], ["Int", "I"], ["Long", "J"], ["Float", "F"], ["Double", "D"], ["Byte", "B"], ["Char", "C"], ["Short", "S"]]) {
  fieldMethods["get" + name + "(" + O + ")" + kind] = function (o) { return read(this.f, o); };
  fieldMethods["set" + name + "(" + O + kind + ")V"] = function (o, v) { write(this.f, o, v); };
}
J.def("java/lang/reflect/Field", { i: ["java/lang/reflect/AnnotatedElement"], p: fieldMethods });
const answer = (key) => key.slice(key.lastIndexOf(")") + 1);
J.def("java/lang/reflect/Method", { i: ["java/lang/reflect/AnnotatedElement"], p: Object.assign({
  ["invoke(" + O + "[" + O + ")" + O](o, args) { const home = this.still ? J.c(this.type.n).s : J.nn(o), given = loose(args, this.args); return seen(inner(() => home[this.key](...given)), answer(this.key)); },
  ["getName()" + S]() { return this.key.split("(")[0]; }, ["getReturnType()" + C]() { return back(answer(this.key)); }, "getGenericReturnType()Ljava/lang/reflect/Type;"() { return back(answer(this.key)); }, ["getDeclaringClass()" + C]() { return J.type(this.type.n); }, "isDefault()Z"() { return this.type.a & 512 && !(this.access & 1032) ? 1 : 0; }, "isBridge()Z"() { return this.access & 64 ? 1 : 0; },
  ["equals(" + O + ")Z"](o) { return o !== null && o.key === this.key && o.type === this.type ? 1 : 0; }, "hashCode()I"() { return J.hash(this.key); }, ["toString()" + S]() { return dots(this.type.n) + "." + this.key; },
}, kindsOf, open, { ["isAnnotationPresent(" + C + ")Z"](kind) { return this.access & 65536 && kind.name === "android/webkit/JavascriptInterface" ? 1 : 0; } }) });
J.def("java/lang/reflect/Constructor", { i: ["java/lang/reflect/AnnotatedElement"], p: Object.assign({ ["newInstance([" + O + ")" + O](args) { const type = J.c(this.t.n), given = loose(args, this.args); return inner(() => J.make(type, this.key, given)); }, ["getDeclaringClass()" + C]() { return J.type(this.t.n); }, ["getName()" + S]() { return dots(this.t.n); } }, kindsOf, open) });
J.def("java/lang/reflect/Array", { st: {
  ["newInstance(" + C + "I)" + O]: (t, n) => J.array("[" + shape(t), n), ["getLength(" + O + ")I"]: (a) => a.length,
  ["get(" + O + "I)" + O]: (a, i) => { const kind = J.kind(a)[1]; return kind === "L" || kind === "[" ? J.at(a, i) : J.box(J.at(a, i), kind); }, ["set(" + O + "I" + O + ")V"]: (a, i, v) => { const kind = J.kind(a)[1]; J.at(a, i); a[i] = kind === "L" || kind === "[" ? v : J.unbox(v, kind); },
} });

// An object that has every method of some interfaces and hands each call to one place.
const HAND = "Ljava/lang/reflect/InvocationHandler;";
const asks = "invoke(" + O + METHOD + "[" + O + ")" + O;
let count = 0;
const doubles = new Map();
function double(names) {
  const known = doubles.get(names.join());
  if (known) return known;
  const name = "jdk/proxy/$Proxy" + count++, methods = {};
  const add = (m) => {
    if (m.still || methods[m.key]) return;
    const kind = answer(m.key);
    methods[m.key] = function (...args) {
      const out = this.hand[asks](this, m, args.length ? J.list(args.map((v, i) => seen(v, shape(m.args[i])))) : null);
      return kind === "V" ? undefined : kind.length === 1 ? J.unbox(out, kind) : out;
    };
  };
  const base = J.c("java/lang/Object");
  for (const key of ["hashCode()I", "equals(" + O + ")Z", "toString()" + S]) add(method(base, key, 1));
  for (const each of names) everyMethod(J.c(each)).forEach(add);
  J.def(name, { s: "java/lang/reflect/Proxy", i: names, p: methods });
  doubles.set(names.join(), name);
  return name;
}
J.def("java/lang/reflect/Proxy", { st: {
  ["newProxyInstance(Ljava/lang/ClassLoader;[" + C + HAND + ")" + O]: (from, faces, hand) => Object.assign(new (J.c(double(Array.from(faces, (f) => f.name))).N)(), { hand: J.nn(hand) }),
  ["isProxyClass(" + C + ")Z"]: (t) => (t.name.startsWith("jdk/proxy/") ? 1 : 0), ["getInvocationHandler(" + O + ")" + HAND]: (o) => o.hand,
} });
})(J);
