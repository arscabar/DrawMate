package com.drawingmate.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.DrawingSummary
import com.drawingmate.domain.model.User
import com.drawingmate.domain.usecase.GetMonthlyDrawingSummariesUseCase
import com.drawingmate.domain.usecase.ObserveDrawingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class CalendarUiState(
    val currentYearMonth: String = "",
    val displayMonthName: String = "",
    val summaries: List<DrawingSummary> = emptyList(),
    val selectedDate: String? = null,
    val selectedDateDrawings: List<Drawing> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val getMonthlyDrawingSummariesUseCase: GetMonthlyDrawingSummariesUseCase,
    private val observeDrawingsUseCase: ObserveDrawingsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val calendar = Calendar.getInstance()
    private val yearMonthFormat = SimpleDateFormat("yyyyMM", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("yyyy년 M월", Locale.KOREA)

    private var currentUser: User? = null
    private var currentCouple: Couple? = null

    fun initialize(user: User, couple: Couple) {
        currentUser = user
        currentCouple = couple
        updateMonth()
    }

    fun previousMonth() {
        calendar.add(Calendar.MONTH, -1)
        updateMonth()
    }

    fun nextMonth() {
        calendar.add(Calendar.MONTH, 1)
        updateMonth()
    }

    private fun updateMonth() {
        val date = calendar.time
        val yearMonth = yearMonthFormat.format(date)
        val display = displayFormat.format(date)

        _uiState.value = _uiState.value.copy(
            currentYearMonth = yearMonth,
            displayMonthName = display,
            selectedDate = null,
            selectedDateDrawings = emptyList()
        )

        loadSummaries(yearMonth)
    }

    private var summaryJob: kotlinx.coroutines.Job? = null

    private fun loadSummaries(yearMonth: String) {
        val user = currentUser ?: return
        val couple = currentCouple ?: return

        summaryJob?.cancel()
        summaryJob = viewModelScope.launch {
            getMonthlyDrawingSummariesUseCase(couple.id, user.uid, yearMonth).collect { summaries ->
                _uiState.value = _uiState.value.copy(summaries = summaries)
            }
        }
    }

    private var observeJob: kotlinx.coroutines.Job? = null

    fun selectDate(date: String) {
        val couple = currentCouple ?: return
        _uiState.value = _uiState.value.copy(selectedDate = date)
        
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeDrawingsUseCase(couple.id, date).collect { drawings ->
                _uiState.value = _uiState.value.copy(selectedDateDrawings = drawings)
            }
        }
    }

    fun clearSelectedDate() {
        observeJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedDate = null,
            selectedDateDrawings = emptyList()
        )
    }
}
