package com.abyxcz.roadsense.core.map

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.zlib.ZLIB_VERSION
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

// zlib's windowBits: 15 (the largest window) + 16, which tells inflate to expect a gzip header.
private const val GZIP_WINDOW_BITS = 31
private const val CHUNK = 64 * 1024

@OptIn(ExperimentalForeignApi::class)
actual fun gunzip(bytes: ByteArray): ByteArray {
    require(bytes.isNotEmpty()) { "not a complete gzip stream: no bytes" }
    val parts = mutableListOf<ByteArray>()
    val status = memScoped {
        val stream = alloc<z_stream>()
        check(
            inflateInit2_(stream.ptr, GZIP_WINDOW_BITS, ZLIB_VERSION, sizeOf<z_stream>().toInt()) ==
                Z_OK
        )
        try {
            bytes.usePinned { input ->
                stream.next_in = input.addressOf(0).reinterpret()
                stream.avail_in = bytes.size.convert()
                val chunk = ByteArray(CHUNK)
                var result = Z_OK
                while (result == Z_OK) {
                    result = chunk.usePinned { out ->
                        stream.next_out = out.addressOf(0).reinterpret()
                        stream.avail_out = CHUNK.convert()
                        inflate(stream.ptr, Z_NO_FLUSH)
                    }
                    parts += chunk.copyOf(CHUNK - stream.avail_out.toInt())
                }
                result
            }
        } finally {
            inflateEnd(stream.ptr)
        }
    }
    require(status == Z_STREAM_END) { "not a complete gzip stream: zlib status $status" }
    val out = ByteArray(parts.sumOf { it.size })
    var at = 0
    parts.forEach {
        it.copyInto(out, at)
        at += it.size
    }
    return out
}
