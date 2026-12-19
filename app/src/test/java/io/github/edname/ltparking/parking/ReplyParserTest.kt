package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariffs
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Real reply texts (plate anonymised), see docs/zones-and-payment.md. */
class ReplyParserTest {
    private fun ms(s: String) = ZonedDateTime.of(java.time.LocalDateTime.parse(s), Tariffs.TIME_ZONE).toInstant().toEpochMilli()

    @Test fun started() {
        val r = ReplyParser.parse("ABC123 stovejimas Raudonoji 8-22h Vilnius uzsakytas nuo 2026-12-19 12:17:31 val. Paslaugai sustabdyti siuskite STOP trumpuoju numeriu 1332")
        assertEquals(ReplyKind.STARTED, r.kind)
        assertEquals(ms("2026-12-19T12:17:31"), r.atMillis)
    }

    @Test fun alreadyRunning() {
        val r = ReplyParser.parse("Paslauga jau yra užsakyta ABC123. Norėdami užsakyti paslaugą kitam automobiliui rinkite \"Start R VN\", kur R-rinkliavos zonos pirmoji raidė, VN-valst. nr.")
        assertEquals(ReplyKind.ALREADY_RUNNING, r.kind)
        assertNull(r.atMillis)
    }

    @Test fun stopped() {
        val r = ReplyParser.parse("ABC123 nuo 2026-11-24 15:55:59 mokamo stovėjimo paslauga sustabdyta.")
        assertEquals(ReplyKind.STOPPED, r.kind)
        assertEquals(ms("2026-11-24T15:55:59"), r.atMillis)
    }

    @Test fun reminder() {
        assertEquals(
            ReplyKind.REMINDER,
            ReplyParser.parse("Primename, kad uzsakete ABC123 mokamo stovejimo paslauga. Noredami sustabdyti paslauga siuskite STOP trumpuoju numeriu 1332").kind,
        )
    }

    @Test fun unknownIsOther() {
        assertEquals(ReplyKind.OTHER, ReplyParser.parse("Neteisingas valstybinis numeris").kind)
    }

    @Test fun sender() {
        assertTrue(ReplyParser.isService("1332"))
        assertTrue(ReplyParser.isService("+1332"))
        assertFalse(ReplyParser.isService("+37061332000"))
        assertFalse(ReplyParser.isService(null))
    }
}
