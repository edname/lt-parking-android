package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariffs
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** What a reply from the 1332 service means. Formats: docs/zones-and-payment.md. */
enum class ReplyKind { STARTED, ALREADY_RUNNING, STOPPED, REMINDER, OTHER }

data class Reply(val kind: ReplyKind, val atMillis: Long?, val text: String)

object ReplyParser {
    private val TIME = Regex("""(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})""")
    private val FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** True for the short-code sender, whatever prefix the network adds. */
    fun isService(address: String?): Boolean =
        address != null && address.filter { it.isDigit() } == SmsSender.NUMBER

    fun parse(text: String): Reply {
        // The service mixes "uzsakyta" and "užsakyta"; compare without diacritics.
        val t = Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()
        val kind = when {
            "jau yra uzsakyta" in t -> ReplyKind.ALREADY_RUNNING
            "uzsakytas nuo" in t -> ReplyKind.STARTED
            "sustabdyta" in t -> ReplyKind.STOPPED
            t.startsWith("primename") -> ReplyKind.REMINDER
            else -> ReplyKind.OTHER
        }
        val at = TIME.find(text)?.value?.let {
            runCatching { LocalDateTime.parse(it, FORMAT).atZone(Tariffs.TIME_ZONE).toInstant().toEpochMilli() }.getOrNull()
        }
        return Reply(kind, at, text)
    }
}
