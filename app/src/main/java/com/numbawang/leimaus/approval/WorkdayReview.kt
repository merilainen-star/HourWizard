package com.numbawang.leimaus.approval

import java.util.Calendar
import java.util.TimeZone

data class MissingWorkday(val day: Long, val canAddShift: Boolean)
data class WorkdayReview(val month: String, val employeeId: Int, val checked: Int, val missing: List<MissingWorkday>)

internal object WorkdayRecords {
    const val PROFILE = """query workdayProfile {
        userProfile { henkiloid kayttooikeusryhma { kirjaatoteutuneet kirjaavainpalkkalajit } }
    }"""

    val ENTRIES = """query workdayEntries(${'$'}from: Int!, ${'$'}to: Int!, ${'$'}employee: Int!, ${'$'}users: [Int]!) {
        tyovuorot(from: ${'$'}from, to: ${'$'}to, henkiloid: ${'$'}employee, skipRealtimeInterval: false) {
            toteuma { alku loppu }
            luetutvuorot { alku loppu }
            jaksot { alku loppu kirjattuloppu jaksotyyppiid jaksotilaid }
            errors { message }
        }
        luetutLeimat(from: ${'$'}from, to: ${'$'}to, userids: ${'$'}users) { henkiloid leimat { aika } }
        poissaolot(from: ${'$'}from, to: ${'$'}to, henkiloid_arr: ${'$'}users) {
            henkilot { henkiloid poissaolot { start end } }
            errors { message }
        }
        nimetytPaivat(from: ${'$'}from, to: ${'$'}to, henkiloid: ${'$'}employee) {
            nimetyt_paivat { kalenteripaiva arkipyha juhlapyha }
            errors { message }
        }
    }"""

    private const val DAY = 86_400L

    fun workdays(month: String, today: Long): List<Long> {
        val range = ApprovalCalendar.monthRange(month)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        return (range.first..minOf(range.last, today - 1) step DAY).filter { day ->
            cal.timeInMillis = day * 1000
            ApprovalCalendar.isWorkingDay(cal)
        }
    }

    fun review(month: String, days: List<Long>, profile: Map<*, *>, data: Map<*, *>): WorkdayReview {
        val employee = profile.number("henkiloid").toInt()
        val shifts = data.obj("tyovuorot")
        val intervals = (shifts.rows("toteuma") + shifts.rows("luetutvuorot")).map { shift ->
            val start = shift.number("alku")
            var end = shift.number("loppu")
            // A night shift may carry both clock times on its starting date.
            if (end / DAY == start / DAY && (end < start || end == start && start % DAY != 0L)) end += DAY
            interval(start, end)
        }
        val absenceOwner = data.obj("poissaolot").rows("henkilot").singleOrNull { it.number("henkiloid").toInt() == employee }
            ?: error("Omia poissaolotietoja ei saatu.")
        val recorded = intervals + absenceOwner.rows("poissaolot").map { interval(it.number("start"), it.number("end")) }
        val stampOwners = data.rows("luetutLeimat")
        val ownStamps = stampOwners.singleOrNull { it.number("henkiloid").toInt() == employee }
        check(stampOwners.isEmpty() || ownStamps != null) { "Omia leimaustietoja ei saatu." }
        val stampDays = ownStamps?.rows("leimat").orEmpty().map { it.number("aika") / DAY * DAY }.toSet()
        val holidays = data.obj("nimetytPaivat").rows("nimetyt_paivat")
            .filter { it.flag("arkipyha") || it.flag("juhlapyha") }.map { it.number("kalenteripaiva") }.toSet()
        val candidates = days.filterNot { it in holidays }
        val periods = shifts.rows("jaksot")
        val rights = profile["kayttooikeusryhma"] as? Map<*, *>
        val canWrite = (rights?.get("kirjaatoteutuneet") as? Number)?.toInt() == 2 &&
            (rights["kirjaavainpalkkalajit"] == false || (rights["kirjaavainpalkkalajit"] as? Number)?.toInt() == 0)
        val missing = candidates.filter { day ->
            day !in stampDays && recorded.none { it.first < day + DAY && it.last >= day }
        }.map { day ->
            val covering = periods.filter { day in it.number("alku")..it.number("loppu") }
            val actual = covering.filter { it.number("jaksotyyppiid") == 2L }
            // Finago enables employee edits for an open actual period (state 3).
            val editable = canWrite && actual.isNotEmpty() && actual.all {
                val through = (it["kirjattuloppu"] as? Number)?.toLong()
                it.number("jaksotilaid") == 3L && (through == null || through == 0L || day <= through)
            } && covering.none { it.number("jaksotyyppiid") == 1L && it.number("jaksotilaid") == 8L }
            MissingWorkday(day, editable)
        }
        return WorkdayReview(month, employee, candidates.size, missing)
    }

    private fun interval(start: Long, end: Long): LongRange {
        check(start > 0 && end >= start) { "Merkinnän päivämäärät puuttuvat." }
        // The end is exclusive. A point entry still covers its own calendar day.
        return start..maxOf(start, end - 1)
    }

    private fun Map<*, *>.rows(key: String) = (this[key] as? List<*>)?.map {
        it as? Map<*, *> ?: error("Päivämerkintöjen tiedot ovat puutteelliset.")
    } ?: error("Päivämerkintöjen tiedot puuttuvat ($key).")

    private fun Map<*, *>.obj(key: String) = this[key] as? Map<*, *> ?: error("Päivämerkintöjen tiedot puuttuvat ($key).")
    private fun Map<*, *>.number(key: String) = (this[key] as? Number)?.toLong() ?: error("Päivämerkinnän tieto puuttuu ($key).")
    private fun Map<*, *>.flag(key: String): Boolean = when (this[key]) {
        true, 1, 1.0 -> true
        false, 0, 0.0 -> false
        else -> error("Kalenteripäivän tieto puuttuu ($key).")
    }
}
