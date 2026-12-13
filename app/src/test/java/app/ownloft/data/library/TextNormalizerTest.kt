package app.ownloft.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {
    @Test
    fun removesAccentsAndCase() {
        assertEquals("cancao do mar", TextNormalizer.normalize("Canção do MAR"))
        assertEquals("", TextNormalizer.normalize(null))
    }

    @Test
    fun matchesAllTermsAcrossFields() {
        assertTrue(TextNormalizer.matches("mar cancao", "Canção do Mar", "Dulce"))
        assertTrue(TextNormalizer.matches("dulce", "Canção do Mar", "Dulce Pontes"))
        assertFalse(TextNormalizer.matches("fado", "Canção do Mar", "Dulce Pontes"))
        assertFalse(TextNormalizer.matches("   ", "qualquer"))
    }
}
