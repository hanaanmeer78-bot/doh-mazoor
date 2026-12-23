package com.dohmazoor.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KashmirDirectoryTest {

    @Test
    fun allContactsHaveValidUniqueFields() {
        val list = KashmirDirectory.contacts
        assertTrue(list.isNotEmpty())
        assertEquals(list.size, list.map { it.id }.toSet().size)
        assertTrue(list.any { it.category == KashmirCategory.ARTISAN })
        assertTrue(list.any { it.category == KashmirCategory.DOCTOR })
        assertTrue(list.any { it.category == KashmirCategory.ENGINEER })
        assertTrue(list.any { it.category == KashmirCategory.EMERGENCY })
        list.forEach { c ->
            assertTrue("Blank name for ${c.id}", c.name.isNotBlank())
            assertTrue("Blank phone for ${c.id}", c.phone.isNotBlank())
            assertTrue("Blank source for ${c.id}", c.source.isNotBlank())
            if (c.email.isNotBlank()) {
                assertTrue("Invalid email for ${c.id}: ${c.email}", c.email.contains("@"))
            }
        }
    }
}
