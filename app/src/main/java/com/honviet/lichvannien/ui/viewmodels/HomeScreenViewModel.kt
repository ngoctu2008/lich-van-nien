package com.honviet.lichvannien.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.honviet.lichvannien.core.calendar.LunarCalendarUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class HomeUIState(
    val solarDay: String = "",
    val solarMonthYear: String = "",
    val dayOfWeek: String = "",
    val lunarDay: String = "",
    val lunarMonthYear: String = "",
    val canChiYear: String = "",
    // TODO: Add other fields like events, quote, etc.
)

class HomeScreenViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUIState())
    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    init {
        loadCurrentDate()
    }

    private fun loadCurrentDate() {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val solarDay = calendar.get(Calendar.DAY_OF_MONTH)
            val solarMonth = calendar.get(Calendar.MONTH) + 1 // Calendar.MONTH is 0-based
            val solarYear = calendar.get(Calendar.YEAR)

            val dayOfWeekFormat = SimpleDateFormat("EEEE", Locale("vi", "VN"))
            val monthYearFormat = SimpleDateFormat("MMMM, yyyy", Locale("vi", "VN"))

            val lunarDate = LunarCalendarUtils.convertSolarToLunar(solarDay, solarMonth, solarYear)
            val canChiYear = LunarCalendarUtils.getCanChiYear(solarYear)

            _uiState.update { currentState ->
                currentState.copy(
                    solarDay = solarDay.toString(),
                    solarMonthYear = monthYearFormat.format(calendar.time).replaceFirstChar { it.uppercase() },
                    dayOfWeek = dayOfWeekFormat.format(calendar.time).replaceFirstChar { it.uppercase() },
                    lunarDay = lunarDate[0].toString(),
                    lunarMonthYear = "Tháng ${lunarDate[1]} (AL)",
                    canChiYear = canChiYear
                )
            }
        }
    }
}
