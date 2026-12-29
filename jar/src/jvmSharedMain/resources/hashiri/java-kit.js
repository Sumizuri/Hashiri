// The doors between the kit and the app, and the calls that come in from the app.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;", R = "Ljava/lang/Runnable;";
// The app side takes the whole memory behind an array, so a piece of a bigger one is copied out first.
const whole = (array) => (array.byteLength === array.buffer.byteLength ? array : array.slice());
const run = (r) => () => r["run()V"]();
const boxed = (v) => {
  if (v === null || v === undefined) return null;
  if (Array.isArray(v)) return J.list(v.map(boxed), "[" + O);
  if (typeof v === "boolean") return J.box(v ? 1 : 0, "Z");
  if (typeof v === "number") return Number.isInteger(v) && Math.abs(v) < 2147483648 ? J.box(v, "I") : J.box(v, "D");
  return typeof v === "string" ? v : String(v);
};

J.change("com/notakari/hashiri/kit/Host", {
  ["send(" + S + S + "[" + S + "[B)[" + S](method, url, headers, body) {
    const answer = JSON.parse(__jar_send(JSON.stringify({ method, url, headers: Array.from(headers) }), body === null ? null : whole(body)));
    if (answer.error !== undefined) throw J.error("java/io/IOException", answer.error);
    return J.list(answer.head, "[" + S);
  },
  "received()[B": () => __jar_received(),
  ["userAgent()" + S]: () => __jar_agent(),
  ["setting(" + S + ")" + S]: (name) => __jar_setting(name),
  ["keep(" + S + S + ")V"]: (name, value) => { __jar_keep(name, value); },
  ["log(" + S + S + ")V"]: (level, text) => { __jar_log(level, text); },
  "openPicture([B)[I"(bytes) {
    const all = __jar_open_picture(whole(bytes));
    return all === null ? null : new Int32Array(all.buffer, all.byteOffset, all.byteLength >> 2);
  },
  ["packPicture([III" + S + "I)[B"]: (pixels, width, height, kind, quality) =>
    __jar_pack_picture(new Int8Array(whole(pixels).buffer), width, height, kind, quality),
  "openEngine()I": () => __jar_engine_open(),
  ["runEngine(I" + S + ")" + O](number, code) {
    try { return boxed(__jar_engine(number, code)); } catch (e) { throw J.error("java/lang/RuntimeException", String((e && e.message) || e)); }
  },
  "closeEngine(I)V": (number) => { __jar_engine_close(number); },
  ["openPage(" + S + "L" + "com/notakari/hashiri/kit/Hearer;)I"](agent, hearer) {
    let number;
    try { number = __jar_web("open", 0, JSON.stringify({ agent })); } catch (e) { throw J.error("java/lang/IllegalStateException", String((e && e.message) || e)); }
    J.pages.set(number, (words) => hearer["hear([" + S + ")V"](J.list(words, "[" + S)));
    return number;
  },
  ["loadPage(I" + S + S + S + ")V"]: (number, url, html, setup) => { __jar_web("load", number, JSON.stringify({ url, html, setup: JSON.parse(setup) })); },
  ["evalPage(I" + S + S + ")V"](number, id, code) {
    let plain = true;
    try { new Function("return (" + code + "\n)"); } catch (e) { plain = false; }
    __jar_web("eval", number, JSON.stringify({ id, code, plain }));
  },
  ["answerPage(I" + S + ")V"]: (number, answer) => { __jar_web("answer", number, JSON.stringify({ answer: JSON.parse(answer) })); },
  "closePage(I)V": (number) => { J.pages.delete(number); __jar_web("close", number, "{}"); },
  ["measure(" + S + "FZ)[F"]: (text, size, bold) => { const m = __jar_measure(text, size, bold !== 0); return m === null ? null : new Float32Array(m); },
  ["words(" + S + "FZF)[I"](text, size, bold, stroke) {
    const all = __jar_draw_words(text, size, bold !== 0, stroke);
    return all === null ? null : new Int32Array(all.buffer, all.byteOffset, all.byteLength >> 2);
  },
  ["post(" + R + ")V"]: (r) => J.post(run(r)),
  ["due(" + R + "Z)V"](r, main) { const go = run(r); J.due++; J.post(() => { J.due--; go(); }, main !== 0); },
  ["base64(" + S + "I)[B"]: (text, kind) => J.unb64(text, kind),
  "onMain()Z": () => (J.onMain ? 1 : 0),
  ["later(J" + R + "Z)" + O]: (millis, r, main) => { const o = new (J.c("java/lang/Object").N)(); o.timer = J.later(Number(millis), run(r), main !== 0); return o; },
  ["forget(" + O + ")V"]: (o) => J.forget(o.timer),
  "runUntil(Ljava/util/function/IntPredicate;)V": (done) => J.pump(() => done["test(I)Z"](0) !== 0),
});

// Work that failed after nobody was waiting for it any more only leaves a line in the log.
J.change("kotlinx/coroutines/internal/CoroutineExceptionHandlerImplKt", {
  "getPlatformExceptionHandlers()Ljava/util/Collection;": () => J.of("java/util/ArrayList", "()V"),
  "propagateExceptionFinalResort(Ljava/lang/Throwable;)V": (e) => { __jar_log("error", JSON.parse(told(e)).error); },
});

// These names say nothing the words after them do not say. The name of the first error is handed over on its own anyway.
const PLAIN = /^(?:java\.lang\.(?:Exception|RuntimeException|IllegalStateException|IllegalArgumentException)|java\.io\.IOException|eu\.kanade\.tachiyomi\.network\.HttpException): (?=\s*\S)/;

// An error the way a person can read it, with the first few that led to it.
function told(e) {
  const error = J.caught(e);
  const lines = [];
  let at = error;
  for (let i = 0; at !== null && at !== undefined && i < 4; i++) {
    let line = J.str(at);
    while (PLAIN.test(line)) line = line.replace(PLAIN, "");
    if (!lines.some((said) => said.includes(line))) lines.push(line);
    const next = at["getCause()Ljava/lang/Throwable;"]();
    at = next === at ? null : next;
  }
  return JSON.stringify({ error: lines.join("\n  because of "), kind: error.$c.n.replace(/\//g, "."), stack: String(error.js || error.stack || "") });
}

const runner = (key, args) => {
  try { return J.c("com/notakari/hashiri/kit/Runner").s[key](...args); } catch (e) { return told(e); }
};
globalThis.__jar_start = (name) => runner("open(" + S + ")" + S, [name]);
globalThis.__jar_ask = (at, what, text) => runner("ask(I" + S + S + ")" + S, [at, what, text]);
globalThis.__jar_picture = (at, url, image) => runner("picture(I" + S + S + ")[B", [at, url, image]);
})(J);
