package com.elegance.innertube.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UtilsTest {
    @Test
    fun parseTimeSeconds_handlesMinutesAndHours() {
        assertEquals(205, "3:25".parseTimeSeconds())
        assertEquals(3661, "1:01:01".parseTimeSeconds())
        assertNull("invalid".parseTimeSeconds())
    }

    @Test
    fun parseCookieString_extractsSapisid() {
        val map = parseCookieString("VISITOR_INFO1_LIVE=abc; SAPISID=xyz123; SID=token")
        assertEquals("abc", map["VISITOR_INFO1_LIVE"])
        assertEquals("xyz123", map["SAPISID"])
        assertEquals("token", map["SID"])
    }

    @Test
    fun apiTextClean_decodesHtmlEntities() {
        assertEquals("Sabin Rai & The Pharaoh", ApiText.clean("Sabin Rai &amp; The Pharaoh"))
        assertEquals("It's \"Minimal\"", ApiText.clean("It&#39;s &quot;Minimal&quot;"))
    }
}
