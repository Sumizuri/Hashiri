// A small Java machine: it loads classes when they are first used and turns each method into JavaScript on its first call.
(function (G) {
"use strict";
const J = {};
G.J = J;
const loaded = new Map();
const made = new Map();
const changes = new Map();
const evaluate = eval;

// Classes written here by hand instead of coming from a JAR.
J.def = function (name, def) { made.set(name, def); };
// Methods written here that replace the ones of a class from a JAR.
J.change = function (name, methods) { changes.set(name, Object.assign(changes.get(name) || {}, methods)); };
// A method written here that may still hand over to the one of the JAR.
J.around = function (name, key, make) { J.change(name, { [key]: { make } }); };

const STATIC = 8, NATIVE = 256, INTERFACE = 512, ABSTRACT = 1024;
const zero = { I: 0, S: 0, B: 0, C: 0, Z: 0, F: 0, D: 0, J: 0n };

// Code that was translated before, by class: what the class is made of, and its methods by their key.
const packs = new Map();
J.pack = function (all) {
  for (const name in all) {
    const [about, methods] = all[name], known = packs.get(name);
    if (known === undefined) { packs.set(name, { about, methods }); continue; }
    if (about !== undefined) known.about = about;
    Object.assign(known.methods, methods);
  }
};
const named = (method, name, key) => Object.defineProperty(method, "name", { value: name + "." + key.slice(0, key.indexOf("(")) });

function compile(name, key) {
  const pack = packs.get(name);
  // The name is what a stack trace shows.
  if (pack !== undefined && pack.methods[key] !== undefined) return named(pack.methods[key](J), name, key);
  const text = __jar_method(name, key);
  try { return named(evaluate(text)(J), name, key); } catch (e) { throw new Error(name + "." + key + ": " + e.message); }
}

// Asks a method that was not called yet for the function behind it.
const ONLY = {};
const behind = (method, name, key) => { if (method === undefined) throw J.error("java/lang/NoSuchMethodError", name + "." + key); return method.waits ? method(ONLY) : method; };

function lazy(name, key, home) {
  let real = null;
  const first = function (...args) {
    if (real === null) {
      real = compile(name, key);
      if (home[key] === first) home[key] = real;
    }
    return args[0] === ONLY ? real : real.apply(this, args);
  };
  first.waits = true;
  return first;
}

function missing(name, key) {
  return function () { throw J.error("java/lang/UnsatisfiedLinkError", name.replace(/\//g, ".") + "." + key); };
}

function link(name, def, hand) {
  const parent = def.s ? J.load(def.s) : null;
  if (def.s && !parent) throw J.error("java/lang/NoClassDefFoundError", def.s);
  const faces = (def.i || []).map((n) => J.load(n) || marker(n));
  const type = { n: name, a: def.a || 1, sup: parent, ifs: faces, st: 0, def, t: null, defaults: Object.create(null) };
  type.s = Object.create(parent ? parent.s : null);
  type.p = Object.create(parent ? parent.p : hand && hand.root || null);
  type.N = function () {};
  type.N.prototype = type.p;
  type.is = Object.assign(Object.create(null), parent && parent.is, ...faces.map((f) => f.is));
  type.is[name] = 1;
  type.p.$i = type.is;
  type.p.$c = type;
  const face = (type.a & INTERFACE) !== 0;
  for (const f of faces) {
    for (const key in f.defaults) {
      const now = type.p[key];
      const next = f.defaults[key];
      if (now === undefined || (now.$from && next.$from.is[now.$from.n])) {
        type.p[key] = next;
        type.defaults[key] = next;
      }
    }
  }
  const own = changes.get(name) || {};
  for (const [key, access] of def.m || []) {
    const home = access & STATIC ? type.s : type.p;
    if (own[key]) home[key] = own[key].make ? own[key].make(lazy(name, key, {})) : own[key];
    else if (access & ABSTRACT) { if (type.defaults[key]) delete type.p[key]; continue; }
    else if (access & NATIVE) home[key] = missing(name, key);
    else home[key] = lazy(name, key, home);
    if (face && !(access & STATIC)) { home[key].$from = type; type.defaults[key] = home[key]; }
  }
  for (const [key, access, desc, value] of def.f || []) {
    (access & STATIC ? type.s : type.p)[key] = value !== undefined ? value : desc in zero ? zero[desc] : null;
  }
  if (hand) {
    for (const key in hand.p) { type.p[key] = hand.p[key]; if (face) { type.p[key].$from = type; type.defaults[key] = hand.p[key]; } }
    Object.assign(type.s, hand.st);
    for (const key in hand.f) type.s[name + "." + key] = hand.f[key];
  }
  return type;
}

function marker(name) {
  const type = link(name, { a: INTERFACE, s: "java/lang/Object" });
  loaded.set(name, type);
  return type;
}

// The class of that name, or null when nobody has it.
J.load = function (name) {
  let type = loaded.get(name);
  if (type !== undefined) return type;
  const hand = made.get(name);
  if (hand) type = link(name, { s: name === "java/lang/Object" ? null : hand.s || "java/lang/Object", i: hand.i, a: hand.a }, hand);
  else {
    const pack = packs.get(name);
    let about = pack && pack.about;
    if (about === undefined) { const text = __jar_class(name); about = text == null ? null : evaluate("()=>(" + text + ")"); }
    type = about === null ? null : link(name, about());
  }
  loaded.set(name, type);
  return type;
};

function start(type) {
  if (type.st) return;
  type.st = 1;
  if (type.sup) start(type.sup);
  const hand = made.get(type.n);
  if (hand && hand.init) hand.init(type);
  const run = Object.getOwnPropertyDescriptor(type.s, "<clinit>()V");
  if (run) run.value();
  type.st = 2;
}

// The class of that name, ready to use.
J.c = function (name) {
  const type = J.load(name);
  if (type === null) throw J.error("java/lang/NoClassDefFoundError", name);
  if (type.st !== 2) start(type);
  return type;
};

// The static method, or the method of exactly this class, that translated code keeps at hand after its first call.
J.fixed = function (name, key) { return behind(J.c(name).s[key], name, key); };
J.own = function (name, key) { return behind(J.c(name).p[key], name, key); };

J.make = function (type, key, args) {
  const o = new type.N();
  o[key](...args);
  return o;
};
J.of = function (name, desc, ...args) { return J.make(J.c(name), "<init>" + desc, args); };

J.error = function (name, message) {
  let type = null;
  try { type = J.c(name); } catch (_) { type = J.c("java/lang/Error"); }
  const e = new type.N();
  J.c("java/lang/Throwable").p["<init>(Ljava/lang/String;)V"].call(e, message == null ? null : String(message));
  return e;
};

// Whatever JavaScript threw, as the error Java code expects.
J.caught = function (e) {
  if (e !== null && typeof e === "object" && e.$i && e.$i["java/lang/Throwable"]) return e;
  const text = e && e.message !== undefined ? String(e.message) : String(e);
  let kind = "java/lang/Error";
  if (e instanceof TypeError) kind = /not a function/.test(text) ? "java/lang/AbstractMethodError" : "java/lang/NullPointerException";
  else if (e instanceof RangeError) kind = /zero/.test(text) ? "java/lang/ArithmeticException" : "java/lang/StackOverflowError";
  else if (/stack/.test(text)) kind = "java/lang/StackOverflowError";
  const out = J.error(kind, text);
  out.js = e && e.stack;
  return out;
};

J.nn = function (o) { if (o == null) throw J.error("java/lang/NullPointerException"); return o; };

J.is = function (o, name) {
  if (o == null) return false;
  if (typeof o === "string") return textIs[name] === 1;
  const kinds = o.$i;
  if (kinds !== undefined) return kinds[name] === 1;
  if (name === "java/lang/Object" || name === "java/lang/Cloneable" || name === "java/io/Serializable") return true;
  return name[0] === "[" && fits(J.kind(o), name);
};
const textIs = { "java/lang/String": 1, "java/lang/Object": 1, "java/lang/CharSequence": 1, "java/lang/Comparable": 1, "java/io/Serializable": 1 };

function fits(from, to) {
  if (from === to || to === "java/lang/Object") return true;
  if (from[0] !== "[" || to[0] !== "[") {
    if (from[0] === "[" || to[0] === "[" || from[0] !== "L" || to[0] !== "L") return to === "Ljava/lang/Object;" && (from[0] === "[" || from[0] === "L");
    const a = from.slice(1, -1), b = to.slice(1, -1);
    if (b === "java/lang/Object") return true;
    if (a === "java/lang/String") return textIs[b] === 1;
    const type = J.load(a);
    return type !== null && type.is[b] === 1;
  }
  return fits(from.slice(1), to.slice(1));
}
J.fits = fits;

J.Bools = class Bools extends Int8Array {};
const kinds = new Map([[Int8Array, "[B"], [Int16Array, "[S"], [Uint16Array, "[C"], [Int32Array, "[I"], [Float32Array, "[F"], [Float64Array, "[D"], [BigInt64Array, "[J"], [J.Bools, "[Z"]]);
J.kind = function (o) { return Array.isArray(o) ? o.$t || "[Ljava/lang/Object;" : kinds.get(o.constructor) || null; };
const makers = { B: Int8Array, S: Int16Array, C: Uint16Array, I: Int32Array, F: Float32Array, D: Float64Array, J: BigInt64Array, Z: J.Bools };

// A new array of a kind such as "[I" or "[Ljava/lang/String;".
J.array = function (kind, size) {
  if (size < 0) throw J.error("java/lang/NegativeArraySizeException", String(size));
  const Maker = makers[kind[1]];
  if (Maker) return new Maker(size);
  const out = new Array(size).fill(null);
  out.$t = kind;
  return out;
};
J.list = function (items, kind) { items.$t = kind || "[Ljava/lang/Object;"; return items; };
J.grid = function (kind, sizes) {
  const out = J.array(kind, sizes[0]);
  if (sizes.length > 1) for (let i = 0; i < out.length; i++) out[i] = J.grid(kind.slice(1), sizes.slice(1));
  return out;
};
J.at = function (array, at) {
  if (at < 0 || at >= array.length) throw J.error("java/lang/ArrayIndexOutOfBoundsException", "Index " + at + " out of bounds for length " + array.length);
  return array[at];
};

J.div = function (a, b) {
  if (typeof a === "bigint") {
    if (b === 0n) throw J.error("java/lang/ArithmeticException", "/ by zero");
    return BigInt.asIntN(64, a / b);
  }
  if (b === 0) throw J.error("java/lang/ArithmeticException", "/ by zero");
  return (a / b) | 0;
};
J.rem = function (a, b) {
  if (b == 0) throw J.error("java/lang/ArithmeticException", "/ by zero");
  return typeof a === "bigint" ? a % b : (a % b) | 0;
};
J.order = function (a, b, odd) { return a > b ? 1 : a < b ? -1 : a === b ? 0 : odd; };
J.whole = function (v) { return v !== v ? 0 : v >= 2147483647 ? 2147483647 : v <= -2147483648 ? -2147483648 : v | 0; };
const MOST = 9223372036854775807n, LEAST = -9223372036854775808n;
J.long = function (v) { return v !== v ? 0n : v >= 9223372036854775807 ? MOST : v <= -9223372036854775808 ? LEAST : BigInt(Math.trunc(v)); };

J.same = function (a, b) {
  if (a === b) return true;
  if (a == null || b == null || typeof a === "string") return false;
  return !!a["equals(Ljava/lang/Object;)Z"](b);
};
J.str = function (o) { return o == null ? "null" : typeof o === "string" ? o : o["toString()Ljava/lang/String;"](); };
J.hash = function (o) { return o == null ? 0 : o["hashCode()I"](); };

// Turns one method interface into a maker of objects that run a function.
J.face = function (name, key) {
  if (J.load(name) === null) marker(name);
  const type = link(name + "$$made", { s: "java/lang/Object", i: [name], a: 1 });
  return function (run) {
    const o = new type.N();
    o[key] = run;
    return o;
  };
};

const boxes = { I: "java/lang/Integer", J: "java/lang/Long", D: "java/lang/Double", F: "java/lang/Float", Z: "java/lang/Boolean", C: "java/lang/Character", B: "java/lang/Byte", S: "java/lang/Short" };
J.boxes = boxes;
J.box = function (v, kind) { return J.c(boxes[kind]).s.box(v); };
J.unbox = function (o, kind) {
  if (o == null) throw J.error("java/lang/NullPointerException");
  if (kind === "J") return typeof o.v === "bigint" ? o.v : BigInt(o.v);
  return typeof o.v === "bigint" ? Number(o.v) : o.v;
};

// Java keeps one Class object for each class.
const types = new Map();
J.type = function (name) {
  let t = types.get(name);
  if (!t) {
    t = new (J.c("java/lang/Class").N)();
    t.name = name;
    types.set(name, t);
  }
  return t;
};
J.typeOf = function (o) {
  if (typeof o === "string") return J.type("java/lang/String");
  return J.type(o.$c ? o.$c.n.replace(/\$\$made$/, "") : J.kind(o));
};

let ids = 0;
const idOf = new WeakMap();
J.id = function (o) {
  let id = idOf.get(o);
  if (id === undefined) { id = (Math.imul(++ids, 0x9e3779b1) >>> 4) | 0; idOf.set(o, id); }
  return id;
};

// Work that waits for its turn, run one piece after another.
const queue = [];
let timers = [];
let order = 0;
// Whether the piece that runs now belongs to the main thread of the phone. Some code refuses to wait there.
J.onMain = false;
const go = (job) => {
  const was = J.onMain;
  J.onMain = job.main;
  try { job.run(); } finally { J.onMain = was; }
};
J.post = function (run, main = false) { queue.push({ run, main }); };
J.later = function (millis, run, main = false) {
  const timer = { at: Date.now() + millis, order: order++, run, main };
  timers.push(timer);
  timers.sort((a, b) => a.at - b.at || a.order - b.order);
  return timer;
};
J.forget = function (timer) { timers = timers.filter((t) => t !== timer); };
// Open web pages, each with the one that hears what happens in it.
const pages = new Map();
J.pages = pages;
// How much work still waits for the main thread of the phone.
J.due = 0;
// A phone asks for the files of a page and lets the page call in away from its main thread.
const aside = new Set(["asks", "call"]);
// Sleeps, or hears what the open pages have to say, which ends the sleep early.
const rest = (ms) => {
  if (!pages.size) { __jar_wait(ms); return true; }
  const news = JSON.parse(__jar_web_wait(Math.min(ms, 60000)));
  for (const [number, ...words] of news) J.post(() => { const hears = pages.get(+number); if (hears) hears(words); }, !aside.has(words[0]));
  return news.length > 0;
};
// One piece of waiting work, or a short sleep when nothing is due.
J.turn = function (most) {
  if (queue.length) { go(queue.shift()); return; }
  const wait = Math.min(most, timers.length ? timers[0].at - Date.now() : most);
  if (timers.length && timers[0].at <= Date.now()) go(timers.shift());
  else if (wait >= 1e8) throw J.error("java/lang/IllegalStateException", "this waits for something that never comes");
  else if (wait > 0) rest(Math.ceil(wait));
};
// Runs waiting work until done says it is enough, sleeping when the next piece is not due yet.
J.pump = function (done) {
  let quiet = 0;
  while (!done()) {
    if (queue.length) { go(queue.shift()); continue; }
    if (!timers.length && pages.size && (rest(60000) || quiet++ < 2)) continue;
    if (!timers.length) throw J.error("java/lang/IllegalStateException", "nothing is left to run, but the answer never came");
    const wait = timers[0].at - Date.now();
    if (wait > 0) rest(wait);
    else go(timers.shift());
  }
};
})(globalThis);
