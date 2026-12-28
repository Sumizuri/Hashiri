// Exact numbers of any size.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;";
// Exact decimals: a whole number and how many of its digits come after the point.
const D = "Ljava/math/BigDecimal;", R = "Ljava/math/RoundingMode;";
const B = "Ljava/math/BigInteger;";
// Every digit a double really stands for.
const exact = (v) => {
  if (!Number.isFinite(v)) throw J.error("java/lang/NumberFormatException", "Infinite or NaN");
  let by = 0;
  while (!Number.isInteger(v)) { v *= 2; by++; }
  return [BigInt(v) * 5n ** BigInt(by), by];
};
const dec = (u, s) => Object.assign(new (J.c("java/math/BigDecimal").N)(), { u, s });
const read = (t) => { const m = /^([+-]?)(\d*)\.?(\d*)(?:[eE]([+-]?\d+))?$/.exec(t); if (!m || !(m[2] + m[3])) throw J.error("java/lang/NumberFormatException", t); return [BigInt(m[1] + (m[2] + m[3])), m[3].length - Number(m[4] || 0)]; };
const ten = (n) => 10n ** BigInt(n);
const level = (a, b) => { const s = Math.max(a.s, b.s); return [a.u * ten(s - a.s), b.u * ten(s - b.s), s]; };
const scaled = (d, s, mode) => {
  if (s >= d.s) return dec(d.u * ten(s - d.s), s);
  const by = ten(d.s - s), rest = d.u % by, sign = d.u < 0n ? -1n : 1n;
  let q = d.u / by;
  const twice = (rest < 0n ? -rest : rest) * 2n;
  const up = rest !== 0n && { UP: true, DOWN: false, CEILING: sign > 0n, FLOOR: sign < 0n, HALF_UP: twice >= by, HALF_DOWN: twice > by, HALF_EVEN: twice > by || (twice === by && q % 2n !== 0n) }[mode];
  if (up) q += sign;
  return dec(q, s);
};
const divided = (a, b, s, mode) => {
  if (b.u === 0n) throw J.error("java/lang/ArithmeticException", "Division by zero");
  // Two more digits than wanted, the last one raised when more would follow, so the rounding goes the right way.
  const up = Math.max(0, s + 2 + b.s - a.s), high = a.u * ten(up);
  let q = high / b.u;
  if (high % b.u !== 0n) q = q * 10n + ((a.u < 0n) === (b.u < 0n) ? 1n : -1n); else q *= 10n;
  return scaled(dec(q, a.s + up - b.s + 1), s, mode);
};
const plainText = (d) => { if (d.s <= 0) return (d.u * ten(-d.s)).toString(); const neg = d.u < 0n, t = (neg ? -d.u : d.u).toString().padStart(d.s + 1, "0"); return (neg ? "-" : "") + t.slice(0, -d.s) + "." + t.slice(-d.s); };
// As Java shows it: with a power of ten once the plain text would need many zeros.
const shortText = (d) => {
  const neg = d.u < 0n, t = (neg ? -d.u : d.u).toString(), power = t.length - 1 - d.s;
  if (d.s >= 0 && power >= -6) return plainText(d);
  return (neg ? "-" : "") + t[0] + (t.length > 1 ? "." + t.slice(1) : "") + (power === 0 ? "" : "E" + (power > 0 ? "+" : "") + power);
};
J.def("java/math/BigDecimal", { s: "java/lang/Number", i: ["java/lang/Comparable"], p: {
  ["setScale(I)" + D](s) { const out = scaled(this, s, "DOWN"); if (s < this.s && level(out, this)[0] !== level(out, this)[1]) throw J.error("java/lang/ArithmeticException", "Rounding necessary"); return out; }, ["setScale(II)" + D](s, mode) { return scaled(this, s, ["UP", "DOWN", "CEILING", "FLOOR", "HALF_UP", "HALF_DOWN", "HALF_EVEN"][mode]); },
  ["divide(" + D + "I" + R + ")" + D](o, s, mode) { return divided(this, o, s, mode["name()" + S]()); }, ["divide(" + D + R + ")" + D](o, mode) { return divided(this, o, this.s, mode["name()" + S]()); }, ["remainder(" + D + ")" + D](o) { const [a, b, s] = level(this, o); if (b === 0n) throw J.error("java/lang/ArithmeticException", "Division by zero"); return dec(a % b, s); },
  ["negate()" + D]() { return dec(-this.u, this.s); }, ["abs()" + D]() { return dec(this.u < 0n ? -this.u : this.u, this.s); }, ["pow(I)" + D](n) { return dec(this.u ** BigInt(n), this.s * n); }, ["max(" + D + ")" + D](o) { const [a, b] = level(this, o); return a >= b ? this : o; }, ["min(" + D + ")" + D](o) { const [a, b] = level(this, o); return a <= b ? this : o; }, ["toBigInteger()" + B]() { return J.big(scaled(this, 0, "DOWN").u); }, ["unscaledValue()" + B]() { return J.big(this.u); },
  ["movePointLeft(I)" + D](n) { return n > -this.s ? dec(this.u, this.s + n) : scaled(dec(this.u, this.s + n), 0, "DOWN"); }, ["movePointRight(I)" + D](n) { return this["movePointLeft(I)" + D](-n); },
  ["<init>(" + S + ")V"](t) { [this.u, this.s] = read(t); }, "<init>(I)V"(v) { this.u = BigInt(v); this.s = 0; }, "<init>(J)V"(v) { this.u = v; this.s = 0; }, "<init>(D)V"(v) { [this.u, this.s] = exact(v); }, ["<init>(" + B + ")V"](v) { this.u = v.v; this.s = 0; }, ["<init>(" + B + "I)V"](v, s) { this.u = v.v; this.s = s; },
  ["setScale(I" + R + ")" + D](s, mode) { return scaled(this, s, mode["name()" + S]()); }, ["stripTrailingZeros()" + D]() { let { u, s } = this; if (u === 0n) return dec(0n, 0); while (u % 10n === 0n) { u /= 10n; s--; } return dec(u, s); },
  ["toPlainString()" + S]() { return plainText(this); }, ["toString()" + S]() { return shortText(this); }, "scale()I"() { return this.s; }, "signum()I"() { return this.u > 0n ? 1 : this.u < 0n ? -1 : 0; },
  ["add(" + D + ")" + D](o) { const [a, b, s] = level(this, o); return dec(a + b, s); }, ["subtract(" + D + ")" + D](o) { const [a, b, s] = level(this, o); return dec(a - b, s); }, ["multiply(" + D + ")" + D](o) { return dec(this.u * o.u, this.s + o.s); },
  ["compareTo(" + D + ")I"](o) { const [a, b] = level(this, o); return J.order(a, b, 0); }, ["compareTo(" + O + ")I"](o) { const [a, b] = level(this, o); return J.order(a, b, 0); }, ["equals(" + O + ")Z"](o) { return J.is(o, "java/math/BigDecimal") && o.u === this.u && o.s === this.s ? 1 : 0; }, "hashCode()I"() { return J.hash(plainText(this)); },
  "intValue()I"() { return Number(BigInt.asIntN(32, scaled(this, 0, "DOWN").u)); }, "longValue()J"() { return BigInt.asIntN(64, scaled(this, 0, "DOWN").u); }, "doubleValue()D"() { return Number(plainText(this)); }, "floatValue()F"() { return Math.fround(Number(plainText(this))); },
}, st: { ["valueOf(J)" + D]: (v) => dec(v, 0), ["valueOf(JI)" + D]: (v, s) => dec(v, s), ["valueOf(D)" + D]: (v) => dec(...read(J.doubleText(v))) }, init(t) { for (const [name, v] of [["ZERO", 0n], ["ONE", 1n], ["TEN", 10n]]) t.s["java/math/BigDecimal." + name] = dec(v, 0); } });

// Whole numbers without an end.
const big = (v) => Object.assign(new (J.c("java/math/BigInteger").N)(), { v });
J.big = big;
const wrong = (what) => J.error("java/lang/ArithmeticException", what);
const above = (a, m) => { const r = a % m; return r < 0n ? r + m : r; };
const size = (v) => { const n = v < 0n ? ~v : v; return n === 0n ? 0 : n.toString(2).length; };
const fromBytes = (b, signed) => { if (!b.length) { if (signed) throw J.error("java/lang/NumberFormatException", "Zero length BigInteger"); return 0n; } let hex = ""; for (let i = 0; i < b.length; i++) hex += (b[i] & 255).toString(16).padStart(2, "0"); const v = BigInt("0x" + hex); return signed ? BigInt.asIntN(b.length * 8, v) : v; };
const toBytes = (v) => { const n = (size(v) >> 3) + 1, hex = BigInt.asUintN(n * 8, v).toString(16).padStart(n * 2, "0"), out = new Int8Array(n); for (let i = 0; i < n; i++) out[i] = parseInt(hex.substr(i * 2, 2), 16); return out; };
const parse = (text, base) => {
  const minus = text[0] === "-", digits = text.replace(/^[+-]/, "").toLowerCase();
  if (!digits) throw J.error("java/lang/NumberFormatException", "Zero length BigInteger");
  let out = 0n;
  if (base === 10 && /^\d+$/.test(digits)) out = BigInt(digits);
  else if (base === 16 && /^[\da-f]+$/.test(digits)) out = BigInt("0x" + digits);
  else for (const c of digits) { const n = parseInt(c, base); if (n !== n) throw J.error("java/lang/NumberFormatException", 'For input string: "' + text + '"'); out = out * BigInt(base) + BigInt(n); }
  return minus ? -out : out;
};
const power = (a, n, m) => { if (m <= 0n) throw wrong("BigInteger: modulus not positive"); if (n < 0n) { a = inverse(a, m); n = -n; } let out = 1n % m; a = above(a, m); while (n > 0n) { if (n & 1n) out = (out * a) % m; a = (a * a) % m; n >>= 1n; } return out; };
const inverse = (a, m) => { let [r, next, x, y] = [m, above(a, m), 0n, 1n]; while (next !== 0n) { const q = r / next; [r, next] = [next, r - q * next]; [x, y] = [y, x - q * y]; } if (r !== 1n) throw wrong("BigInteger not invertible."); return above(x, m); };
const common = (a, b) => { a = a < 0n ? -a : a; b = b < 0n ? -b : b; while (b) [a, b] = [b, a % b]; return a; };
const root = (v) => { if (v < 0n) throw wrong("Negative BigInteger"); if (v < 2n) return v; let x = 1n << BigInt((size(v) + 1) >> 1); for (;;) { const y = (x + v / x) >> 1n; if (y >= x) return x; x = y; } };
const prime = (n) => {
  if (n < 2n) return false;
  for (const p of [2n, 3n, 5n, 7n, 11n, 13n, 17n, 19n, 23n, 29n, 31n, 37n]) { if (n === p) return true; if (n % p === 0n) return false; }
  let d = n - 1n, r = 0;
  while (!(d & 1n)) { d >>= 1n; r++; }
  next: for (const a of [2n, 3n, 5n, 7n, 11n, 13n, 17n, 19n, 23n, 29n, 31n, 37n]) { let x = power(a, d, n); if (x === 1n || x === n - 1n) continue; for (let i = 1; i < r; i++) { x = (x * x) % n; if (x === n - 1n) continue next; } return false; }
  return true;
};
const chance = (bits, random) => { const b = new Int8Array((bits + 7) >> 3); random["nextBytes([B)V"](b); return BigInt.asUintN(bits, fromBytes(b, false)); };
const whole = {
  ["<init>(" + S + ")V"](t) { this.v = parse(t, 10); }, ["<init>(" + S + "I)V"](t, base) { this.v = parse(t, base); }, "<init>([B)V"(b) { this.v = fromBytes(b, true); }, "<init>(I[B)V"(sign, b) { this.v = BigInt(sign) * fromBytes(b, false); }, "<init>(ILjava/util/Random;)V"(bits, random) { this.v = chance(bits, random); },
  ["pow(I)" + B](n) { if (n < 0) throw wrong("Negative exponent"); return big(this.v ** BigInt(n)); }, ["modPow(" + B + B + ")" + B](n, m) { return big(power(this.v, n.v, m.v)); }, ["modInverse(" + B + ")" + B](m) { return big(inverse(this.v, m.v)); }, ["gcd(" + B + ")" + B](o) { return big(common(this.v, o.v)); },
  ["divideAndRemainder(" + B + ")[" + B](o) { if (o.v === 0n) throw wrong("BigInteger divide by zero"); return J.list([big(this.v / o.v), big(this.v % o.v)], "[" + B); }, ["shiftLeft(I)" + B](n) { return big(this.v << BigInt(n)); }, ["shiftRight(I)" + B](n) { return big(this.v >> BigInt(n)); },
  ["negate()" + B]() { return big(-this.v); }, ["abs()" + B]() { return this.v < 0n ? big(-this.v) : this; }, ["not()" + B]() { return big(~this.v); }, ["sqrt()" + B]() { return big(root(this.v)); }, "signum()I"() { return this.v > 0n ? 1 : this.v < 0n ? -1 : 0; }, "bitLength()I"() { return size(this.v); }, "bitCount()I"() { return (this.v < 0n ? ~this.v : this.v).toString(2).replace(/0/g, "").length; },
  "testBit(I)Z"(n) { return (this.v >> BigInt(n)) & 1n ? 1 : 0; }, ["setBit(I)" + B](n) { return big(this.v | (1n << BigInt(n))); }, ["clearBit(I)" + B](n) { return big(this.v & ~(1n << BigInt(n))); }, "getLowestSetBit()I"() { if (this.v === 0n) return -1; let n = 0; while (!((this.v >> BigInt(n)) & 1n)) n++; return n; }, "isProbablePrime(I)Z"() { return prime(this.v < 0n ? -this.v : this.v) ? 1 : 0; },
  "toByteArray()[B"() { return toBytes(this.v); }, ["toString()" + S]() { return this.v.toString(); }, ["toString(I)" + S](base) { return this.v.toString(base); }, ["compareTo(" + B + ")I"](o) { return J.order(this.v, o.v, 0); }, ["compareTo(" + O + ")I"](o) { return J.order(this.v, o.v, 0); }, ["equals(" + O + ")Z"](o) { return J.is(o, "java/math/BigInteger") && o.v === this.v ? 1 : 0; },
  "hashCode()I"() { let h = 0, v = this.v < 0n ? -this.v : this.v; const parts = []; while (v) { parts.push(Number(BigInt.asIntN(32, v))); v >>= 32n; } while (parts.length) h = (Math.imul(31, h) + parts.pop()) | 0; return this.v < 0n ? -h | 0 : h; },
  "intValue()I"() { return Number(BigInt.asIntN(32, this.v)); }, "longValue()J"() { return BigInt.asIntN(64, this.v); }, "doubleValue()D"() { return Number(this.v); }, "floatValue()F"() { return Math.fround(Number(this.v)); }, "byteValue()B"() { return Number(BigInt.asIntN(8, this.v)); }, "shortValue()S"() { return Number(BigInt.asIntN(16, this.v)); },
};
for (const [name, fits, most, run] of [["int", 32, "I", Number], ["long", 64, "J", (v) => v]]) whole[name + "ValueExact()" + most] = function () { if (BigInt.asIntN(fits, this.v) !== this.v) throw wrong("BigInteger out of " + name + " range"); return run(this.v); };
const nonzero = (v) => { if (v === 0n) throw wrong("BigInteger divide by zero"); return v; };
const pairs = { add: (a, b) => a + b, subtract: (a, b) => a - b, multiply: (a, b) => a * b, divide: (a, b) => a / nonzero(b), remainder: (a, b) => a % nonzero(b), mod: (a, b) => { if (b <= 0n) throw wrong("BigInteger: modulus not positive"); return above(a, b); }, and: (a, b) => a & b, or: (a, b) => a | b, xor: (a, b) => a ^ b, andNot: (a, b) => a & ~b, max: (a, b) => (a > b ? a : b), min: (a, b) => (a < b ? a : b) };
for (const name in pairs) whole[name + "(" + B + ")" + B] = function (o) { return big(pairs[name](this.v, J.nn(o).v)); };
J.def("java/math/BigInteger", { s: "java/lang/Number", i: ["java/lang/Comparable"], p: whole, st: {
  ["valueOf(J)" + B]: big,
  ["probablePrime(ILjava/util/Random;)" + B](bits, random) { for (;;) { const v = chance(bits, random) | (1n << BigInt(bits - 1)) | 1n; if (prime(v)) return big(v); } },
}, init(t) { for (const [name, v] of [["ZERO", 0n], ["ONE", 1n], ["TWO", 2n], ["TEN", 10n]]) t.s["java/math/BigInteger." + name] = big(v); } });
})(J);
