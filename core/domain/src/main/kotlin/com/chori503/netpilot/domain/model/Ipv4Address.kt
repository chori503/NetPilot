package com.chori503.netpilot.domain.model

@JvmInline
value class Ipv4Address private constructor(val value: String) {

    /** RFC 1918 ranges. Router administration is only allowed against private addresses. */
    val isPrivate: Boolean
        get() {
            val (a, b) = octets()
            return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
        }

    private fun octets(): List<Int> = value.split('.').map(String::toInt)

    override fun toString(): String = value

    companion object {
        private const val OCTET_COUNT = 4
        private const val MAX_OCTET = 255

        fun parse(raw: String): Ipv4Address? {
            val parts = raw.trim().split('.')
            if (parts.size != OCTET_COUNT) return null
            val valid = parts.all { part ->
                part.isNotEmpty() &&
                    part.all(Char::isDigit) &&
                    (part.length == 1 || part[0] != '0') &&
                    part.length <= 3 &&
                    part.toInt() <= MAX_OCTET
            }
            return if (valid) Ipv4Address(parts.joinToString(".")) else null
        }
    }
}
