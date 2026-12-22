package com.chori503.netpilot.core.data.identification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OuiTableParserTest {

    @Test
    fun `parses entries and skips comments and malformed lines`() {
        val table = OuiTableParser.parse(
            """
            # comment
            0009BF	Nintendo
            BADLINE
            00039	Short prefix
            000393	Apple
            00041F
            """.trimIndent().reader(),
        )

        assertEquals(mapOf("0009BF" to "Nintendo", "000393" to "Apple"), table)
    }

    /** Guards the bundled asset against an accidental truncation or a broken regeneration. */
    @Test
    fun `bundled registry is complete and well formed`() {
        val table = File("src/main/assets/oui.tsv").reader().use(OuiTableParser::parse)

        assertTrue("Unexpectedly small registry: ${table.size}", table.size > 35_000)
        assertEquals("Nintendo", table["0009BF"])
        assertEquals("Apple", table["000393"])
        assertEquals("Samsung Electronics", table["0000F0"])
        assertEquals("Huawei Technologies", table["001882"])
    }
}
