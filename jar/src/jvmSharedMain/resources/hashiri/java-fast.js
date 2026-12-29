// Methods of the packed libraries that run thousands of times for one page, written again the short way.
// Each one answers exactly what the translated one does.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", Q = "Ljava/lang/CharSequence;", N = "org/jsoup/nodes/";
const PARENT = N + "Node.parentNode", PLACE = N + "Node.siblingIndex", CHILDREN = N + "Element.childNodes", VALID = N + "Element$NodeList.validChildren";
const ITEMS = "java/util/ArrayList.items", COUNT = "java/util/ArrayList.size";

// Every byte an input still holds.
J.drain = function (input) {
  const parts = [];
  let size = 0;
  for (;;) {
    const piece = new Int8Array(65536), n = input["read([BII)I"](piece, 0, piece.length);
    if (n < 0) break;
    parts.push(piece.subarray(0, n));
    size += n;
  }
  if (parts.length === 1) return parts[0];
  const all = new Int8Array(size);
  let at = 0;
  for (const part of parts) { all.set(part, at); at += part.length; }
  return all;
};

// The nodes of a page, one after another.
const after = (node) => {
  const parent = node[PARENT];
  if (parent === null) return null;
  const list = parent[CHILDREN], next = (list[VALID] ? node[PLACE] : node["siblingIndex()I"]()) + 1;
  return next < list[COUNT] ? list[ITEMS][next] : null;
};
J.change(N + "Node", { ["nextSibling()L" + N + "Node;"]() { return after(this); } });
const I = N + "NodeIterator.";
J.change(N + "NodeIterator", {
  ["findNextNode()L" + N + "Node;"]() {
    const root = this[I + "root"], kind = this[I + "type"].name;
    let node = this[I + "current"];
    for (;;) {
      const list = node[CHILDREN];
      if (list !== undefined && list[COUNT] > 0) node = list[ITEMS][0];
      else {
        for (;;) {
          if (node === root) return null;
          const next = after(node);
          if (next !== null) { node = next; break; }
          node = node[PARENT];
          if (node === null) return null;
        }
      }
      if (node.$i[kind] === 1) return node;
    }
  },
});

const low = (c) => (c >= 65 && c <= 90 ? c + 32 : c);
const sameLetters = (a, b) => {
  if (a === b) return true;
  if (a.length !== b.length) return false;
  for (let i = 0; i < a.length; i++) if (low(a.charCodeAt(i)) !== low(b.charCodeAt(i))) return false;
  return true;
};
const large = /[A-Z]/, larger = /[A-Z]+/g;
J.change("org/jsoup/internal/Normalizer", {
  ["equalsIgnoreAsciiCase(" + S + S + ")Z"]: (a, b) => (b !== null && sameLetters(a, b) ? 1 : 0),
  ["asciiLowerCase(" + S + ")" + S]: (s) => (s === null ? "" : large.test(s) ? s.replace(larger, (part) => part.toLowerCase()) : s),
});

// One of the words of a value, such as one class of an element.
const M = "org/jsoup/internal/CssMatching", K = M + "$TokenCase", space = /[ \t\n\f\r]/;
J.around(M, "matchesToken(" + S + S + "L" + K + ";)Z", (first) => {
  let exact = null;
  return function (text, word, kind) {
    if (exact === null) exact = J.c(K).s[K + ".Sensitive"];
    if (kind !== exact) return first(text, word, kind);
    const size = word.length;
    if (size === 0 || text.length < size || space.test(word)) return 0;
    if (text.length === size) return text === word ? 1 : 0;
    for (let at = text.indexOf(word); at >= 0; at = text.indexOf(word, at + 1)) {
      if ((at === 0 || space.test(text[at - 1])) && (at + size === text.length || space.test(text[at + size]))) return 1;
    }
    return 0;
  };
});

// The names of signs such as &amp; with their numbers. Each one looks like name=number,number;place& with the second number only for a few.
const E = N + "Entities", W = E + "$EscapeMode";
J.change(E, {
  ["load(L" + W + ";" + S + "I)V"](mode, text, size) {
    const names = J.array("[" + S, size), codes = new Int32Array(size), sorted = new Int32Array(size), named = J.array("[" + S, size);
    const double = J.c(E).s[E + ".multipoints"];
    let at = 0;
    for (const one of text.split("&")) {
      if (one === "") continue;
      const eq = one.indexOf("="), end = one.indexOf(";", eq), name = one.slice(0, eq), numbers = one.slice(eq + 1, end).split(",");
      const code = parseInt(numbers[0], 36), place = parseInt(one.slice(end + 1), 36);
      names[at] = name;
      codes[at++] = code;
      sorted[place] = code;
      named[place] = name;
      if (numbers.length > 1) double["put(" + O + O + ")" + O](name, String.fromCodePoint(code, parseInt(numbers[1], 36)));
    }
    if (at !== size) throw J.error("java/lang/IllegalArgumentException", "Unexpected count of entities loaded");
    mode[W + ".nameKeys"] = names;
    mode[W + ".codeVals"] = codes;
    mode[W + ".codeKeys"] = sorted;
    mode[W + ".nameVals"] = named;
  },
});

// Looking for one letter in a text.
const T = "kotlin/text/StringsKt__StringsKt", IN = "indexOf(" + Q + "CIZ)I", HAS = "contains(" + Q + "CZ)Z";
const letter = String.fromCharCode;
J.around(T, IN, (first) => (text, c, from, no) => (no || typeof text !== "string" ? first(text, c, from, no) : text.indexOf(letter(c), from)));
J.around(T, "indexOf$default(" + Q + "CIZI" + O + ")I", (first) => (text, c, from, no, left, none) =>
  (typeof text !== "string" || (no && !(left & 4)) ? first(text, c, from, no, left, none) : text.indexOf(letter(c), left & 2 ? 0 : from)));
J.around(T, HAS, (first) => (text, c, no) => (no || typeof text !== "string" ? first(text, c, no) : text.includes(letter(c)) ? 1 : 0));
J.around(T, "contains$default(" + Q + "CZI" + O + ")Z", (first) => (text, c, no, left, none) =>
  (typeof text !== "string" || (no && !(left & 2)) ? first(text, c, no, left, none) : text.includes(letter(c)) ? 1 : 0));

// The name of a site in plain letters needs no table of the letters of the world.
const plain = /^[a-zA-Z0-9._-]+$/;
J.around("okhttp3/internal/_HostnamesCommonKt", "idnToAscii(" + S + ")" + S, (first) => (name) => {
  if (!plain.test(name)) return first(name);
  const small = name.toLowerCase();
  return small.includes("xn--") ? first(name) : small;
});

// A text inside JSON. Its end is searched for instead of looking at every letter, and one with escapes is read by the engine.
const LEXER = "kotlinx/serialization/json/internal/AbstractJsonLexer", TEXTS = "kotlinx/serialization/json/internal/StringJsonLexer";
const AT = LEXER + ".currentPosition", WORDS = TEXTS + ".source", QUOTE = 34, SLASH = 92;
const closing = (text, from) => {
  for (let end = text.indexOf('"', from); end >= 0; end = text.indexOf('"', end + 1)) {
    let at = end - 1;
    while (at >= from && text.charCodeAt(at) === SLASH) at--;
    if ((end - at) % 2 === 1) return end;
  }
  return -1;
};
J.around(LEXER, "consumeString(" + Q + "II)" + S, (first) => function (text, start, from) {
  const end = typeof text === "string" && this[WORDS] !== undefined ? closing(text, from) : -1;
  if (end < 0) return first.call(this, text, start, from);
  let words = text.slice(start, end);
  if (words.includes("\\")) {
    // What the engine does not take, such as a bare new line, goes the long way.
    try { words = JSON.parse('"' + words + '"'); } catch (e) { return first.call(this, text, start, from); }
  }
  this[AT] = end + 1;
  return words;
});
J.around(TEXTS, "consumeKeyString()" + S, (first) => function () {
  const before = this[AT];
  this["consumeNextToken(C)V"](QUOTE);
  const text = this[WORDS], from = this[AT], end = text.indexOf('"', from);
  if (end < 0) {
    this[AT] = before;
    return first.call(this);
  }
  const words = text.slice(from, end);
  if (words.includes("\\")) return this["consumeString(" + Q + "II)" + S](text, from, from);
  this[AT] = end + 1;
  return words;
});

// JSON that comes as a stream is read whole, as reading a text is much quicker than reading piece by piece.
const JS = "Lkotlinx/serialization/json/Json;", D = "Lkotlinx/serialization/DeserializationStrategy;";
const readJson = (json, kind, text) => json["decodeFromString(" + D + S + ")" + O](kind, text);
const Z = "Lkotlinx/serialization/SerializationStrategy;";
const writeJson = (json, kind, value) => json["encodeToString(" + Z + O + ")" + S](kind, value);
J.change("kotlinx/serialization/json/JvmStreamsKt", {
  ["encodeToStream(" + JS + Z + O + "Ljava/io/OutputStream;)V"]: (json, kind, value, out) => { out["write([B)V"](J.encode(writeJson(json, kind, value), "UTF-8")); },
  ["decodeFromStream(" + JS + D + "Ljava/io/InputStream;)" + O]: (json, kind, input) => readJson(json, kind, J.decode(J.drain(input), "UTF-8")),
});
J.change("kotlinx/serialization/json/okio/OkioStreamsKt", {
  ["encodeToBufferedSink(" + JS + Z + O + "Lokio/BufferedSink;)V"]: (json, kind, value, sink) => { sink["writeUtf8(" + S + ")Lokio/BufferedSink;"](writeJson(json, kind, value)); },
  ["decodeFromBufferedSource(" + JS + D + "Lokio/BufferedSource;)" + O]: (json, kind, source) => readJson(json, kind, source["readUtf8()" + S]()),
});
})(J);
