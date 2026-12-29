# Hashiri

Hashiri is an engine that runs sources in the Inkstone format.
It is a Kotlin Multiplatform library, made to be shared by apps.
Tsukuri, the source maker, is built on it.

It comes in two parts, so an app only carries what it uses:

| Library | Size | What it is |
| --- | --- | --- |
| `com.notakari:hashiri` | 0.9 MB | The engine for Inkstone files. |
| `com.notakari:hashiri-jar` | 3 MB more | An experiment that also runs extensions in a JAR. Leave it out if you do not need it. |

Hashiri ships no sources and names no sites.

## What is inside

| Folder | What it does |
| --- | --- |
| `source` | What apps use: open a source and get titles, chapters, pages and videos as Kotlin classes. |
| `runtime` | Loads one source into its own QuickJS with the App API, cheerio and CryptoJS, and calls its methods. |
| `net` | Requests for sources: host rules, redirects, retries on 429 and 503, a short GET cache, pacing, and a record of every exchange. |
| `browser` | A real browser for `executeInWebView`, bot checks and requests made inside a page of a site. |
| `shape` | Checks that what a method gave back has the right fields. |
| `check` | Walks a source like an app would, and runs many sources at once, each alone with a time limit. |
| `repo` | Reads `versioning.json` and edits it as text, so a change gives a small diff. |

The app plugs its own parts in through `EngineOptions`: the network, the browser, saved values per source, settings and logs.

## How calls run

- Calls to one source run side by side. A slow page does not hold up the next call.
- The same page asked twice at once goes out once, and plain reads are kept for 90 seconds.
- A call that takes too long ends alone. The source goes on working after it, even when its code was stuck in a loop.
- The time a person needs to pass a bot check does not count against the call.
- `SourceRuntime.prepare()` gets the scripts ready early, so the first source opens faster.
- With `HttpRules(failOnCheck = true)` a page that is really a bot check becomes an error with its address, instead of reaching the source as if it were the answer.

Parts marked `@HashiriParts` are only for the libraries of this project and may change at any time.

## Systems

The library builds for the desktop, Android and iPhone.
The iPhone part only compiles so far. Nobody has run it on a phone yet. `WebKitPageFactory` is its hidden browser.

The browser helper in `webhelper` is a Rust program on the web view the system has:

| System | Web view | Tested |
| --- | --- | --- |
| Windows | WebView2 | Yes |
| Mac | WebKit | Not yet |
| Linux | WebKitGTK 4.1 | Not yet |

On Linux the build needs `libwebkit2gtk-4.1-dev`, `libgtk-3-dev` and `libsoup-3.0-dev`.
On a Mac a proxy is not passed to the helper yet, since that needs macOS 14.

## Use it

Put Hashiri next to your app and include it in `settings.gradle.kts`:

```kotlin
includeBuild("../hashiri")
```

Then depend on `com.notakari:hashiri`, and on `com.notakari:hashiri-jar` if you want extensions in a JAR.

Open a source with its entry from `versioning.json` and the text of its file:

```kotlin
val options = EngineOptions(transport = KtorTransport())

when (val opened = InkstoneSource.open(entry, code, options)) {
    is Answer.Problem -> show(opened.message)
    is Answer.Ok -> opened.value.use { source ->
        val feed = source.feeds().valueOrNull()?.first() ?: return
        val page = source.browse(feed).valueOrNull()
        val more = page?.next?.let { source.browse(feed, it) }
    }
}
```

- Every call gives an `Answer`. It is the value, or a `Problem` that says what went wrong, such as a bot check, no network or a source that took too long.
- `Source` is an interface. `InkstoneSource` is the one for Inkstone files, and an app can add its own kind beside it.
- A page can come without a picture, when the source hands pages out one at a time. Ask `source.picture` for it when it is needed.
- Settings come from the `EngineHost` of the app. A setting nobody changed gets the default from `settingsSchema`.
- For the answers as the source wrote them, use `InkstoneSource.call` or `SourceRuntime`.

The format of sources is not changed by any of this. A file made for Inkstone runs as it is.

## Extensions in a JAR

This part is new, and it is the library `hashiri-jar` in the folder `jar`. It has been run on Windows and on an Android emulator.
`JarRuntime.start` takes the bytes of a JAR, the name of its entry class and the keys it may be signed with. It turns each method into JavaScript the first time it is called, and runs it in QuickJS.

| Folder | What it holds |
| --- | --- |
| `kit` | What a phone app gives an extension: requests, settings, pictures, web pages and the source classes. |
| `src/javaBase` | A small Java library written for this. No code of Java itself is in it. |
| `java-*.js` | The machine that loads classes, and the parts that are faster in JavaScript. |

The build makes two files from these and a few open source libraries:

| File | Size | What it is for |
| --- | --- | --- |
| `java-parts.zip` | 2 MB | All classes an extension may need. |
| `java-starter.bin` | 2 MB, about 0.6 MB once packed | The code nearly every extension uses, translated before. It makes the first start faster. |

`starter.txt` lists what goes in the starter. Without the starter everything still works, only slower.

An app can keep the translated code of an extension too, so the next start does not translate it again. Give `JarOptions.shelf` a place to read and write bytes:

- It takes about 300 KB for each extension.
- What is kept runs as code, so it has to be a private folder of the app.
- A damaged file, a newer JAR or a newer Hashiri is noticed, and the code is made again.

On iPhone the app has to bring both files along, as `java-parts.zip` and `java-starter.bin` in its bundle. The tasks `slimJavaParts` and `makeStarter` make them. It has not been run there yet.

### Use it like a source

`JarInfo` reads the name, version and entry class from the manifest without running anything. `sources` then starts the extension once and gives a `SourceEntry` for each source inside.
Give `InkstoneSource.open` such an entry with `JarBody(jar, signers)`, and it answers the same calls as an Inkstone file.

```kotlin
val body = JarBody(jar, signers)
val entry = JarInfo.read(jar).sources(body, options).first()
val opened = InkstoneSource.open(entry, body, options)
```

Pages come without an address. Ask for each with `getPageData`, as an extension may change a picture on its way.

### Web pages an extension opens

Some extensions open a hidden web page and wait for what the site does in it. That works when the app gives `EngineOptions.browser` a `BrowserBroker`. Without one such an extension says that it needs a browser.
The page can call the extension, the extension can run scripts in the page, and it can answer the requests a script makes. Cookies the page can see are shared.

### What does not work

- Code made only for Android. A few extensions bring such a file for faster requests and go on without it.
- Taking a picture of a web page, PDF chapters, films as covers, web sockets and shared folders in a network.
- A web page can not wait for an answer when it calls the extension. Requests other than `fetch` and `XMLHttpRequest` are only reported.
- Text is drawn with the plain font of the system. A font an extension brings is not used.
- AVIF and JPEG XL pictures, unless the app can read them itself.
- On iPhone the engine draws no pictures by itself. The app gives its own `PictureTool` in `JarOptions.pictures`.

### Who signed it

A JAR only starts when one of the keys the app gives signed all of it. Those keys are SHA-256 fingerprints of certificates, such as the `signingKey` a repository names.
A JAR that is not signed, was changed, or is signed by another key is refused with a `JarRefusedException` that says which of these it was.

- This is on by default. `JarOptions(check = false)` turns it off, and every start without it leaves a warning in the log.
- Only turn it off when the user asked for it, and tell them that any code can then run as that extension.
- `JarSignature.signers` gives the fingerprints of a JAR, so an app can show them.

## The browser helper

`webhelper` is a small Rust program that opens hidden pages in the system web view. It is `hashiri-web.exe` on Windows and `hashiri-web` on Mac and Linux.
The app starts it when a source needs a browser and ends it when none has for a while.
It talks JSON over stdin and stdout, one object to a line.

An app applies `webhelper/helper.gradle.kts` to build it with cargo and copy it into its own build.
Without Rust the build skips it.

## GitHub build

`.github/workflows/build.yml` builds the engine on every push, and checks that the browser helper compiles for Windows, Mac and Linux.
The apps build the helper themselves.

## License

MIT. See [LICENSE](LICENSE).
