// Numbers, truth values and letters as objects, and the math on them.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", Q = "Ljava/lang/CharSequence;";
const letter = (c) => c > 65535 ? String.fromCodePoint(c) : String.fromCharCode(c);
const { trimmed, chars } = J;

const view = new DataView(new ArrayBuffer(8));
J.view = view;
const bitsOfDouble = (d) => { view.setFloat64(0, d !== d ? NaN : d); return view.getBigInt64(0); };
const foldLong = (v) => Number(BigInt.asIntN(32, v ^ BigInt.asUintN(64, v) >> 32n));
J.foldLong = foldLong;

function box(kind, name, setup) {
  const type = "java/lang/" + name, R = "L" + type + ";";
  const small = new Map();
  const make = (v) => { const o = new (J.c(type).N)(); o.v = v; return o; };
  const boxed = (v) => {
    if (kind === "Z") v = v ? 1 : 0;
    if (kind === "D" || kind === "F" || v < -128 || v > 127) return make(v);
    let o = small.get(v);
    if (!o) small.set(v, (o = make(v)));
    return o;
  };
  const number = kind !== "C" && kind !== "Z";
  const compare = (a, b) => (a < b ? -1 : a > b ? 1 : a === b ? (a === 0 && kind in { D: 1, F: 1 } ? Math.sign(1 / a - 1 / b) || 0 : 0) : a !== a ? (b !== b ? 0 : 1) : -1);
  const p = {
    ["<init>(" + kind + ")V"](v) { this.v = v; },
    ["equals(" + O + ")Z"](o) { return o != null && o.$c === this.$c && (o.v === this.v || (o.v !== o.v && this.v !== this.v)) ? 1 : 0; },
    "hashCode()I"() { return setup.hash(this.v); },
    ["toString()" + S]() { return setup.show(this.v); },
    ["compareTo(" + R + ")I"](o) { return compare(this.v, o.v); },
    ["compareTo(" + O + ")I"](o) { return compare(this.v, o.v); },
  };
  if (number) {
    p["intValue()I"] = function () { return typeof this.v === "bigint" ? Number(BigInt.asIntN(32, this.v)) : J.whole(this.v); };
    p["longValue()J"] = function () { return typeof this.v === "bigint" ? this.v : J.long(this.v); };
    p["doubleValue()D"] = function () { return Number(this.v); };
    p["floatValue()F"] = function () { return Math.fround(Number(this.v)); };
    p["shortValue()S"] = function () { return (this["intValue()I"]() << 16) >> 16; };
    p["byteValue()B"] = function () { return (this["intValue()I"]() << 24) >> 24; };
  }
  if (kind === "C") p["charValue()C"] = function () { return this.v; };
  if (kind === "Z") p["booleanValue()Z"] = function () { return this.v; };
  const st = Object.assign({
    box: boxed,
    ["valueOf(" + kind + ")" + R]: boxed,
    ["hashCode(" + kind + ")I"]: setup.hash,
    ["toString(" + kind + ")" + S]: setup.show,
    ["compare(" + kind + kind + ")I"]: compare,
  }, setup.st);
  J.def(type, { s: number ? "java/lang/Number" : "java/lang/Object", i: ["java/lang/Comparable"], p, st, f: setup.f || {}, init(t) { t.s[type + ".TYPE"] = J.type(kind); if (setup.init) setup.init(t.s, boxed); } });
}
J.def("java/lang/Number", { p: { "<init>()V"() {} } });

const noNumber = (s) => J.error("java/lang/NumberFormatException", s === null ? "Cannot parse null string" : 'For input string: "' + s + '"');
function parseWhole(s, radix, least, most) {
  if (s === null || !/^[+-]?[0-9a-zA-Z]+$/.test(s)) throw noNumber(s);
  const from = s[0] === "+" || s[0] === "-" ? 1 : 0;
  let v = 0n;
  const by = BigInt(radix);
  if (radix === 10 && s.length < 10 && /^[+-]?\d+$/.test(s)) return Number(s);
  for (let i = from; i < s.length; i++) {
    const d = digit(s.charCodeAt(i), radix);
    if (d < 0) throw noNumber(s);
    v = v * by + BigInt(d);
  }
  if (s[0] === "-") v = -v;
  if (v < least || v > most) throw noNumber(s);
  return v;
}
const digit = (c, radix) => { const d = c >= 48 && c <= 57 ? c - 48 : c >= 97 && c <= 122 ? c - 87 : c >= 65 && c <= 90 ? c - 55 : 99; return d < radix ? d : -1; };
const int = (s, r) => Number(parseWhole(s, r || 10, -2147483648n, 2147483647n));
const long = (s, r) => BigInt(parseWhole(s, r || 10, -9223372036854775808n, 9223372036854775807n));
const double = (s) => {
  const t = trimmed(J.nn(s));
  if (/^[+-]?(NaN|Infinity)$/.test(t)) return Number(t);
  if (!/^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?[dDfF]?$/.test(t)) throw t === "" ? J.error("java/lang/NumberFormatException", "empty String") : noNumber(s);
  return Number(t.replace(/[dDfF]$/, ""));
};
const I = "Ljava/lang/Integer;", L = "Ljava/lang/Long;";
const bits = (v) => { v = v >>> 0; let n = 0; while (v) { n += v & 1; v >>>= 1; } return n; };
const lead = (v) => { const u = BigInt.asUintN(64, v); return u === 0n ? 64 : 64 - u.toString(2).length; };
const trail = (v) => { if (v === 0n) return 64; let n = 0; while (!(v & 1n)) { v >>= 1n; n++; } return n; };
box("I", "Integer", {
  hash: (v) => v, show: (v) => "" + v, f: { MAX_VALUE: 2147483647, MIN_VALUE: -2147483648 },
  st: {
    ["parseInt(" + S + ")I"]: (s) => int(s), ["parseInt(" + S + "I)I"]: int,
    ["valueOf(" + S + ")" + I]: (s) => J.box(int(s), "I"), ["valueOf(" + S + "I)" + I]: (s, r) => J.box(int(s, r), "I"),
    ["toString(II)" + S]: (v, r) => v.toString(r), ["toHexString(I)" + S]: (v) => (v >>> 0).toString(16), ["toBinaryString(I)" + S]: (v) => (v >>> 0).toString(2),
    "bitCount(I)I": bits, "lowestOneBit(I)I": (v) => v & -v, ["toUnsignedString(I)" + S]: (v) => "" + (v >>> 0), "numberOfLeadingZeros(I)I": Math.clz32, "numberOfTrailingZeros(I)I": (v) => (v === 0 ? 32 : 31 - Math.clz32(v & -v)),
    "highestOneBit(I)I": (v) => (v === 0 ? 0 : (1 << (31 - Math.clz32(v)))), "rotateLeft(II)I": (v, n) => (v << n) | (v >>> (32 - n)), "rotateRight(II)I": (v, n) => (v >>> n) | (v << (32 - n)),
    "reverseBytes(I)I": (v) => (v << 24) | ((v & 0xff00) << 8) | ((v >>> 8) & 0xff00) | (v >>> 24), "signum(I)I": Math.sign, "max(II)I": Math.max, "min(II)I": Math.min, "sum(II)I": (a, b) => (a + b) | 0,
    "compareUnsigned(II)I": (a, b) => Math.sign((a >>> 0) - (b >>> 0)), "toUnsignedLong(I)J": (v) => BigInt(v >>> 0), "divideUnsigned(II)I": (a, b) => ((a >>> 0) / (b >>> 0)) | 0, "remainderUnsigned(II)I": (a, b) => ((a >>> 0) % (b >>> 0)) | 0,
  },
});
box("J", "Long", {
  hash: foldLong, show: (v) => "" + v, f: { MAX_VALUE: 9223372036854775807n, MIN_VALUE: -9223372036854775808n },
  st: {
    ["parseLong(" + S + ")J"]: (s) => long(s), ["parseLong(" + S + "I)J"]: long, ["valueOf(" + S + ")" + L]: (s) => J.box(long(s), "J"),
    ["toString(JI)" + S]: (v, r) => v.toString(r), ["toHexString(J)" + S]: (v) => BigInt.asUintN(64, v).toString(16),
    "numberOfLeadingZeros(J)I": lead, "numberOfTrailingZeros(J)I": trail, "bitCount(J)I": (v) => bits(Number(BigInt.asUintN(32, v))) + bits(Number(BigInt.asUintN(64, v) >> 32n)),
    "signum(J)I": (v) => (v > 0n ? 1 : v < 0n ? -1 : 0), "max(JJ)J": (a, b) => (a > b ? a : b), "min(JJ)J": (a, b) => (a < b ? a : b), "compareUnsigned(JJ)I": (a, b) => J.order(BigInt.asUintN(64, a), BigInt.asUintN(64, b), 0),
    "divideUnsigned(JJ)J": (a, b) => BigInt.asIntN(64, BigInt.asUintN(64, a) / BigInt.asUintN(64, b)), "remainderUnsigned(JJ)J": (a, b) => BigInt.asIntN(64, BigInt.asUintN(64, a) % BigInt.asUintN(64, b)),
    "lowestOneBit(J)J": (v) => BigInt.asIntN(64, v & -v), "highestOneBit(J)J": (v) => (v === 0n ? 0n : BigInt.asIntN(64, 1n << BigInt(63 - lead(v)))), "rotateRight(JI)J": (v, n) => { const u = BigInt.asUintN(64, v), k = BigInt(n & 63); return BigInt.asIntN(64, (u >> k) | (u << (64n - k))); },
    "reverseBytes(J)J": (v) => { view.setBigInt64(0, v); return view.getBigInt64(0, true); },
    ["toUnsignedString(JI)" + S]: (v, r) => BigInt.asUintN(64, v).toString(r), "reverse(J)J": (v) => BigInt.asIntN(64, BigInt("0b" + [...BigInt.asUintN(64, v).toString(2).padStart(64, "0")].reverse().join(""))), ["toUnsignedString(J)" + S]: (v) => BigInt.asUintN(64, v).toString(), "rotateLeft(JI)J": (v, n) => { const u = BigInt.asUintN(64, v), k = BigInt(n & 63); return BigInt.asIntN(64, (u << k) | (u >> (64n - k))); },
  },
});
const finite = { "isNaN(D)Z": (v) => (v !== v ? 1 : 0), "isInfinite(D)Z": (v) => (v === Infinity || v === -Infinity ? 1 : 0), "isFinite(D)Z": (v) => (isFinite(v) ? 1 : 0) };
box("D", "Double", {
  hash: (v) => foldLong(bitsOfDouble(v)), show: J.doubleText, f: { MAX_VALUE: Number.MAX_VALUE, MIN_VALUE: 5e-324, NaN: NaN, POSITIVE_INFINITY: Infinity, NEGATIVE_INFINITY: -Infinity },
  st: Object.assign({ ["parseDouble(" + S + ")D"]: double, ["valueOf(" + S + ")Ljava/lang/Double;"]: (s) => J.box(double(s), "D"), "doubleToLongBits(D)J": bitsOfDouble, "doubleToRawLongBits(D)J": bitsOfDouble, "longBitsToDouble(J)D": (v) => { view.setBigInt64(0, v); return view.getFloat64(0); } }, finite),
});
const bitsOfFloat = (f) => { view.setFloat32(0, f); return view.getInt32(0); };
const forFloat = {};
for (const k in finite) forFloat[k.replace("(D)", "(F)")] = finite[k];
box("F", "Float", {
  hash: bitsOfFloat, show: J.floatText, f: { MAX_VALUE: 3.4028234663852886e38, MIN_VALUE: 1.401298464324817e-45, NaN: NaN, POSITIVE_INFINITY: Infinity, NEGATIVE_INFINITY: -Infinity },
  st: Object.assign({ ["parseFloat(" + S + ")F"]: (s) => Math.fround(double(s)), ["valueOf(" + S + ")Ljava/lang/Float;"]: (s) => J.box(Math.fround(double(s)), "F"), "floatToIntBits(F)I": bitsOfFloat, "floatToRawIntBits(F)I": bitsOfFloat, "intBitsToFloat(I)F": (v) => { view.setInt32(0, v); return view.getFloat32(0); } }, forFloat),
});
box("B", "Byte", { hash: (v) => v, show: (v) => "" + v, f: { MAX_VALUE: 127, MIN_VALUE: -128 }, st: { ["parseByte(" + S + "I)B"]: (s, r) => Number(parseWhole(s, r, -128n, 127n)), ["parseByte(" + S + ")B"]: (s) => Number(parseWhole(s, 10, -128n, 127n)) } });
box("S", "Short", { hash: (v) => v, show: (v) => "" + v, f: { MAX_VALUE: 32767, MIN_VALUE: -32768 }, st: { ["parseShort(" + S + "I)S"]: (s, r) => Number(parseWhole(s, r, -32768n, 32767n)), ["parseShort(" + S + ")S"]: (s) => Number(parseWhole(s, 10, -32768n, 32767n)), "reverseBytes(S)S": (v) => (((v & 255) << 24) >> 16) | ((v >> 8) & 255) } });
box("Z", "Boolean", {
  hash: (v) => (v ? 1231 : 1237), show: (v) => (v ? "true" : "false"),
  st: { ["parseBoolean(" + S + ")Z"]: (s) => (s !== null && s.toLowerCase() === "true" ? 1 : 0), ["valueOf(" + S + ")Ljava/lang/Boolean;"]: (s) => J.box(s !== null && s.toLowerCase() === "true", "Z"), "logicalAnd(ZZ)Z": (a, b) => a & b, "logicalOr(ZZ)Z": (a, b) => a | b, "logicalXor(ZZ)Z": (a, b) => a ^ b },
  init(s, boxed) { s["java/lang/Boolean.TRUE"] = boxed(1); s["java/lang/Boolean.FALSE"] = boxed(0); },
});

const test = (re) => (c) => (re.test(letter(c)) ? 1 : 0);
const checks = {
  isLetter: test(/^\p{L}$/u), isLetterOrDigit: test(/^[\p{L}\p{Nd}]$/u), isDigit: test(/^\p{Nd}$/u), isAlphabetic: test(/^\p{Alphabetic}$/u), isUpperCase: test(/^\p{Uppercase}$/u), isLowerCase: test(/^\p{Lowercase}$/u),
  isWhitespace: (c) => ((c >= 9 && c <= 13) || (c >= 28 && c <= 32) || (c > 127 && c !== 0xa0 && c !== 0x2007 && c !== 0x202f && /^[\p{Zs}\p{Zl}\p{Zp}]$/u.test(letter(c))) ? 1 : 0),
  isSpaceChar: test(/^[\p{Zs}\p{Zl}\p{Zp}]$/u), isISOControl: (c) => (c <= 31 || (c >= 127 && c <= 159) ? 1 : 0),
};
const forChar = {
  "isHighSurrogate(C)Z": (c) => (c >= 0xd800 && c < 0xdc00 ? 1 : 0), "isLowSurrogate(C)Z": (c) => (c >= 0xdc00 && c < 0xe000 ? 1 : 0), "isSurrogate(C)Z": (c) => (c >= 0xd800 && c < 0xe000 ? 1 : 0),
  "toCodePoint(CC)I": (a, b) => ((a - 0xd800) << 10) + (b - 0xdc00) + 0x10000, "charCount(I)I": (c) => (c > 65535 ? 2 : 1), "toChars(I)[C": (c) => chars(letter(c)), "toChars(I[CI)I": (c, out, at) => { const s = chars(letter(c)); out.set(s, at); return s.length; }, "isBmpCodePoint(I)Z": (c) => (c >>> 16 === 0 ? 1 : 0), "digit(CI)I": digit, "digit(II)I": digit,
  "getNumericValue(C)I": (c) => digit(c, 36), "forDigit(II)C": (d, r) => (d >= 0 && d < r ? d.toString(r).charCodeAt(0) : 0), "isValidCodePoint(I)Z": (c) => (c >= 0 && c <= 0x10ffff ? 1 : 0), "isSupplementaryCodePoint(I)Z": (c) => (c > 65535 && c <= 0x10ffff ? 1 : 0),
  ["codePointAt(" + Q + "I)I"]: (s, i) => J.str(s).codePointAt(i),
};
// The kinds of letters in the order Java counts them.
const kinds = "Lu Ll Lt Lm Lo Mn Me Mc Nd Nl No Zs Zl Zp Cc Cf  Co Cs Pd Ps Pe Pc Po Sm Sc Sk So Pi Pf".split(" ").map((k) => (k ? new RegExp("^\\p{" + k + "}$", "u") : null));
const kindOf = (c) => (c < 128 ? low[c] : 1 + kinds.findIndex((k) => k !== null && k.test(letter(c))));
const low = Array.from({ length: 128 }, (_, c) => 1 + kinds.findIndex((k) => k !== null && k.test(String.fromCharCode(c))));
const one = (c, s) => (s.length === (c > 65535 ? 2 : 1) ? s.codePointAt(0) : c);
for (const k of ["C", "I"]) {
  for (const name in checks) forChar[name + "(" + k + ")Z"] = checks[name];
  forChar["getType(" + k + ")I"] = kindOf;
  forChar["toLowerCase(" + k + ")" + k] = (c) => (c < 128 ? (c >= 65 && c <= 90 ? c + 32 : c) : one(c, letter(c).toLowerCase()));
  forChar["toUpperCase(" + k + ")" + k] = (c) => (c < 128 ? (c >= 97 && c <= 122 ? c - 32 : c) : one(c, letter(c).toUpperCase()));
  forChar["toTitleCase(" + k + ")" + k] = forChar["toUpperCase(" + k + ")" + k];
}
forChar["toString(I)" + S] = letter;
box("C", "Character", { hash: (v) => v, show: letter, st: forChar, f: { MIN_VALUE: 0, MAX_VALUE: 65535 } });
J.def("java/lang/Void", {});


const math = {};
for (const k of ["I", "J", "F", "D"]) {
  math["abs(" + k + ")" + k] = k === "J" ? (v) => BigInt.asIntN(64, v < 0n ? -v : v) : k === "I" ? (v) => Math.abs(v) | 0 : Math.abs;
  math["max(" + k + k + ")" + k] = k === "J" ? (a, b) => (a > b ? a : b) : Math.max;
  math["min(" + k + k + ")" + k] = k === "J" ? (a, b) => (a < b ? a : b) : Math.min;
}
for (const name of ["ceil", "floor", "sqrt", "cbrt", "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "exp", "expm1", "log", "log10", "log1p"]) math[name + "(D)D"] = Math[name];
const exact = (v, size) => { if (BigInt.asIntN(size, v) !== v) throw J.error("java/lang/ArithmeticException", size === 32 ? "integer overflow" : "long overflow"); return v; };
const down = (a, b) => { const q = a / b; return a % b !== 0n && a < 0n !== b < 0n ? q - 1n : q; };
Object.assign(math, {
  "pow(DD)D": Math.pow, "atan2(DD)D": Math.atan2, "hypot(DD)D": Math.hypot, "random()D": Math.random, "signum(D)D": Math.sign, "signum(F)F": Math.sign, "toRadians(D)D": (v) => (v / 180) * Math.PI, "toDegrees(D)D": (v) => (v * 180) / Math.PI,
  "round(D)J": (v) => J.long(Math.floor(v + 0.5)), "round(F)I": (v) => J.whole(Math.floor(v + 0.5)), "rint(D)D": (v) => { const r = Math.round(v); return Math.abs(v % 1) === 0.5 && r % 2 !== 0 ? r - 1 : r; },
  "addExact(II)I": (a, b) => Number(exact(BigInt(a) + BigInt(b), 32)), "multiplyExact(II)I": (a, b) => Number(exact(BigInt(a) * BigInt(b), 32)), "addExact(JJ)J": (a, b) => exact(a + b, 64), "subtractExact(JJ)J": (a, b) => exact(a - b, 64), "multiplyExact(JJ)J": (a, b) => exact(a * b, 64), "multiplyExact(JI)J": (a, b) => exact(a * BigInt(b), 64),
  "toIntExact(J)I": (v) => Number(exact(v, 32)), "floorDiv(II)I": (a, b) => { if (b === 0) J.div(a, b); return Math.floor(a / b) | 0; }, "floorMod(II)I": (a, b) => { if (b === 0) J.div(a, b); return ((a % b) + b) % b | 0; }, "floorDiv(JJ)J": down, "floorMod(JJ)J": (a, b) => a - down(a, b) * b,
});
Object.assign(math, { "ulp(D)D": (v) => { const a = Math.abs(v); return a < 2.2250738585072014e-308 ? 5e-324 : 2 ** (Math.floor(Math.log2(a)) - 52); }, "copySign(DD)D": (a, b) => (b < 0 || Object.is(b, -0) ? -Math.abs(a) : Math.abs(a)), "subtractExact(II)I": (a, b) => Number(exact(BigInt(a) - BigInt(b), 32)), "negateExact(I)I": (v) => Number(exact(-BigInt(v), 32)), "floorMod(JI)I": (a, b) => Number(math["floorMod(JJ)J"](a, BigInt(b))), "floorDiv(JI)J": (a, b) => down(a, BigInt(b)) });
J.def("java/lang/Math", { st: math, f: { PI: Math.PI, E: Math.E } });
})(J);
