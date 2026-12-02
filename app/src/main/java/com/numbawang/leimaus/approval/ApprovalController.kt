package com.numbawang.leimaus.approval

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ApprovalUiState(
    val month: String = "", val periods: List<ApprovalPeriod> = emptyList(),
    val selected: ApprovalPeriod? = null, val busy: Boolean = false,
    val error: String? = null, val requiresRefresh: Boolean = false,
    val review: WorkdayReview? = null, val reviewError: String? = null,
    val currentMonthOnly: Boolean = false,
)

/** Main-thread controller. Busy is set before launching so rapid taps cannot queue writes. */
class ApprovalController(private val gateway: ApprovalGateway, private val scope: CoroutineScope,
    private val checkWorkdays: suspend (String) -> WorkdayReview,
    private val onApproved: () -> Unit = {}) {
    private val mutable = MutableStateFlow(ApprovalUiState())
    val state = mutable.asStateFlow()

    fun open(month: String = ApprovalCalendar.previousMonth(), selectedId: Int? = null) {
        if (mutable.value.busy) return
        val current = month == ApprovalCalendar.currentMonth()
        mutable.value = ApprovalUiState(month = month, busy = true, currentMonthOnly = current)
        scope.launch {
            try {
                val periods = if (current) emptyList() else gateway.load(month)
                val period = periods.find { it.id == selectedId } ?: periods.firstOrNull { !it.approved } ?: periods.firstOrNull()
                mutable.value = mutable.value.copy(periods = periods, selected = period)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(error = e.message ?: "Tietojen haku epäonnistui.")
            }
            try {
                val review = checkWorkdays(month)
                mutable.value = mutable.value.copy(busy = false, review = review)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(busy = false, reviewError = e.message ?: "Haku epäonnistui.")
            }
        }
    }

    fun select(id: Int) {
        val old = mutable.value
        if (old.busy || old.periods.none { it.id == id }) return
        mutable.value = old.copy(busy = true, error = null, requiresRefresh = true)
        scope.launch {
            try {
                val fresh = gateway.refresh(old.periods.first { it.id == id })
                mutable.value = mutable.value.copy(selected = fresh, busy = false, requiresRefresh = false)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(busy = false, error = e.message ?: "Tietojen haku epäonnistui.")
            }
        }
    }

    fun refresh() {
        val s = mutable.value
        open(s.month, s.selected?.id)
    }

    fun approve() {
        val old = mutable.value
        val period = old.selected ?: return
        if (old.busy || old.requiresRefresh || !period.canApprove) return
        mutable.value = old.copy(busy = true, error = null)
        scope.launch {
            try {
                val confirmed = gateway.approve(period, old.month)
                check(confirmed.approved && confirmed.id == period.id) { "Hyväksyntää ei vahvistettu." }
                mutable.value = old.copy(selected = confirmed,
                    periods = old.periods.map { if (it.id == confirmed.id) confirmed else it })
                onApproved()
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = old.copy(error = e.message ?: "Hyväksyntä epäonnistui.", requiresRefresh = true)
            }
        }
    }
}
