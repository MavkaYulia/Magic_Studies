package com.mavka.magicstudiesapp.data.repository.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseParserTest {

    @Test
    fun parseLicense_correctlyParsesCreativeCommonsLicenses() {
        val by4 = parseLicense("https://creativecommons.org/licenses/by/4.0/")
        assertEquals(LicenseCode.BY, by4.code)
        assertEquals("4.0", by4.version)
        assertEquals("CC BY 4.0", by4.label)

        val bySa3 = parseLicense("https://creativecommons.org/licenses/by-sa/3.0/")
        assertEquals(LicenseCode.BY_SA, bySa3.code)
        assertEquals("3.0", bySa3.version)
        assertEquals("CC BY SA 3.0", bySa3.label)

        val byNcSa2 = parseLicense("https://creativecommons.org/licenses/by-nc-sa/2.0/")
        assertEquals(LicenseCode.BY_NC_SA, byNcSa2.code)
        assertEquals("2.0", byNcSa2.version)
        assertEquals("CC BY NC SA 2.0", byNcSa2.label)
    }

    @Test
    fun parseLicense_correctlyParsesCC0AndPDM() {
        val cc0 = parseLicense("https://creativecommons.org/publicdomain/zero/1.0/")
        assertEquals(LicenseCode.CC0, cc0.code)
        assertEquals("1.0", cc0.version)
        assertEquals("CC0 1.0", cc0.label)

        val pdm = parseLicense("https://creativecommons.org/publicdomain/mark/1.0/")
        assertEquals(LicenseCode.PDM, pdm.code)
        assertEquals("Public Domain", pdm.label)
    }

    @Test
    fun parseLicense_returnsUnknownForNonCCLicensesAndMalformedStrings() {
        val artlibre = parseLicense("https://artlibre.org/licence/lal/")
        assertEquals(LicenseCode.UNKNOWN, artlibre.code)
        assertEquals("Unknown License", artlibre.label)

        val malformed = parseLicense("not_a_url")
        assertEquals(LicenseCode.UNKNOWN, malformed.code)
    }

    @Test
    fun allowedLicenses_containsBy_bySa_cc0_and_pdm() {
        assertTrue(AllowedLicenses.contains(LicenseCode.BY))
        assertTrue(AllowedLicenses.contains(LicenseCode.BY_SA))
        assertTrue(AllowedLicenses.contains(LicenseCode.CC0))
        assertTrue(AllowedLicenses.contains(LicenseCode.PDM))
        assertEquals(4, AllowedLicenses.size)
    }
}
