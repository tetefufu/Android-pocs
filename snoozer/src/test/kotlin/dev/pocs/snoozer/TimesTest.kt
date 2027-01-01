package dev.pocs.snoozer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.ZonedDateTime

class TimesTest {
    private fun at(text: String) = ZonedDateTime.parse(text)

    @Test fun morning() {
        // 2027-01-01 is a Friday.
        val p = presets(at("2027-01-01T09:30:00+04:00[Asia/Dubai]")).associate { it.label to it.at }
        assertEquals(at("2027-01-01T10:30:00+04:00[Asia/Dubai]"), p["1 hour"])
        assertEquals(at("2027-01-01T18:00:00+04:00[Asia/Dubai]"), p["This evening"])
        assertEquals(at("2027-01-02T08:00:00+04:00[Asia/Dubai]"), p["Tomorrow"])
        assertEquals(at("2027-01-04T08:00:00+04:00[Asia/Dubai]"), p["Next week"])
    }

    @Test fun noEveningOptionAtNight() {
        assertFalse(presets(at("2027-01-01T19:00:00+04:00[Asia/Dubai]")).any { it.label == "This evening" })
    }
}
