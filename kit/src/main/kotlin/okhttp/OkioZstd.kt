@file:Suppress("PackageDirectoryMismatch")
@file:JvmName("OkioZstd")

package com.squareup.zstd.okio

import okio.Sink
import okio.Source

// Kept files live in memory here, so packing them would gain nothing.
public fun Sink.zstdCompress(): Sink = this

public fun Source.zstdDecompress(): Source = this
