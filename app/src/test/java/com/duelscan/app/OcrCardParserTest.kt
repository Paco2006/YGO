package com.duelscan.app

import com.duelscan.app.domain.model.CardLanguage
import com.duelscan.app.domain.util.OcrCardParser
import com.duelscan.app.domain.util.OcrLine
import org.junit.Assert.*
import org.junit.Test

class OcrCardParserTest {
    @Test fun readsSetCodes() {
        listOf("LOB-EN001", "RA01-DE018", "MP24-EN055", "SDY-046", "LOB-G020", "MVP1-ENS01", "DB1-EN001")
            .forEach { assertEquals(it, OcrCardParser.findSetCode(it)) }
        assertEquals("LOB-EN001", OcrCardParser.findSetCode("lob-enOO1"))
        assertNull(OcrCardParser.findSetCode("TWO-SOIL"))
        assertNull(OcrCardParser.findSetCode("123-456"))
    }

    @Test fun parsesWholeCard() {
        val parsed = OcrCardParser.parse(
            listOf(
                OcrLine("Dark Magician", 10, 10, 300, 40),
                OcrLine("LOB-EN005", 700, 400, 100, 20),
                OcrLine("46986414", 950, 20, 90, 18),
            )
        )
        assertEquals("Dark Magician", parsed.name)
        assertEquals("LOB-EN005", parsed.setCode)
        assertEquals("46986414", parsed.passcode)
    }

    @Test fun handlesEuropeanPrintings() {
        assertEquals(listOf("RA01-DE018", "RA01-EN018", "RA01-018"), OcrCardParser.lookupCandidates("RA01-DE018"))
        assertEquals(CardLanguage.ES, OcrCardParser.detectLanguage("LOB-SP001"))
        assertTrue(OcrCardParser.samePrinting("RA01-DE018", "RA01-EN018"))
    }
}
