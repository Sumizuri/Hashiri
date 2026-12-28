// The heart of java.lang: objects, text, numbers and errors.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", Q = "Ljava/lang/CharSequence;", SB = "Ljava/lang/StringBuilder;";
const bad = (at, size) => J.error("java/lang/StringIndexOutOfBoundsException", "index " + at + ", length " + size);

// Interfaces that only say what a class can do.
for (const name of ["Runnable", "CharSequence", "Comparable", "Cloneable", "Appendable"]) J.def("java/lang/" + name, { a: 1537 });
J.def("java/io/Serializable", { a: 1537 });

J.def("java/lang/Object", {
  root: { toString() { return J.str(this); } },
  p: {
    "<init>()V"() {},
    ["equals(" + O + ")Z"](o) { return this === o ? 1 : 0; },
    "hashCode()I"() { return J.id(this); },
    ["toString()" + S]() { return this.$c.n.replace(/\//g, ".") + "@" + J.hash(this).toString(16); },
    "getClass()Ljava/lang/Class;"() { return J.typeOf(this); },
    ["clone()" + O]() { return Object.assign(new (this.$c.N)(), this); },
    "notify()V"() {}, "notifyAll()V"() {}, "wait()V"() {}, "finalize()V"() {},
  },
});

function put(proto, methods) {
  for (const key of Object.keys(methods)) Object.defineProperty(proto, key, { value: methods[key], enumerable: false, writable: true, configurable: true });
}

const hashes = new Map();
function textHash(s) {
  if (s.length < 24) { let h = 0; for (let i = 0; i < s.length; i++) h = (Math.imul(h, 31) + s.charCodeAt(i)) | 0; return h; }
  let h = hashes.get(s);
  if (h === undefined) {
    h = 0;
    for (let i = 0; i < s.length; i++) h = (Math.imul(h, 31) + s.charCodeAt(i)) | 0;
    if (hashes.size > 2000) hashes.clear();
    hashes.set(s, h);
  }
  return h;
}
const compareText = (a, b) => {
  const n = Math.min(a.length, b.length);
  for (let i = 0; i < n; i++) { const d = a.charCodeAt(i) - b.charCodeAt(i); if (d) return d; }
  return a.length - b.length;
};
const trimmed = (s) => { let a = 0, b = s.length; while (a < b && s.charCodeAt(a) <= 32) a++; while (b > a && s.charCodeAt(b - 1) <= 32) b--; return s.slice(a, b); };
const chars = (s) => { const out = new Uint16Array(s.length); for (let i = 0; i < s.length; i++) out[i] = s.charCodeAt(i); return out; };
Object.assign(J, { trimmed, chars });
const fromChars = (a, from, count) => { let out = ""; for (let i = from; i < from + count; i += 8192) out += String.fromCharCode.apply(null, a.subarray(i, Math.min(i + 8192, from + count))); return out; };
J.fromChars = fromChars;
const cut = (s, a, b) => { if (a < 0 || b > s.length || a > b) throw J.error("java/lang/StringIndexOutOfBoundsException", "begin " + a + ", end " + b + ", length " + s.length); return s.slice(a, b); };
const letter = (c) => c > 65535 ? String.fromCodePoint(c) : String.fromCharCode(c);
const region = (a, no, at, b, from, n) => {
  if (at < 0 || from < 0 || at + n > a.length || from + n > b.length) return 0;
  const x = a.substr(at, n), y = b.substr(from, n);
  return x === y || (no && x.toLowerCase() === y.toLowerCase()) ? 1 : 0;
};
const list = (items) => J.list(items, "[" + S);
const pattern = (p) => J.c("java/util/regex/Pattern").s["compile(" + S + ")Ljava/util/regex/Pattern;"](p);

put(String.prototype, {
  "length()I"() { return this.length; },
  "isEmpty()Z"() { return this.length === 0 ? 1 : 0; },
  "isBlank()Z"() { return this.trim() === "" ? 1 : 0; },
  "charAt(I)C"(i) { const c = this.charCodeAt(i); if (c !== c) throw bad(i, this.length); return c; },
  "codePointAt(I)I"(i) { const c = this.codePointAt(i); if (c === undefined) throw bad(i, this.length); return c; },
  "offsetByCodePoints(II)I"(at, n) { const step = n < 0 ? -1 : 1; for (; n !== 0; n -= step) { const i = step > 0 ? at : at - 1; if (i < 0 || i >= this.length) throw J.error("java/lang/IndexOutOfBoundsException", ""); const c = this.charCodeAt(i), d = this.charCodeAt(i + step); at += (step > 0 ? c >= 0xd800 && c < 0xdc00 && d >= 0xdc00 && d < 0xe000 : c >= 0xdc00 && c < 0xe000 && d >= 0xd800 && d < 0xdc00) ? 2 * step : step; } return at; },
  "codePointCount(II)I"(a, b) { return [...this.slice(a, b)].length; },
  ["equals(" + O + ")Z"](o) { return this === o ? 1 : 0; },
  ["contentEquals(" + Q + ")Z"](o) { return this === J.str(o) ? 1 : 0; },
  ["equalsIgnoreCase(" + S + ")Z"](o) { return o !== null && this.length === o.length && this.toLowerCase() === o.toLowerCase() ? 1 : 0; },
  "hashCode()I"() { return textHash(this); },
  ["toString()" + S]() { return this; },
  "getClass()Ljava/lang/Class;"() { return J.type("java/lang/String"); },
  ["compareTo(" + S + ")I"](o) { return compareText(this, o); },
  ["compareTo(" + O + ")I"](o) { return compareText(this, o); },
  ["compareToIgnoreCase(" + S + ")I"](o) { return compareText(this.toLowerCase(), o.toLowerCase()); },
  ["substring(I)" + S](a) { return cut(this, a, this.length); },
  ["substring(II)" + S](a, b) { return cut(this, a, b); },
  ["subSequence(II)" + Q](a, b) { return cut(this, a, b); },
  "indexOf(I)I"(c) { return this.indexOf(letter(c)); },
  "indexOf(II)I"(c, from) { return this.indexOf(letter(c), from); },
  ["indexOf(" + S + ")I"](s) { return this.indexOf(s); },
  ["indexOf(" + S + "I)I"](s, from) { return this.indexOf(s, from); },
  "lastIndexOf(I)I"(c) { return this.lastIndexOf(letter(c)); },
  "lastIndexOf(II)I"(c, from) { return from < 0 ? -1 : this.lastIndexOf(letter(c), from); },
  ["lastIndexOf(" + S + ")I"](s) { return this.lastIndexOf(s); },
  ["lastIndexOf(" + S + "I)I"](s, from) { return from < 0 ? -1 : this.lastIndexOf(s, from); },
  ["contains(" + Q + ")Z"](s) { return this.includes(J.str(s)) ? 1 : 0; },
  ["startsWith(" + S + ")Z"](s) { return this.startsWith(s) ? 1 : 0; },
  ["startsWith(" + S + "I)Z"](s, at) { return at >= 0 && this.startsWith(s, at) ? 1 : 0; },
  ["endsWith(" + S + ")Z"](s) { return this.endsWith(s) ? 1 : 0; },
  ["stripLeading()" + S]() { return this.replace(/^\s+/, ""); }, ["stripTrailing()" + S]() { return this.replace(/\s+$/, ""); }, ["trim()" + S]() { return trimmed(this); },
  ["strip()" + S]() { return this.trim(); },
  ["toLowerCase()" + S]() { return this.toLowerCase(); },
  ["toLowerCase(Ljava/util/Locale;)" + S]() { return this.toLowerCase(); },
  ["toUpperCase()" + S]() { return this.toUpperCase(); },
  ["toUpperCase(Ljava/util/Locale;)" + S]() { return this.toUpperCase(); },
  ["replace(CC)" + S](a, b) { return this.split(letter(a)).join(letter(b)); },
  ["replace(" + Q + Q + ")" + S](a, b) { return this.split(J.str(a)).join(J.str(b)); },
  ["replaceAll(" + S + S + ")" + S](p, w) { return pattern(p).with(this, w, true); },
  ["replaceFirst(" + S + S + ")" + S](p, w) { return pattern(p).with(this, w, false); },
  ["matches(" + S + ")Z"](p) { return pattern(p).whole(this) ? 1 : 0; },
  ["split(" + S + ")[" + S](p) { return list(pattern(p).cut(this, 0)); },
  ["split(" + S + "I)[" + S](p, n) { return list(pattern(p).cut(this, n)); },
  ["concat(" + S + ")" + S](s) { return this + s; },
  ["intern()" + S]() { return this; },
  ["repeat(I)" + S](n) { return this.repeat(n); },
  "toCharArray()[C"() { return chars(this); },
  "getChars(II[CI)V"(a, b, out, at) { for (let i = a; i < b; i++) out[at++] = this.charCodeAt(i); },
  "getBytes()[B"() { return J.encode(this, "UTF-8"); },
  ["getBytes(" + S + ")[B"](name) { return J.encode(this, name); },
  "getBytes(Ljava/nio/charset/Charset;)[B"(set) { return J.encode(this, set.name); },
  ["regionMatches(I" + S + "II)Z"](at, o, from, n) { return region(this, 0, at, o, from, n); },
  ["regionMatches(ZI" + S + "II)Z"](no, at, o, from, n) { return region(this, no, at, o, from, n); },
});

// What "new String(...)" gives, by what goes in.
J.text = {
  "()V": () => "",
  ["(" + S + ")V"]: (s) => s,
  "([C)V": (a) => fromChars(a, 0, a.length),
  "([CII)V": (a, from, n) => fromChars(a, from, n),
  "([B)V": (b) => J.decode(b, "UTF-8"),
  "([BLjava/nio/charset/Charset;)V": (b, set) => J.decode(b, set.name),
  ["([B" + S + ")V"]: (b, name) => J.decode(b, name),
  "([BIILjava/nio/charset/Charset;)V": (b, from, n, set) => J.decode(b.subarray(from, from + n), set.name),
  "([BII)V": (b, from, n) => J.decode(b.subarray(from, from + n), "UTF-8"),
  "([III)V": (a, from, n) => { let s = ""; for (let i = from; i < from + n; i++) s += String.fromCodePoint(a[i]); return s; },
  "(Ljava/lang/StringBuilder;)V": (b) => b.v,
};

J.doubleText = function (d) {
  if (d !== d) return "NaN";
  if (d === Infinity) return "Infinity";
  if (d === -Infinity) return "-Infinity";
  if (d === 0) return 1 / d < 0 ? "-0.0" : "0.0";
  return shown(d, String(Math.abs(d)));
};
J.floatText = function (f) {
  if (f !== f || !isFinite(f) || f === 0) return J.doubleText(f);
  let text = "";
  for (let n = 1; n <= 9; n++) { text = Math.abs(f).toPrecision(n); if (Math.fround(Number(text)) === Math.abs(f)) break; }
  return shown(f, String(Number(text)));
};
function shown(d, text) {
  const size = Math.abs(d), sign = d < 0 ? "-" : "";
  if (size >= 1e-3 && size < 1e7) return sign + (text.includes(".") ? text : text + ".0");
  const [digits, power] = Number(text).toExponential().split("e");
  return sign + (digits.includes(".") ? digits : digits + ".0") + "E" + Number(power);
}

const textStatics = {};
for (const [k, show] of [["I", (v) => "" + v], ["J", (v) => "" + v], ["Z", (v) => (v ? "true" : "false")], ["C", letter], ["D", J.doubleText], ["F", J.floatText], [O, J.str], ["[C", (a) => fromChars(a, 0, a.length)]]) textStatics["valueOf(" + k + ")" + S] = show;
J.def("java/lang/String", {
  i: ["java/lang/CharSequence", "java/lang/Comparable"],
  f: { CASE_INSENSITIVE_ORDER: null },
  st: Object.assign(textStatics, {
    ["copyValueOf([C)" + S]: (a) => fromChars(a, 0, a.length),
    ["format(" + S + "[" + O + ")" + S]: (f, a) => format(f, a),
    ["format(Ljava/util/Locale;" + S + "[" + O + ")" + S]: (l, f, a) => format(f, a),
    ["join(" + Q + "[" + Q + ")" + S]: (by, items) => items.map(J.str).join(J.str(by)),
    ["join(" + Q + "Ljava/lang/Iterable;)" + S]: (by, items) => J.each(items).map(J.str).join(J.str(by)),
  }),
  init(type) {
    type.s["java/lang/String.CASE_INSENSITIVE_ORDER"] = J.face("java/util/Comparator", "compare(" + O + O + ")I")((a, b) => compareText(a.toLowerCase(), b.toLowerCase()));
  },
});

// Every item of something Java can loop over.
J.each = function (items) {
  const out = [];
  for (const it = items["iterator()Ljava/util/Iterator;"](); it["hasNext()Z"]();) out.push(it["next()" + O]());
  return out;
};

function format(text, args) {
  let next = 0;
  return text.replace(/%(?:(\d+)\$)?([-#+ 0,(]*)(\d+)?(?:\.(\d+))?([a-zA-Z%])/g, (_, place, flags, width, digits, kind) => {
    if (kind === "%") return "%";
    if (kind === "n") return "\n";
    const v = args[place ? place - 1 : next++];
    let out;
    if (v == null) out = "null";
    else if (kind === "d") { out = String(v.v); if (flags.includes(",")) out = out.replace(/\B(?=(\d{3})+(?!\d))/g, ","); if (flags.includes("+") && !out.startsWith("-")) out = "+" + out; }
    else if (kind === "x" || kind === "X") out = (typeof v.v === "bigint" ? BigInt.asUintN(64, v.v) : v.$i["java/lang/Byte"] ? v.v & 255 : v.v >>> 0).toString(16);
    else if (kind === "f") out = fixed(Number(v.v), digits === undefined ? 6 : Number(digits));
    else if (kind === "c") out = letter(v.v);
    else { out = J.str(v); if (digits !== undefined) out = out.slice(0, Number(digits)); }
    if (kind === "X" || kind === "S") out = out.toUpperCase();
    if (width) {
      const n = Number(width);
      if (flags.includes("-")) out = out.padEnd(n);
      else if (flags.includes("0")) out = out[0] === "-" ? "-" + out.slice(1).padStart(n - 1, "0") : out.padStart(n, "0");
      else out = out.padStart(n);
    }
    return out;
  });
}
const fixed = (v, n) => v.toFixed(n);

const B = "java/lang/StringBuilder";
const add = (show) => function (v) { this.v += show ? show(v) : v; return this; };
const builder = {
  "<init>()V"() { this.v = ""; },
  "<init>(I)V"() { this.v = ""; },
  ["<init>(" + S + ")V"](s) { this.v = s; },
  ["<init>(" + Q + ")V"](s) { this.v = J.str(s); },
  "length()I"() { return this.v.length; },
  "isEmpty()Z"() { return this.v.length === 0 ? 1 : 0; },
  "capacity()I"() { return this.v.length + 16; },
  "ensureCapacity(I)V"() {}, "trimToSize()V"() {},
  "charAt(I)C"(i) { const c = this.v.charCodeAt(i); if (c !== c) throw bad(i, this.v.length); return c; },
  "codePointAt(I)I"(i) { return this.v.codePointAt(i); },
  ["toString()" + S]() { return this.v; },
  ["subSequence(II)" + Q](a, b) { return cut(this.v, a, b); },
  ["substring(I)" + S](a) { return cut(this.v, a, this.v.length); },
  ["substring(II)" + S](a, b) { return cut(this.v, a, b); },
  "setLength(I)V"(n) { this.v = n <= this.v.length ? this.v.slice(0, n) : this.v.padEnd(n, "\0"); },
  "setCharAt(IC)V"(i, c) { this.v = this.v.slice(0, i) + letter(c) + this.v.slice(i + 1); },
  ["indexOf(" + S + ")I"](s) { return this.v.indexOf(s); },
  ["indexOf(" + S + "I)I"](s, from) { return this.v.indexOf(s, from); },
  ["lastIndexOf(" + S + ")I"](s) { return this.v.lastIndexOf(s); },
  ["compareTo(" + O + ")I"](o) { return compareText(this.v, o.v); },
};
for (const name of [B, "java/lang/StringBuffer"]) {
  const R = "L" + name + ";";
  const own = {};
  const show = { I: null, J: null, Z: (v) => (v ? "true" : "false"), C: letter, D: J.doubleText, F: J.floatText, [S]: null, [O]: J.str, [Q]: J.str, "Ljava/lang/StringBuffer;": J.str, "[C": (a) => fromChars(a, 0, a.length) };
  for (const k in show) {
    own["append(" + k + ")" + R] = add(show[k]);
    own["insert(I" + k + ")" + R] = function (at, v) { this.v = this.v.slice(0, at) + (show[k] ? show[k](v) : v) + this.v.slice(at); return this; };
  }
  own["append(" + Q + ")Ljava/lang/Appendable;"] = add(J.str);
  own["append(C)Ljava/lang/Appendable;"] = add(letter);
  own["append(" + Q + "II)Ljava/lang/Appendable;"] = own["append(" + Q + "II)" + R] = function (s, a, b) { this.v += J.str(s).slice(a, b); return this; };
  own["append([CII)" + R] = function (a, from, n) { this.v += fromChars(a, from, n); return this; };
  own["appendCodePoint(I)" + R] = add((c) => String.fromCodePoint(c));
  own["delete(II)" + R] = function (a, b) { this.v = this.v.slice(0, a) + this.v.slice(Math.max(a, b)); return this; };
  own["deleteCharAt(I)" + R] = function (i) { if (i < 0 || i >= this.v.length) throw bad(i, this.v.length); this.v = this.v.slice(0, i) + this.v.slice(i + 1); return this; };
  own["replace(II" + S + ")" + R] = function (a, b, s) { this.v = this.v.slice(0, a) + s + this.v.slice(b); return this; };
  own["getChars(II[CI)V"] = function (a, b, out, at) { for (let i = a; i < b; i++) out[at + i - a] = this.v.charCodeAt(i); };
  own["reverse()" + R] = function () { this.v = [...this.v].reverse().join(""); return this; };
  J.def(name, { i: ["java/lang/CharSequence", "java/lang/Appendable", "java/lang/Comparable"], p: Object.assign({}, builder, own) });
}

// Arrays are objects too in Java.
const arrayMethods = {
  ["clone()" + O]() { const out = this.slice(); if (this.$t) out.$t = this.$t; return out; },
  "getClass()Ljava/lang/Class;"() { return J.typeOf(this); },
  "hashCode()I"() { return J.id(this); },
  ["equals(" + O + ")Z"](o) { return this === o ? 1 : 0; },
  ["toString()" + S]() { return J.kind(this).replace(/\//g, ".") + "@" + J.id(this).toString(16); },
};
put(Array.prototype, arrayMethods);
put(Object.getPrototypeOf(Int8Array.prototype), arrayMethods);

// Errors. The words of one come from its class when it has none of its own.
const T = "Ljava/lang/Throwable;";
J.def("java/lang/Throwable", {
  p: {
    "<init>()V"() { this.set(null, null); }, ["<init>(" + O + ")V"](m) { this.set(J.str(m), null); }, ["<init>(" + S + ")V"](m) { this.set(m, null); }, ["<init>(" + S + T + ")V"](m, c) { this.set(m, c); }, ["<init>(" + T + ")V"](c) { this.set(c === null ? null : J.str(c), c); },
    ["<init>(" + S + T + "ZZ)V"](m, c) { this.set(m, c); },
    set(m, c) { this.m = m; this.cause = c; this.more = null; if (J.traces) this.js = new Error().stack; },
    ["getMessage()" + S]() { return this.m; }, ["getLocalizedMessage()" + S]() { return this["getMessage()" + S](); }, ["getCause()" + T]() { return this.cause; },
    ["initCause(" + T + ")" + T](c) { this.cause = c; return this; }, ["fillInStackTrace()" + T]() { return this; },
    "getStackTrace()[Ljava/lang/StackTraceElement;"() { return J.array("[Ljava/lang/StackTraceElement;", 0); }, "setStackTrace([Ljava/lang/StackTraceElement;)V"() {},
    ["addSuppressed(" + T + ")V"](e) { (this.more || (this.more = [])).push(e); }, ["getSuppressed()[" + T]() { return J.list((this.more || []).slice(), "[" + T); },
    "printStackTrace(Ljava/io/PrintStream;)V"() { console.error(J.str(this)); }, "printStackTrace(Ljava/io/PrintWriter;)V"(to) { to["print(" + S + ")V"](J.str(this) + "\n"); }, "printStackTrace()V"() { console.error(J.str(this)); },
    ["toString()" + S]() { const m = this["getLocalizedMessage()" + S](); return this.$c.n.replace(/\//g, ".") + (m === null ? "" : ": " + m); },
  },
});
const errors = {
  "java/lang/Throwable": "java/lang/Exception java/lang/Error",
  "java/lang/Exception": "java/lang/RuntimeException java/lang/CloneNotSupportedException java/lang/InterruptedException java/lang/ReflectiveOperationException java/io/IOException java/util/concurrent/ExecutionException java/util/concurrent/TimeoutException java/security/GeneralSecurityException java/util/zip/DataFormatException",
  "java/lang/ReflectiveOperationException": "java/lang/ClassNotFoundException java/lang/NoSuchMethodException java/lang/NoSuchFieldException java/lang/IllegalAccessException java/lang/InstantiationException",
  "java/lang/Error": "java/lang/LinkageError java/lang/AssertionError java/lang/VirtualMachineError", "java/lang/VirtualMachineError": "java/lang/OutOfMemoryError java/lang/StackOverflowError",
  "java/lang/LinkageError": "java/lang/NoClassDefFoundError java/lang/IncompatibleClassChangeError java/lang/UnsatisfiedLinkError java/lang/ExceptionInInitializerError", "java/lang/IncompatibleClassChangeError": "java/lang/NoSuchMethodError java/lang/NoSuchFieldError java/lang/AbstractMethodError",
  "java/lang/RuntimeException": "java/lang/IllegalArgumentException java/lang/IllegalStateException java/lang/NullPointerException java/lang/ClassCastException java/lang/IndexOutOfBoundsException java/lang/ArithmeticException java/lang/UnsupportedOperationException java/lang/NegativeArraySizeException java/lang/ArrayStoreException java/lang/SecurityException java/util/ConcurrentModificationException java/util/NoSuchElementException java/util/EmptyStackException java/util/concurrent/RejectedExecutionException java/time/DateTimeException",
  "java/lang/IllegalStateException": "java/util/concurrent/CancellationException", "java/lang/IllegalArgumentException": "java/lang/NumberFormatException java/security/InvalidParameterException java/util/regex/PatternSyntaxException java/nio/charset/UnsupportedCharsetException java/nio/charset/IllegalCharsetNameException",
  "java/lang/IndexOutOfBoundsException": "java/lang/StringIndexOutOfBoundsException java/lang/ArrayIndexOutOfBoundsException", "java/util/NoSuchElementException": "java/util/InputMismatchException",
  "java/io/IOException": "java/io/EOFException java/io/FileNotFoundException java/io/InterruptedIOException java/io/UnsupportedEncodingException java/net/SocketException java/net/UnknownHostException java/net/ProtocolException java/net/MalformedURLException javax/net/ssl/SSLException java/net/UnknownServiceException java/nio/charset/CharacterCodingException java/util/zip/ZipException", "java/io/InterruptedIOException": "java/net/SocketTimeoutException", "java/net/SocketException": "java/net/ConnectException",
  "java/security/GeneralSecurityException": "java/security/NoSuchAlgorithmException java/security/NoSuchProviderException java/security/KeyException java/security/DigestException java/security/SignatureException java/security/InvalidAlgorithmParameterException java/security/KeyStoreException java/security/UnrecoverableKeyException java/security/spec/InvalidKeySpecException java/security/spec/InvalidParameterSpecException java/security/cert/CertificateException javax/crypto/NoSuchPaddingException javax/crypto/BadPaddingException javax/crypto/IllegalBlockSizeException javax/crypto/ShortBufferException", "java/security/KeyException": "java/security/InvalidKeyException java/security/KeyManagementException", "javax/crypto/BadPaddingException": "javax/crypto/AEADBadTagException", "java/security/cert/CertificateException": "java/security/cert/CertificateEncodingException java/security/cert/CertificateExpiredException java/security/cert/CertificateNotYetValidException",
};
for (const parent in errors) for (const name of errors[parent].split(" ")) J.def(name, { s: parent });
J.def("java/lang/StringIndexOutOfBoundsException", { s: "java/lang/IndexOutOfBoundsException", p: { "<init>(I)V"(at) { J.c("java/lang/Throwable").p["<init>(" + S + ")V"].call(this, "String index out of range: " + at); } } });
J.def("java/lang/StackTraceElement", { p: { ["<init>(" + S + S + S + "I)V"](c, m, f, n) { Object.assign(this, { c, m, f, n }); }, ["getClassName()" + S]() { return this.c; }, ["getMethodName()" + S]() { return this.m; }, ["getFileName()" + S]() { return this.f; }, "getLineNumber()I"() { return this.n; } } });

const facts = { "line.separator": "\n", "java.vm.name": "Hashiri", "java.version": "11", "os.name": "Linux", "file.separator": "/", "path.separator": ":", "java.io.tmpdir": "/tmp", "user.dir": "/", "java.vendor": "Hashiri", "java.runtime.name": "Hashiri", "file.encoding": "UTF-8", "user.language": "en", "http.agent": "Hashiri" };
let kept = null;
const properties = () => {
  if (kept) return kept;
  kept = J.of("java/util/Properties", "()V");
  for (const k in facts) kept["setProperty(" + S + S + ")" + O](k, facts[k]);
  return kept;
};
J.def("java/lang/System", {
  init(t) { for (const n of ["out", "err"]) t.s["java/lang/System." + n] = J.of("java/io/PrintStream", "(Ljava/io/OutputStream;)V", null); },
  st: {
    "currentTimeMillis()J": () => BigInt(Date.now()), "nanoTime()J": () => BigInt(Date.now()) * 1000000n, ["identityHashCode(" + O + ")I"]: (o) => (o === null ? 0 : J.id(o)),
    ["arraycopy(" + O + "I" + O + "II)V"](from, at, to, where, n) {
      if (at < 0 || where < 0 || n < 0 || at + n > from.length || where + n > to.length) throw J.error("java/lang/ArrayIndexOutOfBoundsException", "arraycopy: last index out of bounds");
      if (!Array.isArray(from)) { if (n) to.set(from.subarray(at, at + n), where); }
      else if (from === to && at < where) for (let i = n - 1; i >= 0; i--) to[where + i] = from[at + i];
      else for (let i = 0; i < n; i++) to[where + i] = from[at + i];
    },
    ["getProperty(" + S + ")" + S]: (k) => (kept ? kept["getProperty(" + S + ")" + S](k) : facts[k] || null),
    ["getProperty(" + S + S + ")" + S]: (k, other) => J.c("java/lang/System").s["getProperty(" + S + ")" + S](k) || other, "getSecurityManager()Ljava/lang/SecurityManager;": () => null, "getProperties()Ljava/util/Properties;": properties, ["setProperty(" + S + S + ")" + S]: (k, v) => properties()["setProperty(" + S + S + ")" + O](k, v), ["clearProperty(" + S + ")" + S]: (k) => properties()["remove(" + O + ")" + O](k),
    ["getenv(" + S + ")" + S]: () => null, ["lineSeparator()" + S]: () => "\n", "gc()V": () => {}, "exit(I)V": () => { throw J.error("java/lang/SecurityException", "a source may not close the app"); },
  },
});

J.def("java/lang/Enum", {
  i: ["java/lang/Comparable"],
  p: {
    ["<init>(" + S + "I)V"](n, o) { this.n = n; this.o = o; }, ["name()" + S]() { return this.n; }, "ordinal()I"() { return this.o; }, ["toString()" + S]() { return this.n; },
    ["compareTo(Ljava/lang/Enum;)I"](x) { return this.o - x.o; }, ["compareTo(" + O + ")I"](x) { return this.o - x.o; },
    "getDeclaringClass()Ljava/lang/Class;"() { let t = this.$c; while (t.sup && t.sup.n !== "java/lang/Enum") t = t.sup; return J.type(t.n); },
  },
  st: { ["valueOf(Ljava/lang/Class;" + S + ")Ljava/lang/Enum;"](type, name) { for (const e of constants(type.name)) if (e.n === name) return e; throw J.error("java/lang/IllegalArgumentException", "No enum constant " + type.name.replace(/[/$]/g, ".") + "." + name); } },
});
const constants = (name) => { const make = J.c(name).s["values()[L" + name + ";"]; return make ? make() : null; };
J.constants = constants;

// One thread does all the work, but the main one of the phone has a name and a face of its own.
const thread = () => { const s = J.c("java/lang/Thread").s, at = J.onMain ? "main" : "one"; if (!s[at]) { s[at] = new (J.c("java/lang/Thread").N)(); if (J.onMain) s.main.name = "main"; } return s[at]; };
J.def("java/lang/Thread", {
  i: ["java/lang/Runnable"],
  p: {
    "<init>()V"() {}, ["<init>(" + S + ")V"]() {}, "<init>(Ljava/lang/Runnable;)V"(r) { this.r = r; }, ["<init>(Ljava/lang/Runnable;" + S + ")V"](r) { this.r = r; },
    ["getName()" + S]() { return this.name || "source"; }, ["setName(" + S + ")V"](n) { this.name = n; }, "getId()J"() { return 1n; }, "isInterrupted()Z"() { return 0; }, "interrupt()V"() {}, "setDaemon(Z)V"() {}, "isDaemon()Z"() { return 1; },
    "run()V"() { if (this.r) this.r["run()V"](); }, "start()V"() { J.post(() => this["run()V"]()); }, "join()V"() {}, "getContextClassLoader()Ljava/lang/ClassLoader;"() { return J.loader(); }, "setPriority(I)V"() {},
  },
  st: { "currentThread()Ljava/lang/Thread;": thread, "interrupted()Z": () => 0, "sleep(J)V": (ms) => { if (!J.pages.size && !J.due) { __jar_wait(Number(ms)); return; } const end = Date.now() + Number(ms); while (Date.now() < end) J.turn(end - Date.now()); }, "yield()V": () => {} },
});
J.def("java/lang/ThreadLocal", { p: {
  "<init>()V"() {}, ["get()" + O]() { if (!this.has) { this.v = this["initialValue()" + O](); this.has = true; } return this.v; }, ["set(" + O + ")V"](v) { this.v = v; this.has = true; }, "remove()V"() { this.has = false; this.v = null; }, ["initialValue()" + O]() { return null; },
}, st: { ["withInitial(Ljava/util/function/Supplier;)Ljava/lang/ThreadLocal;"](make) { const local = new (J.c("java/lang/ThreadLocal").N)(); local["initialValue()" + O] = () => make["get()" + O](); return local; } } });
J.def("java/lang/Runtime", { p: { "availableProcessors()I"() { return 1; }, "maxMemory()J"() { return 268435456n; }, "totalMemory()J"() { return 134217728n; }, "freeMemory()J"() { return 67108864n; } }, st: { "getRuntime()Ljava/lang/Runtime;"() { return new (J.c("java/lang/Runtime").N)(); } } });
})(J);
