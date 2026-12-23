package com.dohmazoor.app.intelligence

import com.dohmazoor.app.model.Trade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkArtisanParserTest {

    @Test
    fun parsesSrinagarArtisansAndDeduplicatesPhones() {
        val input = """
            1. Ali Mohd, Pashmina Sozni artisan Nowshera, 15 yrs exp, 9419011111
            2. Bilal Dar, Walnut wood carving Srinagar, 9906022222
            3. Duplicate Entry, Carpet weaver, 9419011111
            4. IICT Desk, Hand-knotted carpet, 0194-2428636
        """.trimIndent()

        val parsed = KaushalIqEngine.parseBulkArtisanContacts(input)
        assertEquals(3, parsed.size)
        assertEquals(Trade.TAILOR, parsed[0].trade)
        assertEquals("Srinagar", parsed[0].city)
        assertEquals("Nowshera", parsed[0].area)
        assertEquals(Trade.CARPENTER, parsed[1].trade)
        assertTrue(parsed[0].languages.contains("Kashmiri"))
        assertEquals("01942428636", parsed[2].phone)
    }
}
