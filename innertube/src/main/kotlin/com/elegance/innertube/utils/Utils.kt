package com.elegance.innertube.utils

import java.security.MessageDigest
import kotlinx.coroutines.CancellationException

fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }

fun sha1(input: String): String =
    MessageDigest.getInstance("SHA-1").digest(input.toByteArray()).toHex()

fun parseCookieString(cookie: String): Map<String, String> =
    cookie
        .split(";")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
        }
        .toMap()

fun String.parseTimeSeconds(): Int? {
    val parts = trim().split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> null
    }
}

object ApiText {
    private val entityMap =
        mapOf(
            "&amp;" to "&",
            "&lt;" to "<",
            "&gt;" to ">",
            "&quot;" to "\"",
            "&#39;" to "'",
            "&apos;" to "'",
            "&nbsp;" to " ",
        )

    fun clean(raw: String): String {
        var result = raw
        for ((entity, replacement) in entityMap) {
            if (result.contains(entity)) {
                result = result.replace(entity, replacement)
            }
        }
        return result.trim()
    }
}

fun <T> Result<T>.rethrowCancellation(): Result<T> {
    val exception = exceptionOrNull()
    if (exception is CancellationException) throw exception
    return this
}
