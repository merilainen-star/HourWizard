package com.numbawang.leimaus.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import com.numbawang.leimaus.BuildConfig
import com.numbawang.leimaus.approval.ApprovalUiState
import com.numbawang.leimaus.approval.ApprovalCalendar

@Composable
fun ApprovalScreen(state: ApprovalUiState, onRefresh: () -> Unit, onSelect: (Int) -> Unit, onApprove: () -> Unit,
                   onMonth: (String) -> Unit = {}, onAddShift: (Long) -> Unit = {}) {
    val clipboard = LocalClipboardManager.current
    val browser = LocalUriHandler.current
    var confirm by rememberSaveable(state.month, state.selected?.id) { mutableStateOf(false) }
    val period = state.selected
    val missingInPeriod = state.review?.missing.orEmpty().filter {
        period != null && it.day in period.start..period.end
    }
    if (confirm && period?.canApprove == true && !state.busy && !state.requiresRefresh) {
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Hyväksytkö jakson tunnit?") },
            text = { Text(if (state.reviewError != null) "Arkipäivien merkintöjä ei voitu tarkistaa."
                else "Näiltä päiviltä puuttuu merkintä: " + missingInPeriod.joinToString { ApprovalCalendar.dateLabel(it.day) }) },
            confirmButton = { TextButton(onClick = { confirm = false; onApprove() }) { Text("Hyväksy silti") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Palaa tarkistamaan") } })
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Tuntien tarkistus", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((month, label) in listOf(ApprovalCalendar.previousMonth() to "Viime kuu", ApprovalCalendar.currentMonth() to "Tämä kuu")) {
                FilterChip(selected = state.month == month, onClick = { onMonth(month) }, label = { Text(label) }, enabled = !state.busy)
            }
        }
        Text("Arkipäivien merkinnät · ${state.month}", style = MaterialTheme.typography.titleMedium)
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.review?.let { review ->
            when {
                review.checked == 0 -> Text("Kuukaudessa ei ole vielä päättyneitä tarkistettavia arkipäiviä.")
                review.missing.isEmpty() -> Text("Kaikilta ${review.checked} tarkistetulta arkipäivältä löytyi merkintä.")
                else -> {
                    Text("Merkintä puuttuu ${review.missing.size} arkipäivältä. Oliko päivä vapaa vai unohtuiko kirjaus?")
                    val readOnlyPeriods = state.periods.filter { it.approved || it.locked }
                    fun canAdd(entry: com.numbawang.leimaus.approval.MissingWorkday) =
                        entry.canAddShift && readOnlyPeriods.none { entry.day in it.start..it.end }
                    review.missing.forEach { entry ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(ApprovalCalendar.dateLabel(entry.day))
                            if (canAdd(entry)) {
                                TextButton(onClick = { onAddShift(entry.day) }, enabled = !state.busy) { Text("Lisää vuoro") }
                            }
                        }
                    }
                    if (review.missing.any { !canAdd(it) }) {
                        Text("Jos päivän kohdalla ei ole Lisää vuoro -painiketta, tarkista korjausmahdollisuus Tuntivelhossa.")
                    }
                }
            }
        }
        state.reviewError?.let { Text("Päivämerkintöjen tarkistus epäonnistui. $it", color = MaterialTheme.colorScheme.error) }
        TextButton(onClick = { browser.openUri("https://app.tuntivelho.com/") }) { Text("Avaa Tuntivelho") }
        if (state.periods.size > 1) {
            Text("Valitse hyväksyttävä jakso")
            state.periods.forEach { period ->
                OutlinedButton(onClick = { onSelect(period.id) }, enabled = !state.busy) {
                    Text(period.label + if (period.approved) " · Hyväksytty" else "")
                }
            }
        }
        state.selected?.let { period ->
            Text(period.label, style = MaterialTheme.typography.titleLarge)
            if (period.name.isNotBlank()) Text(period.name)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("tv_tot" to "Toteuma", "tv_luetut" to "Luetut", "tase" to "Tase", "tyopaivat" to "Työpäivät").forEach { (key, label) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label); Text(period.totals[key] ?: "Ei tietoa")
                        }
                    }
                }
            }
            if (period.approved) {
                Text("Hyväksytty", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            } else {
                if (period.locked) Text("Jakso on lukittu tai siirtynyt jatkokäsittelyyn.")
                val missing = buildList {
                    if (!period.stateKnown) add("hyväksyntätilan tiedot")
                    if (period.employeeId == null || period.employeeId <= 0) add("jakson henkilötunniste")
                    listOf("tv_tot" to "Toteuma", "tv_luetut" to "Luetut", "tase" to "Tase", "tyopaivat" to "Työpäivät")
                        .filter { it.first !in period.totals }.forEach { add(it.second) }
                }
                if (missing.isNotEmpty()) {
                    Text("Hyväksyntä on estetty. Palvelun vastauksesta puuttuu: ${missing.joinToString(", ")}.")
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString("Numbawang ${BuildConfig.VERSION_NAME}\nmonth=${state.month}\nstage=period_detail\n" +
                            "unknown_state=${if (period.stateKnown) 0 else 1}\n" +
                            "missing_employee=${if (period.employeeId == null || period.employeeId <= 0) 1 else 0}\n" +
                            "missing_totals=" + listOf("tv_tot", "tv_luetut", "tase", "tyopaivat")
                                .filter { it !in period.totals }.joinToString(",")))
                    }) { Text("Kopioi puuttuvien tietojen raportti") }
                }
                Button(onClick = {
                    if (missingInPeriod.isNotEmpty() || state.reviewError != null) confirm = true else onApprove()
                }, modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy && !state.requiresRefresh && period.canApprove) {
                    Text("Hyväksy")
                }
            }
        }
        if (!state.currentMonthOnly && !state.busy && state.selected == null && state.error == null) Text("Tälle kuukaudelle ei löytynyt päättyneitä hyväksyntäjaksoja.")
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        TextButton(onClick = onRefresh, enabled = !state.busy) { Text("Päivitä tiedot") }
    }
}
