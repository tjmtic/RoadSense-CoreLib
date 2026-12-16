package com.abyxcz.roadsense.core.map

/**
 * The bytes a gzip stream holds, for the map files the data job writes (`<layer>.json.gzip`).
 * Throws [IllegalArgumentException] for bytes that are not one complete gzip stream.
 */
expect fun gunzip(bytes: ByteArray): ByteArray
