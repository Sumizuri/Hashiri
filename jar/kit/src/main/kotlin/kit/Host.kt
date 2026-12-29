package com.notakari.hashiri.kit

// Hears what happens in a web page, as a kind and what belongs to it.
public interface Hearer {
    public fun hear(words: Array<String>)
}

// The doors out of the machine. Each one is answered by the app around it.
public object Host {
    // Sends a request and gives back the status, then the names and values of the headers in turn.
    @JvmStatic
    public external fun send(method: String, url: String, headers: Array<String>, body: ByteArray?): Array<String>

    // The bytes of the answer to the last request.
    @JvmStatic
    public external fun received(): ByteArray

    @JvmStatic
    public external fun userAgent(): String

    @JvmStatic
    public external fun setting(name: String): String?

    @JvmStatic
    public external fun keep(name: String, value: String?)

    @JvmStatic
    public external fun log(level: String, text: String)

    // The width, the height and then every pixel, or null when the picture can not be read.
    @JvmStatic
    public external fun openPicture(bytes: ByteArray): IntArray?

    @JvmStatic
    public external fun packPicture(pixels: IntArray, width: Int, height: Int, kind: String, quality: Int): ByteArray

    // How wide a line of text is, how far it goes up and how far down, or null when this app draws no text.
    @JvmStatic
    public external fun measure(text: String, size: Float, bold: Boolean): FloatArray?

    // One line of text in white, given like an opened picture.
    @JvmStatic
    public external fun words(text: String, size: Float, bold: Boolean, stroke: Float): IntArray?

    // A small engine for scripts of its own, which keeps what they made until it is closed.
    @JvmStatic
    public external fun openEngine(): Int

    @JvmStatic
    public external fun runEngine(number: Int, code: String): Any?

    @JvmStatic
    public external fun closeEngine(number: Int)

    // A web page nobody sees. None of these wait, and what happens is told to the one that opened it.
    @JvmStatic
    public external fun openPage(agent: String?, hearer: Hearer): Int

    @JvmStatic
    public external fun loadPage(number: Int, url: String, html: String?, setup: String)

    @JvmStatic
    public external fun evalPage(number: Int, id: String, code: String)

    @JvmStatic
    public external fun answerPage(number: Int, answer: String)

    @JvmStatic
    public external fun closePage(number: Int)

    // Reads Base64 the way a phone does, by the number of its kind.
    @JvmStatic
    public external fun base64(text: String, kind: Int): ByteArray

    @JvmStatic
    public external fun post(run: Runnable)

    // Work that goes on while other work sleeps, on the main thread of the phone or beside it.
    @JvmStatic
    public external fun due(run: Runnable, main: Boolean)

    @JvmStatic
    public fun main(run: Runnable): Unit = due(run, true)

    // Whether the main thread of the phone is what runs now.
    @JvmStatic
    public external fun onMain(): Boolean

    @JvmStatic
    public external fun later(millis: Long, run: Runnable, main: Boolean): Any

    @JvmStatic
    public external fun forget(timer: Any)

    // Runs waiting work until the check says it is done.
    @JvmStatic
    public external fun runUntil(done: java.util.function.IntPredicate)
}
