// Pages of a site, read by a parser of the system and put together here the way jsoup keeps them.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", N = "org/jsoup/nodes/", P = "org/jsoup/parser/";
const PARENT = N + "Node.parentNode", PLACE = N + "Node.siblingIndex";
const TAG = N + "Element.tag", CHILDREN = N + "Element.childNodes", NAMED = N + "Element.attributes";
const SIZE = N + "Attributes.size", KEYS = N + "Attributes.keys", VALUES = N + "Attributes.vals";
const ITEMS = "java/util/ArrayList.items", COUNT = "java/util/ArrayList.size", VALID = N + "Element$NodeList.validChildren";
const WHOLE = N + "LeafNode.value", OPTIONS = P + "Tag.options", FIELDS = N + "FormElement.linkedEls";
const HTML = "http://www.w3.org/1999/xhtml", CLOSED = 32, DEEPEST = 512;

// All a reader still holds.
function drain(reader) {
  const inside = reader["org/jsoup/internal/SimpleStreamReader.in"], decoder = reader["org/jsoup/internal/SimpleStreamReader.decoder"];
  if (inside && decoder) return J.decode(J.drain(inside), J.str(decoder["charset()Ljava/nio/charset/Charset;"]()));
  let out = "";
  const letters = new Uint16Array(32768);
  for (;;) {
    const n = reader["read([CII)I"](letters, 0, letters.length);
    if (n < 0) return out;
    out += J.fromChars(letters, 0, n);
  }
}

function build(page, address, parser) {
  const E = J.c(N + "Element").N, A = J.c(N + "Attributes").N, L = J.c(N + "Element$NodeList").N, F = J.c(N + "FormElement").N;
  const T = J.c(N + "TextNode").N, D = J.c(N + "DataNode").N, C = J.c(N + "Comment").N, X = J.c(N + "CDataNode").N;
  const none = J.c(N + "Element").s[N + "Element.EmptyNodeList"];
  const set = parser["tagSet()L" + P + "TagSet;"]();
  const names = page.names, tags = [], nodes = page.nodes, seen = [];
  for (let i = 0; i < page.tags.length; i += 4) {
    const space = page.tags[i + 2];
    const tag = set["valueOf(" + S + S + S + "Z)L" + P + "Tag;"](page.tags[i], page.tags[i + 1], space, space === HTML ? 0 : 1);
    if (page.tags[i + 3]) tag[OPTIONS] |= CLOSED;
    tags.push(tag);
  }
  let at = 0;
  const fill = (parent) => {
    const count = nodes[at++];
    if (count === 0) return;
    const items = new Array(count);
    items.$t = "[Ljava/lang/Object;";
    const list = new L();
    list[ITEMS] = items;
    list[COUNT] = count;
    list[VALID] = 1;
    parent[CHILDREN] = list;
    for (let i = 0; i < count; i++) {
      const kind = nodes[at++];
      let node;
      if (kind >= 0) {
        const tag = tags[kind];
        const more = nodes[at++];
        node = tag[P + "Tag.normalName"] === "form" ? J.make(J.c(N + "FormElement"), "<init>(L" + P + "Tag;" + S + "L" + N + "Attributes;)V", [tag, null, null]) : new E();
        node[PARENT] = parent;
        node[PLACE] = i;
        node[TAG] = tag;
        node[CHILDREN] = none;
        if (more > 0) {
          const keys = new Array(more), values = new Array(more);
          for (let n = 0; n < more; n++) { keys[n] = names[nodes[at++]]; values[n] = nodes[at++]; }
          keys.$t = "[Ljava/lang/String;";
          values.$t = "[Ljava/lang/Object;";
          const named = new A();
          named[SIZE] = more;
          named[KEYS] = keys;
          named[VALUES] = values;
          node[NAMED] = named;
        }
        seen.push(node);
        fill(node);
      } else {
        if (kind === -4) {
          node = J.of(N + "DocumentType", "(" + S + S + S + ")V", nodes[at], nodes[at + 1], nodes[at + 2]);
          if (nodes[at + 3]) node["setPubSysKey(" + S + ")V"](nodes[at + 3]);
          at += 4;
        } else {
          node = kind === -1 ? new T() : kind === -2 ? new D() : kind === -3 ? new C() : new X();
          node[WHOLE] = nodes[at++];
        }
        node[PARENT] = parent;
        node[PLACE] = i;
      }
      items[i] = node;
    }
  };
  const doc = J.of(N + "Document", "(" + S + S + ")V", parser["defaultNamespace()" + S](), address);
  doc["parser(L" + P + "Parser;)L" + N + "Document;"](parser);
  if (page.base !== address) doc["setBaseUri(" + S + ")V"](page.base);
  if (page.quirks !== "noQuirks") doc[N + "Document.quirksMode"] = J.c(N + "Document$QuirksMode").s[N + "Document$QuirksMode." + page.quirks];
  seen.push(doc);
  at = 2;
  fill(doc);
  for (const [form, fields] of page.forms) for (const field of fields) seen[form][FIELDS]["add(Ljava/lang/Object;)Z"](seen[field]);
  return doc;
}

// A parser with settings of its own, or one that has to report faults, still runs as it is.
J.around(P + "TreeBuilder", "parse(Ljava/io/Reader;" + S + "L" + P + "Parser;)L" + N + "Document;", (first) => function (reader, address, parser) {
  const settings = parser["settings()L" + P + "ParseSettings;"](), set = parser[P + "Parser.tagSet"];
  const plain = this.$c.n === P + "HtmlTreeBuilder" && !parser["isTrackErrors()Z"]() && !parser["isTrackPosition()Z"]() && parser["getMaxDepth()I"]() === DEEPEST &&
    !settings["preserveTagCase()Z"]() && !settings["preserveAttributeCase()Z"]() && (set === null || set[P + "TagSet.customizers"] === null);
  if (!plain || reader === null || address === null) return first.call(this, reader, address, parser);
  const text = drain(reader), read = __jar_page(text, address, false);
  // A page with a rare piece in it is read by the parser that came along, which is slower but knows all of them.
  return read === "" ? first.call(this, J.of("java/io/StringReader", "(" + S + ")V", text), address, parser) : build(JSON.parse(read), address, parser);
});

// Small texts with tags in them, such as a description.
J.around(P + "Parser", "parseBodyFragment(" + S + S + ")L" + N + "Document;", (first) => (html, address) => {
  if (html === null || address === null) return first(html, address);
  const read = __jar_page(html, address, true);
  return read === "" ? first(html, address) : build(JSON.parse(read), address, J.c(P + "Parser").s["htmlParser()L" + P + "Parser;"]());
});
})(J);
