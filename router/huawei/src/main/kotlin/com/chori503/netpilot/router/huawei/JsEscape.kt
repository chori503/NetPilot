package com.chori503.netpilot.router.huawei

/**
 * The HG8245 web UI embeds data as JavaScript string literals with `\xHH` escapes
 * (e.g. `192\x2e168\x2e1\x2e14`). This decodes them back to text.
 */
internal object JsEscape {
    private val HEX = Regex("""\\x([0-9A-Fa-f]{2})""")

    fun decode(raw: String): String =
        HEX.replace(raw) { it.groupValues[1].toInt(16).toChar().toString() }
}
