function (setup) {
  "use strict";
  // Runs in a web page an extension opened, before the page's own scripts. It gathers what the extension wants to hear about.
  if (window.__hashiriPage || window.top !== window) return;
  const news = [], waiting = {}, realFetch = window.fetch, seen = new Set();
  let asked = 0;
  const say = (...words) => { news.push(words.map((w) => String(w))); };
  const mark = String(Math.random()) + performance.timeOrigin;
  const full = (url) => { try { return new URL(url, document.baseURI).href; } catch (e) { return String(url); } };
  Object.defineProperty(window, "__hashiriPage", { value: {
    news() {
      let cookies = "";
      try { cookies = document.cookie; } catch (e) {}
      return btoa(unescape(encodeURIComponent(JSON.stringify({ document: mark, url: location.href, state: document.readyState, cookies, news: news.splice(0) }))));
    },
    answer(given) { const done = waiting[given.id]; delete waiting[given.id]; if (done) done(given.none ? null : given); },
  } });
  for (const [name, methods] of setup.doors) {
    const door = {};
    for (const method of methods) door[method] = (...args) => { say("call", name, method, JSON.stringify(args.map((a) => (a === undefined || a === null ? null : String(a))))); };
    window[name] = door;
  }
  for (const [host, name, value] of setup.cookies) {
    if (location.hostname !== host && !location.hostname.endsWith("." + host)) continue;
    try { if (!document.cookie.split("; ").some((c) => c.startsWith(name + "="))) document.cookie = name + "=" + value + "; path=/"; } catch (e) {}
  }
  for (const [kind, level] of [["log", "LOG"], ["info", "LOG"], ["debug", "DEBUG"], ["warn", "WARNING"], ["error", "ERROR"]]) {
    const real = console[kind];
    console[kind] = function (...args) {
      try { if (news.length < 500) say("console", level, args.map((a) => (typeof a === "object" && a !== null ? (a.stack || JSON.stringify(a)) : String(a))).join(" ").slice(0, 4000), location.href, 0); } catch (e) {}
      return real.apply(this, args);
    };
  }
  if (!setup.watch) return;

  // What the page fetches by itself is asked for first, so the extension can look at it or answer in its place. The rest is only told.
  const ask = (method, url, headers) => new Promise((done) => {
    const id = ++asked;
    seen.add(url);
    waiting[id] = done;
    say("asks", id, method, url, JSON.stringify(headers));
    setTimeout(() => { if (waiting[id]) { delete waiting[id]; done(null); } }, 20000);
  });
  const unpack = (text) => Uint8Array.from(atob(text), (c) => c.charCodeAt(0));
  const pairs = (headers) => { const out = []; new Headers(headers || {}).forEach((v, k) => out.push(k, v)); return out; };
  window.fetch = async function (input, init) {
    const request = input instanceof Request ? input : null;
    const url = full(request ? request.url : input);
    if (!/^https?:/.test(url)) return realFetch.apply(this, arguments);
    const given = await ask(((init && init.method) || (request && request.method) || "GET").toUpperCase(), url, pairs((init && init.headers) || (request && request.headers)));
    if (!given) return realFetch.apply(this, arguments);
    const bare = [101, 204, 205, 304].includes(given.status);
    const answer = new Response(bare ? null : unpack(given.body), { status: given.status, statusText: given.reason, headers: given.headers });
    Object.defineProperty(answer, "url", { value: url });
    return answer;
  };
  const X = XMLHttpRequest.prototype, open = X.open, send = X.send, header = X.setRequestHeader;
  X.open = function (method, url, async) { this.__ask = { method: String(method).toUpperCase(), url: full(url), wait: async !== false, headers: [] }; return open.apply(this, arguments); };
  X.setRequestHeader = function (name, value) { if (this.__ask) this.__ask.headers.push(String(name), String(value)); return header.apply(this, arguments); };
  X.send = function (body) {
    const about = this.__ask;
    if (!about || !about.wait || !/^https?:/.test(about.url)) return send.apply(this, arguments);
    ask(about.method, about.url, about.headers).then((given) => {
      if (!given) { send.call(this, body); return; }
      const bytes = unpack(given.body), words = new TextDecoder().decode(bytes), list = new Headers(given.headers);
      const kind = this.responseType;
      const value = kind === "json" ? JSON.parse(words) : kind === "arraybuffer" ? bytes.buffer : kind === "blob" ? new Blob([bytes], { type: list.get("content-type") || "" }) : words;
      const now = { readyState: 4, status: given.status, statusText: given.reason, responseURL: about.url, response: value };
      for (const key in now) Object.defineProperty(this, key, { value: now[key], configurable: true });
      if (kind === "" || kind === "text") Object.defineProperty(this, "responseText", { value: words, configurable: true });
      this.getResponseHeader = (name) => list.get(name);
      this.getAllResponseHeaders = () => Array.from(list, ([k, v]) => k + ": " + v + "\r\n").join("");
      this.dispatchEvent(new Event("readystatechange"));
      this.dispatchEvent(new ProgressEvent("load"));
      this.dispatchEvent(new ProgressEvent("loadend"));
    });
  };
  try {
    new PerformanceObserver((list) => list.getEntries().forEach((entry) => {
      if (seen.has(entry.name) || !/^https?:/.test(entry.name)) return;
      seen.add(entry.name);
      say("asks", 0, "GET", entry.name, "[]");
    })).observe({ type: "resource", buffered: true });
  } catch (e) {}
}
