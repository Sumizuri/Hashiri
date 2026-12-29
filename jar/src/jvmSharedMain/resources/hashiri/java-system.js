// The parts of Java that need something from the system: packed bytes, dates, exact numbers and the log.
(function (J) {
"use strict";
const S = "Ljava/lang/String;", O = "Ljava/lang/Object;";
// Packed bytes, which the system unpacks.
const unb64 = J.unb64 = (text, kind) => { const out = __jar_unb64(text, kind); if (typeof out === "string") throw J.error("java/lang/IllegalArgumentException", out); return out; };
J.change("java/util/Base64", { ["encode([BZZ)" + S]: (b, url, pad) => __jar_b64(b.slice(), url !== 0, pad !== 0), ["decode(" + S + "I)[B"]: (s, kind) => unb64(s, kind) });
J.change("java/security/MessageDigest", { ["digest(" + S + "[B)[B"]: (name, bytes) => __jar_digest(name, bytes) });
// A failure comes back as text: which one it is and what it says.
J.change("java/security/Secret", { ["run(" + S + S + "[[B)[B"](job, name, parts) {
  const out = __jar_secret(job, name, ...Array.from(parts, (b) => (b ? b.slice() : null)));
  if (typeof out !== "string") return out;
  const cut = out.indexOf("|"), kind = out.slice(0, cut).replace(/\./g, "/");
  throw J.error(J.load(kind) ? kind : "java/security/GeneralSecurityException", out.slice(cut + 1));
} });
J.change("java/util/Locale", { ["words(" + S + S + S + ")" + S]: (kind, a, b) => __jar_locale(kind, a, b) });
J.change("java/text/Normalizer", { ["change(" + S + S + ")" + S]: (text, form) => text.normalize(form) });
J.change("java/util/zip/Inflater", { "unpack([BZ)[B": (bytes, raw) => __jar_inflate(bytes.slice(), raw !== 0) });
J.change("java/time/ZoneId", { ["offset(" + S + "J)I"]: (id, at) => { const v = __jar_zone(id, Number(at)); if (v === null) throw J.error("java/time/DateTimeException", "Unknown time-zone ID: " + id); return v; }, ["local()" + S]: () => __jar_locale("zone", "", "") });
J.change("java/util/concurrent/CountDownLatch", { "pump(Ljava/util/concurrent/CountDownLatch;J)V"(latch, ms) {
  const open = () => latch["getCount()J"]() === 0n;
  if (ms < 0n) { J.pump(open); return; }
  const end = Date.now() + Number(ms);
  while (!open() && Date.now() < end) J.turn(Math.min(end - Date.now(), 6e7));
} });
J.change("java/util/concurrent/ScheduledThreadPoolExecutor", { "later(JLjava/lang/Runnable;)V": (ms, work) => { J.later(Number(ms), () => work["run()V"]()); } });
J.def("java/util/concurrent/locks/LockSupport", { st: { ["parkNanos(" + O + "J)V"]: (o, nanos) => J.turn(Number(nanos) / 1e6), "parkNanos(J)V": (nanos) => J.turn(Number(nanos) / 1e6), ["park(" + O + ")V"]: () => J.turn(1e9), "park()V": () => J.turn(1e9), "unpark(Ljava/lang/Thread;)V": () => {} } });

J.change("java/time/DatePattern", { ["names(" + S + S + ")[" + S]: (locale, kind) => J.list(__jar_locale(kind, locale, "").split("|"), "[" + S) });
J.change("java/io/PrintStream", { ["say(" + S + ")V"]: (text) => { __jar_log("info", text); } });

// The type a small class was made for, which Injekt asks for.
J.change("uy/kohesive/injekt/api/FullTypeReference", { "getType()Ljava/lang/reflect/Type;"() { const g = this.$c.def.g; const m = g && /<L([^;<]+)[;<]/.exec(g); if (!m) throw J.error("java/lang/IllegalStateException", "the type of this is not known"); return J.type(m[1]); } });
})(J);
