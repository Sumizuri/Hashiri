// Patterns, letter sets, and the few places our own Java files need JavaScript.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", Q = "Ljava/lang/CharSequence;";
const P = "Ljava/util/regex/Pattern;", M = "Ljava/util/regex/Matcher;";

// Rewrites a Java pattern the way JavaScript wants it.
const named = { Alpha: "a-zA-Z", Digit: "0-9", Alnum: "a-zA-Z0-9", Upper: "A-Z", Lower: "a-z", Punct: "!-\\/:-@\\[-`\\{-~", Space: "\\t\\n\\v\\f\\r ", Blank: " \\t", XDigit: "0-9a-fA-F", ASCII: "\\0-\\x7f", Cntrl: "\\0-\\x1f\\x7f", Graph: "!-~", Print: " -~", IsAlphabetic: "\\p{Alphabetic}", IsDigit: "\\p{Nd}", IsLetter: "\\p{L}", IsPunctuation: "\\p{P}", IsUppercase: "\\p{Lu}", IsLowercase: "\\p{Ll}", IsWhite_Space: "\\p{White_Space}", javaLetter: "\\p{L}", javaDigit: "\\p{Nd}" };
function rewrite(text, flags) {
  let out = "", at = 0, inside = 0, sets = [];
  let many = (flags & 8) !== 0, spaced = (flags & 4) !== 0, no = (flags & 2) !== 0, dot = (flags & 32) !== 0;
  if (flags & 16) return { text: text.replace(/[\^$\\.*+?()[\]{}|\/]/g, "\\$&"), no, many, dot };
  const plain = (c) => (/[\^$\\.*+?()[\]{}|\/]/.test(c) || (inside && c === "-") ? "\\" + c : c);
  while (at < text.length) {
    const c = text[at];
    if (c === "\\") {
      const n = text[at + 1];
      at += 2;
      if (n === undefined) throw J.error("java/util/regex/PatternSyntaxException", "Unexpected end near " + text);
      if (n === "Q") { let end = text.indexOf("\\E", at); if (end < 0) end = text.length; for (const x of text.slice(at, end)) out += plain(x); at = end + 2; continue; }
      if (n === "E") continue;
      if (n === "p" || n === "P") {
        let name = text[at];
        if (name === "{") { const end = text.indexOf("}", at); name = text.slice(at + 1, end); at = end + 1; } else at++;
        const own = named[name];
        if (own) out += inside ? (n === "P" ? (own.startsWith("\\p") ? own.replace("\\p", "\\P") : own) : own) : "[" + (n === "P" ? "^" : "") + own + "]";
        else out += "\\" + n + "{" + (name.startsWith("In") ? "L" : name.startsWith("Is") && !/^Is(Latin|Greek|Cyrillic|Han|Hiragana|Katakana|Arabic|Hebrew|Thai|Hangul)$/.test(name) ? name.slice(2) : name.startsWith("Is") ? "Script=" + name.slice(2) : name) + "}";
        continue;
      }
      if (n === "s") { out += inside ? "\\t\\n\\v\\f\\r " : "[\\t\\n\\v\\f\\r ]"; continue; }
      if (n === "S" && !inside) { out += "[^\\t\\n\\v\\f\\r ]"; continue; }
      if (n === "h") { out += inside ? " \\t\\xa0\\u1680\\u2000-\\u200a\\u202f\\u205f\\u3000" : "[ \\t\\xa0\\u1680\\u2000-\\u200a\\u202f\\u205f\\u3000]"; continue; }
      if (n === "R") { out += "(?:\\r\\n|[\\n\\v\\f\\r\\x85\\u2028\\u2029])"; continue; }
      if (n === "A") { out += "(?<![\\s\\S])"; continue; }
      if (n === "z") { out += "(?![\\s\\S])"; continue; }
      if (n === "Z") { out += "(?=\\n?(?![\\s\\S]))"; continue; }
      if (n === "G") continue;
      if (n === "e") { out += "\\x1b"; continue; }
      if (n === "a") { out += "\\x07"; continue; }
      if (n === "x" && text[at] === "{") { const end = text.indexOf("}", at); out += "\\u" + text.slice(at, end + 1); at = end + 1; continue; }
      if (n === "0") { const o = /^[0-7]{1,3}/.exec(text.slice(at)); out += "\\x" + parseInt(o ? o[0] : "0", 8).toString(16).padStart(2, "0"); at += o ? o[0].length : 0; continue; }
      if (/[a-zA-Z0-9]/.test(n)) { out += "\\" + n; continue; }
      out += plain(n);
      continue;
    }
    if (inside) {
      if (c === "[") { inside++; sets.push(out.length); out += ""; at++; if (text[at] === "^") at++; continue; }
      if (c === "]" ) { inside--; if (!inside) out += "]"; at++; continue; }
      if (c === "&" && text.startsWith("&&[^", at)) {
        // What is left out of a set goes in front of it as a look ahead.
        const end = text.indexOf("]", at);
        const open = sets[0];
        out = out.slice(0, open) + "(?!" + rewrite(text.slice(at + 2, end + 1), 0).text + ")" + out.slice(open);
        at = end + 1;
        continue;
      }
      out += c === "-" && (text[at + 1] === "]" || /[[^]$/.test(out)) ? "\\-" : c === "-" && /\\[dwsDW]$/.test(out) ? "\\-" : /[(){}\/|]/.test(c) ? "\\" + c : c;
      at++;
      continue;
    }
    if (c === "[") { inside = 1; sets = [out.length]; out += "["; at++; if (text[at] === "^") { out += "^"; at++; } if (text[at] === "]") { out += "\\]"; at++; } continue; }
    if (c === "]" || c === "}") { out += "\\" + c; at++; continue; }
    if (c === "{") {
      const n = /^\{\d+(,\d*)?\}/.exec(text.slice(at));
      if (n) { out += n[0]; at += n[0].length; } else { out += "\\{"; at++; }
      if (n && text[at] === "+") at++;
      continue;
    }
    if (c === "(" && text[at + 1] === "?") {
      const set = /^\(\?([a-zA-Z]*)(?:-([a-zA-Z]+))?([:)])/.exec(text.slice(at));
      if (set && (set[1] || set[2])) {
        if (set[1].includes("i")) no = true;
        if (set[1].includes("m")) many = true;
        if (set[1].includes("s")) dot = true;
        if (set[1].includes("x")) spaced = true;
        if (set[3] === ":") out += "(?:";
        at += set[0].length;
        continue;
      }
      if (text[at + 2] === ">") { out += "(?:"; at += 3; continue; }
      out += "(?"; at += 2;
      if (text[at] === "<" || text[at] === ":" || text[at] === "=" || text[at] === "!") { out += text[at]; at++; }
      continue;
    }
    if ((c === "*" || c === "+" || c === "?") && text[at + 1] === "+") { out += c; at += 2; continue; }
    if (c === "$" && !many) { out += "(?=\\n?(?![\\s\\S]))"; at++; continue; }
    if (spaced && /\s/.test(c)) { at++; continue; }
    if (spaced && c === "#") { while (at < text.length && text[at] !== "\n") at++; continue; }
    out += c === "/" ? "\\/" : c;
    at++;
  }
  return { text: out, no, many, dot };
}

const compiled = new Map();
function pattern(text, flags) {
  const key = flags + text;
  let p = compiled.get(key);
  if (p) return p;
  const to = rewrite(text, flags);
  p = new (J.c("java/util/regex/Pattern").N)();
  p.text = text;
  p.bits = flags;
  p.marks = (to.no ? "i" : "") + (to.many ? "m" : "") + (to.dot ? "s" : "") + "u";
  p.src = to.text;
  try { p.find = new RegExp(to.text, p.marks + "g"); } catch (e) { throw J.error("java/util/regex/PatternSyntaxException", e.message + " near " + text); }
  p.count = new RegExp(to.text + "|", p.marks).exec("").length - 1;
  if (compiled.size > 500) compiled.clear();
  compiled.set(key, p);
  return p;
}

J.def("java/util/regex/Pattern", {
  f: { CASE_INSENSITIVE: 2, MULTILINE: 8, DOTALL: 32, UNICODE_CASE: 64, LITERAL: 16, COMMENTS: 4, UNIX_LINES: 1, CANON_EQ: 128, UNICODE_CHARACTER_CLASS: 256 },
  st: {
    ["compile(" + S + ")" + P]: (s) => pattern(s, 0), ["compile(" + S + "I)" + P]: pattern, ["matches(" + S + Q + ")Z"]: (p, s) => (pattern(p, 0).whole(J.str(s)) ? 1 : 0),
    ["quote(" + S + ")" + S]: (s) => "\\Q" + s.split("\\E").join("\\E\\\\E\\Q") + "\\E",
  },
  p: {
    ["matcher(" + Q + ")" + M](s) { return matcher(this, J.str(s)); }, ["pattern()" + S]() { return this.text; }, ["toString()" + S]() { return this.text; }, "flags()I"() { return this.bits; },
    ["split(" + Q + ")[" + S](s) { return J.list(this.cut(J.str(s), 0), "[" + S); }, ["split(" + Q + "I)[" + S](s, n) { return J.list(this.cut(J.str(s), n), "[" + S); },
    whole(s) { if (!this.all) this.all = new RegExp("^(?:" + this.src + ")$(?![\\s\\S])", this.marks.replace("m", "")); return this.all.exec(s); },
    front(s, at) { if (!this.sticky) this.sticky = new RegExp(this.src, this.marks + "y"); this.sticky.lastIndex = at; return this.sticky.exec(s); },
    cut(s, limit) {
      const out = [];
      let from = 0;
      this.find.lastIndex = 0;
      for (let m; (limit <= 0 || out.length < limit - 1) && (m = this.find.exec(s)); ) {
        const end = m.index + m[0].length;
        if (m[0] === "") { this.find.lastIndex = end + (s.codePointAt(end) > 65535 ? 2 : 1); if (end >= s.length) break; }
        if (end === 0 && m.index === 0) continue;
        out.push(s.slice(from, m.index));
        from = end;
      }
      if (from === 0 && !out.length) return [s];
      out.push(s.slice(from));
      if (limit === 0) while (out.length && out[out.length - 1] === "") out.pop();
      return out;
    },
    with(s, word, all) { const m = matcher(this, s); return m[(all ? "replaceAll(" : "replaceFirst(") + S + ")" + S](word); },
  },
});

function matcher(p, s) {
  const m = new (J.c("java/util/regex/Matcher").N)();
  m.p = p;
  return begin(m, s);
}
// The whole text, the part of it that is looked at and where that part begins.
function begin(m, text) { m.all = m.s = text; m.off = 0; m.at = 0; m.m = null; m.last = 0; return m; }
const took = (m) => { if (!m.m) throw J.error("java/lang/IllegalStateException", "No match found"); return m.m; };
const place = (m, g) => {
  took(m);
  if (g === 0) return [m.m.index, m.m.index + m.m[0].length];
  if (m.m[g] === undefined) return [-1, -1];
  if (!m.d) { const re = new RegExp(m.p.src, m.p.marks + "dy"); re.lastIndex = m.m.index; m.d = re.exec(m.s); }
  return m.d && m.d.indices[g] ? m.d.indices[g] : [-1, -1];
};
function fill(m, word) {
  let out = "";
  for (let i = 0; i < word.length; i++) {
    const c = word[i];
    if (c === "\\") { out += word[++i] || ""; continue; }
    if (c !== "$") { out += c; continue; }
    if (word[i + 1] === "{") { const end = word.indexOf("}", i); const v = m.m.groups[word.slice(i + 2, end)]; out += v === undefined ? "" : v; i = end; continue; }
    let g = Number(word[++i]);
    if (g !== g) throw J.error("java/lang/IllegalArgumentException", "Illegal group reference");
    if (g > m.p.count) throw J.error("java/lang/IndexOutOfBoundsException", "No group " + g);
    while (/\d/.test(word[i + 1] || "") && g * 10 + Number(word[i + 1]) <= m.p.count) g = g * 10 + Number(word[++i]);
    out += m.m[g] === undefined ? "" : m.m[g];
  }
  return out;
}
function find(m, at) {
  m.d = null;
  if (at > m.s.length) { m.m = null; return 0; }
  m.p.find.lastIndex = at;
  m.m = m.p.find.exec(m.s);
  if (!m.m) return 0;
  const end = m.m.index + m.m[0].length;
  m.at = m.m[0] === "" ? end + 1 : end;
  return 1;
}
const over = (m, word) => {
  let out = "", from = 0;
  for (let ok = find(m, 0); ok; ok = find(m, m.at)) { out += m.s.slice(from, m.m.index) + word(m); from = m.m.index + m.m[0].length; }
  return out + m.s.slice(from);
};
const SBF = "Ljava/lang/StringBuffer;", SBD = "Ljava/lang/StringBuilder;";
const matcherMethods = {
  "find()Z"() { return find(this, this.at); }, "find(I)Z"(at) { begin(this, this.all); return find(this, at); },
  "matches()Z"() { this.d = null; this.m = this.p.whole(this.s); return this.m ? 1 : 0; },
  "lookingAt()Z"() { this.d = null; this.m = this.p.front(this.s, 0); if (this.m) this.at = this.m.index + this.m[0].length; return this.m ? 1 : 0; },
  ["group()" + S]() { return took(this)[0]; },
  ["group(I)" + S](g) { took(this); if (g < 0 || g > this.p.count) throw J.error("java/lang/IndexOutOfBoundsException", "No group " + g); const v = this.m[g]; return v === undefined ? null : v; },
  ["group(" + S + ")" + S](n) { const all = took(this).groups; if (!all || !(n in all)) throw J.error("java/lang/IllegalArgumentException", "No group with name <" + n + ">"); return all[n] === undefined ? null : all[n]; },
  ["start(" + S + ")I"](n) { const v = took(this).groups[n]; if (v === undefined) return -1; for (let g = 1; g <= this.p.count; g++) if (this.m[g] === v) return place(this, g)[0] + this.off; return -1; },
  ["end(" + S + ")I"](n) { const v = took(this).groups[n]; if (v === undefined) return -1; for (let g = 1; g <= this.p.count; g++) if (this.m[g] === v) return place(this, g)[1] + this.off; return -1; },
  "groupCount()I"() { return this.p.count; }, "start()I"() { return took(this).index + this.off; }, "end()I"() { return took(this).index + this.m[0].length + this.off; },
  "start(I)I"(g) { const at = place(this, g)[0]; return at < 0 ? at : at + this.off; }, "end(I)I"(g) { const at = place(this, g)[1]; return at < 0 ? at : at + this.off; },
  ["pattern()" + P]() { return this.p; }, "hitEnd()Z"() { return !this.m || this.m.index + this.m[0].length === this.s.length ? 1 : 0; },
  ["reset()" + M]() { return begin(this, this.all); }, ["reset(" + Q + ")" + M](s) { return begin(this, J.str(s)); },
  ["region(II)" + M](a, b) { begin(this, this.all); this.s = this.all.slice(a, b); this.off = a; return this; }, "regionStart()I"() { return this.off; }, "regionEnd()I"() { return this.off + this.s.length; }, ["useTransparentBounds(Z)" + M]() { return this; }, ["useAnchoringBounds(Z)" + M]() { return this; }, ["usePattern(" + P + ")" + M](p) { this.p = p; this.m = null; return this; },
  ["toMatchResult()Ljava/util/regex/MatchResult;"]() { return Object.assign(new (this.$c.N)(), this); },
  ["replaceAll(" + S + ")" + S](word) { begin(this, this.all); return over(this, (m) => fill(m, word)); },
  ["replaceFirst(" + S + ")" + S](word) { begin(this, this.all); return find(this, 0) ? this.s.slice(0, this.m.index) + fill(this, word) + this.s.slice(this.m.index + this.m[0].length) : this.s; },
};
for (const B of [SBF, SBD]) {
  matcherMethods["appendReplacement(" + B + S + ")" + M] = function (out, word) { out.v += this.all.slice(this.last, took(this).index + this.off) + fill(this, word); this.last = this.m.index + this.m[0].length + this.off; return this; };
  matcherMethods["appendTail(" + B + ")" + B] = function (out) { out.v += this.all.slice(this.last); return out; };
}
J.def("java/util/regex/Matcher", { i: ["java/util/regex/MatchResult"], p: matcherMethods, st: { ["quoteReplacement(" + S + ")" + S]: (s) => s.replace(/[\\$]/g, "\\$&") } });

const C = "Ljava/lang/Class;";
const none = (kind, what) => J.error("java/lang/" + kind, what);

// Text as bytes and back. The system helps with the sets that are not common.
const nameOf = (n) => { const u = n.toUpperCase(); return { UTF8: "UTF-8", LATIN1: "ISO-8859-1", "ISO8859-1": "ISO-8859-1", ASCII: "US-ASCII" }[u] || u; };
J.encode = function (s, name) {
  name = nameOf(name);
  if (name === "ISO-8859-1" || name === "US-ASCII") { const out = new Int8Array(s.length), most = name === "US-ASCII" ? 127 : 255; for (let i = 0; i < s.length; i++) { const c = s.charCodeAt(i); out[i] = c > most ? 63 : c; } return out; }
  if (name.startsWith("UTF-16")) { const small = name === "UTF-16LE", head = name === "UTF-16" ? 2 : 0; const out = new Int8Array(s.length * 2 + head); if (head) { out[0] = -2; out[1] = -1; } for (let i = 0; i < s.length; i++) { const c = s.charCodeAt(i); out[head + i * 2 + (small ? 1 : 0)] = c >> 8; out[head + i * 2 + (small ? 0 : 1)] = c; } return out; }
  if (name !== "UTF-8") return __jar_encode(name, s);
  const out = new Int8Array(s.length * 3);
  let n = 0;
  for (let i = 0; i < s.length; i++) {
    let c = s.charCodeAt(i);
    if (c < 128) { out[n++] = c; continue; }
    if (c < 2048) { out[n++] = 192 | (c >> 6); out[n++] = 128 | (c & 63); continue; }
    if (c >= 0xd800 && c < 0xe000) {
      const next = s.charCodeAt(i + 1);
      if (c < 0xdc00 && next >= 0xdc00 && next < 0xe000) { c = ((c - 0xd800) << 10) + (next - 0xdc00) + 0x10000; i++; out[n++] = 240 | (c >> 18); out[n++] = 128 | ((c >> 12) & 63); out[n++] = 128 | ((c >> 6) & 63); out[n++] = 128 | (c & 63); } else out[n++] = 63;
      continue;
    }
    out[n++] = 224 | (c >> 12); out[n++] = 128 | ((c >> 6) & 63); out[n++] = 128 | (c & 63);
  }
  return out.slice(0, n);
};
J.decode = function (bytes, name) {
  name = nameOf(name);
  if (name === "US-ASCII" || name === "ISO-8859-1") { let out = ""; for (let i = 0; i < bytes.length; i += 8192) out += String.fromCharCode.apply(null, new Uint8Array(bytes.slice(i, i + 8192).buffer)); return out; }
  return __jar_decode(name, bytes.slice());
};
const Z = "Ljava/nio/charset/Charset;";
const sets = new Map();
const charset = (name) => {
  const n = nameOf(J.nn(name));
  let set = sets.get(n);
  if (!set) {
    if (!/^[A-Z0-9][A-Z0-9_:.+-]*$/.test(n)) throw J.error("java/nio/charset/IllegalCharsetNameException", name);
    if (!__jar_charset(n)) throw J.error("java/nio/charset/UnsupportedCharsetException", name);
    set = new (J.c("java/nio/charset/Charset").N)(); set.name = n; sets.set(n, set);
  }
  return set;
};
J.def("java/nio/charset/Charset", {
  st: { ["forName(" + S + ")" + Z]: charset, ["defaultCharset()" + Z]: () => charset("UTF-8"), ["isSupported(" + S + ")Z"]: (n) => (__jar_charset(nameOf(n)) ? 1 : 0) },
  p: { ["name()" + S]() { return this.name; }, ["displayName()" + S]() { return this.name; }, ["toString()" + S]() { return this.name; }, "canEncode()Z"() { return 1; }, "hashCode()I"() { return J.hash(this.name); }, ["equals(" + O + ")Z"](o) { return this === o ? 1 : 0; }, "newDecoder()Ljava/nio/charset/CharsetDecoder;"() { return J.of("java/nio/charset/CharsetDecoder", "(" + Z + ")V", this); }, "newEncoder()Ljava/nio/charset/CharsetEncoder;"() { return Object.assign(new (J.c("java/nio/charset/CharsetEncoder").N)(), { name: this.name }); } },
});
J.def("java/nio/charset/CharsetEncoder", { p: { "canEncode(C)Z"(c) { return this.name === "US-ASCII" ? (c < 128 ? 1 : 0) : this.name === "ISO-8859-1" ? (c < 256 ? 1 : 0) : 1; }, ["canEncode(" + Q + ")Z"](s) { for (const c of J.str(s)) if (!this["canEncode(C)Z"](c.codePointAt(0))) return 0; return 1; }, [`charset()${Z}`]() { return charset(this.name); } } });
J.def("java/nio/charset/StandardCharsets", { init(t) { for (const n of ["UTF_8", "US_ASCII", "ISO_8859_1", "UTF_16", "UTF_16BE", "UTF_16LE"]) t.s["java/nio/charset/StandardCharsets." + n] = charset(n.replace(/_/g, "-")); } });

// Where our Java files hand over to JavaScript.
const spot = (k) => {
  if (k === null || typeof k === "string") return k;
  const kinds = k.$i;
  if (kinds && kinds["java/lang/Integer"]) return k.v;
  return J.hash(k) + 0.5;
};
J.change("java/util/HashMap", {
  ["newTable()" + O]: () => new Map(),
  ["place(" + O + O + ")" + O](table, key) { const n = table.get(spot(key)); return n === undefined ? null : n; },
  ["place(" + O + O + O + ")V"](table, key, node) { if (node === null) table.delete(spot(key)); else table.set(spot(key), node); },
});
J.change("java/util/Objects", { ["equals(" + O + O + ")Z"]: (a, b) => (J.same(a, b) ? 1 : 0) });
J.change("java/util/concurrent/atomic/Fields", {
  ["key(" + C + S + ")" + S]: (t, name) => { const f = J.fieldOf(t, name); if (!f) throw none("NoSuchFieldError", name); return f.key; },
  ["getInteger(" + O + S + ")I"]: (o, k) => o[k], ["setInteger(" + O + S + "I)V"](o, k, v) { o[k] = v; }, ["getLong(" + O + S + ")J"]: (o, k) => o[k], ["setLong(" + O + S + "J)V"](o, k, v) { o[k] = v; }, ["get(" + O + S + ")" + O]: (o, k) => o[k], ["set(" + O + S + O + ")V"](o, k, v) { o[k] = v; },
});

// Arrays.
const arrays = {};
const fair = (from, to, n) => { if (from > to) throw none("IllegalArgumentException", from + " > " + to); if (from < 0 || to > n) throw none("ArrayIndexOutOfBoundsException", "" + (from < 0 ? from : to)); };
const longer = (a, n) => { if (n < 0) throw none("NegativeArraySizeException", "" + n); if (n <= a.length) { const out = a.slice(0, n); if (a.$t) out.$t = a.$t; return out; } const out = J.array(J.kind(a), n); if (a.$t) for (let i = 0; i < a.length; i++) out[i] = a[i]; else out.set(a); return out; };
const texts = { D: J.doubleText, F: J.floatText, C: (c) => String.fromCharCode(c), Z: (v) => (v ? "true" : "false"), [O]: J.str };
for (const k of ["B", "C", "S", "I", "J", "F", "D", "Z", O]) {
  const A = "[" + k, hash = k === O ? J.hash : (v) => J.c(J.boxes[k]).s["hashCode(" + k + ")I"](v);
  arrays["copyOf(" + A + "I)" + A] = longer;
  arrays["copyOfRange(" + A + "II)" + A] = (a, from, to) => { if (from < 0 || from > a.length) fair(from, a.length, a.length); const cut = a.slice(from, Math.min(to, a.length)); if (a.$t) cut.$t = a.$t; return to <= a.length ? cut : longer(cut, to - from); };
  arrays["fill(" + A + k + ")V"] = (a, v) => { a.fill(v); };
  arrays["fill(" + A + "II" + k + ")V"] = (a, from, to, v) => { fair(from, to, a.length); a.fill(v, from, to); };
  arrays["equals(" + A + A + ")Z"] = (a, b) => { if (a === b) return 1; if (a === null || b === null || a.length !== b.length) return 0; for (let i = 0; i < a.length; i++) if (k === O ? !J.same(a[i], b[i]) : a[i] !== b[i]) return 0; return 1; };
  arrays["hashCode(" + A + ")I"] = (a) => { if (a === null) return 0; let h = 1; for (let i = 0; i < a.length; i++) h = (Math.imul(31, h) + hash(a[i])) | 0; return h; };
  arrays["toString(" + A + ")" + S] = (a) => (a === null ? "null" : "[" + Array.from(a, texts[k] || String).join(", ") + "]");
  if (k !== O && k !== "Z") { arrays["sort(" + A + ")V"] = (a) => { a.sort(); }; arrays["sort(" + A + "II)V"] = (a, from, to) => { a.subarray(from, to).sort(); }; arrays["binarySearch(" + A + k + ")I"] = (a, v) => search(a.length, (i) => J.order(a[i], v, 0)); arrays["binarySearch(" + A + "II" + k + ")I"] = (a, from, to, v) => search(to, (i) => J.order(a[i], v, 0), from); }
}
const search = (n, side, from) => { let low = from || 0, high = n - 1; while (low <= high) { const mid = (low + high) >>> 1, s = side(mid); if (s === 0) return mid; if (s < 0) low = mid + 1; else high = mid - 1; } return -low - 1; };
const CMP = "Ljava/util/Comparator;", way = "compare(" + O + O + ")I";
const by = (c) => (c === null ? (a, b) => a["compareTo(" + O + ")I"](b) : (a, b) => c[way](a, b));
arrays["copyOf([" + O + "I" + C + ")[" + O] = (a, n, t) => { const out = longer(a, n); out.$t = t.name; return out; };
arrays["copyOfRange([" + O + "II" + C + ")[" + O] = (a, from, to, t) => { const out = arrays["copyOfRange([" + O + "II)[" + O](a, from, to); out.$t = t.name; return out; };
arrays["sort([" + O + ")V"] = (a) => { a.sort(by(null)); };
arrays["sort([" + O + CMP + ")V"] = (a, c) => { a.sort(by(c)); };
arrays["sort([" + O + "II" + CMP + ")V"] = (a, from, to, c) => { const part = a.slice(from, to).sort(by(c)); for (let i = 0; i < part.length; i++) a[from + i] = part[i]; };
arrays["sort([" + O + "II)V"] = (a, from, to) => arrays["sort([" + O + "II" + CMP + ")V"](a, from, to, null);
arrays["binarySearch([" + O + O + ")I"] = (a, v) => search(a.length, (i) => a[i]["compareTo(" + O + ")I"](v));
arrays["binarySearch([" + O + O + CMP + ")I"] = (a, v, c) => search(a.length, (i) => by(c)(a[i], v));
arrays["asList([" + O + ")Ljava/util/List;"] = (a) => { const list = J.of("java/util/ArraysList", "([" + O + ")V", a); return list; };
arrays["deepToString([" + O + ")" + S] = (a) => "[" + a.map((v) => (Array.isArray(v) ? arrays["deepToString([" + O + ")" + S](v) : J.str(v))).join(", ") + "]";
J.def("java/util/Arrays", { st: arrays });
})(J);
