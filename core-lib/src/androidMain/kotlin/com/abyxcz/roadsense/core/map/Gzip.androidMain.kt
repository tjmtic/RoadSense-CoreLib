package com.abyxcz.roadsense.core.map

import java.io.IOException
import java.util.zip.GZIPInputStream

actual fun gunzip(bytes: ByteArray): ByteArray =
    try {
        GZIPInputStream(bytes.inputStream()).use { it.readBytes() }
    } catch (e: IOException) {
        throw IllegalArgumentException("not a complete gzip stream: ${e.message}", e)
    }
