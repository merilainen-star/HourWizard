package com.numbawang.leimaus.approval

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class WorkdayReviewTest {
    private val month = "2026-11"
    private val day = 86_400L
    private val first = ApprovalCalendar.monthRange(month).first
    private fun date(number: Int) = first + (number - 1) * day
    private val profile = mapOf("henkiloid" to 42, "kayttooikeusryhma" to
        mapOf("kirjaatoteutuneet" to 2, "kirjaavainpalkkalajit" to false))
    private fun interval(start: Long, end: Long) = mapOf("alku" to start, "loppu" to end)

    private fun data(state: Int = 3): Map<String, Any> = mapOf(
        "tyovuorot" to mapOf("toteuma" to listOf(interval(date(2) - 3600, date(2) + 3600)),
            "luetutvuorot" to listOf(interval(date(3) + 3600, date(4))),
            "jaksot" to listOf(interval(date(1), date(30)) + mapOf("jaksotyyppiid" to 2, "jaksotilaid" to state))),
        "luetutLeimat" to listOf(mapOf("henkiloid" to 42, "leimat" to listOf(mapOf("aika" to date(5) + 3600)))),
        "poissaolot" to mapOf("henkilot" to listOf(mapOf("henkiloid" to 42, "poissaolot" to listOf(
            mapOf("start" to date(6), "end" to date(10)), mapOf("start" to date(11) + 3600, "end" to date(11) + 7200))))),
        "nimetytPaivat" to mapOf("nimetyt_paivat" to listOf(mapOf("kalenteripaiva" to date(12), "arkipyha" to true, "juhlapyha" to false))))

    @Test fun `only completed working days without any personal record are flagged`() {
        val days = WorkdayRecords.workdays(month, date(14))
        val result = WorkdayRecords.review(month, days, profile, data())
        assertEquals(9, result.checked)
        assertEquals(listOf(4, 10, 13).map { MissingWorkday(date(it), true) }, result.missing)
        assertTrue(WorkdayRecords.workdays(month, date(1)).isEmpty())
    }

    @Test fun `approved days remain visible but cannot start a shift and partial data is unknown`() {
        val days = listOf(date(4))
        assertEquals(listOf(MissingWorkday(date(4), false)), WorkdayRecords.review(month, days, profile, data(4)).missing)
        assertFalse(WorkdayRecords.review(month, days, profile - "kayttooikeusryhma", data()).missing.single().canAddShift)
        for (incomplete in listOf(data() - "luetutLeimat", data() - "nimetytPaivat",
                data() + ("poissaolot" to mapOf("henkilot" to emptyList<Any>())))) {
            assertTrue(runCatching { WorkdayRecords.review(month, days, profile, incomplete) }.isFailure)
        }
    }

    @Test fun `night shift encoded with two times on its starting date covers both days`() {
        val shifts = (data()["tyovuorot"] as Map<*, *>).toMutableMap()
        shifts["toteuma"] = listOf(interval(date(3) + 22 * 3600, date(3) + 6 * 3600))
        val review = WorkdayRecords.review(month, listOf(date(3), date(4)), profile, data() + ("tyovuorot" to shifts))
        assertTrue(review.missing.isEmpty())
    }

    @Test fun `Finnish holidays and the current Finnish date are excluded`() {
        val jan = ApprovalCalendar.monthRange("2026-01").first
        val days = WorkdayRecords.workdays("2026-01", jan + 7 * day)
        assertEquals(listOf(2, 5, 7).map { jan + (it - 1) * day }, days)
        assertEquals(jan, ApprovalCalendar.today((jan - 3600) * 1000))
    }

    @Test fun `audit queries target only authenticated employee and report service errors`() = runTest {
        var reads = 0
        val session: ApprovalTransport = { payload, mutation ->
            assertFalse(mutation)
            reads++
            if (reads == 1) envelope("userProfile", profile) else {
                val op = (approvalJson.fromJson(payload) as List<*>).single() as Map<*, *>
                val variables = op["variables"] as Map<*, *>
                assertEquals(42.0, variables["employee"])
                assertEquals(listOf(42.0), variables["users"])
                approvalJson.toJson(listOf(mapOf("data" to (data() + ("poissaolot" to
                    mapOf("errors" to listOf(mapOf("message" to "Ei oikeutta"))))))))
            }
        }
        val repo = ApprovalRepository({ session })
        val failure = runCatching { repo.checkWorkdays("2020-11") }.exceptionOrNull()
        assertEquals("Ei oikeutta", failure?.message)
        assertEquals(2, reads)
    }
}
